/**
 * Kurinji (mountain) landscape rendered as real 3D terrain with three.js, styled after an alpine
 * fiord: a sharp snow-capped peak with forested lower slopes and flanking ridges, mirror-still
 * water that truly reflects the mountains, bands of low mist, and a waterfall down the slope.
 * The whole scene sits on a floating earth base so it fits the hero carousel.
 */
import * as THREE from "three";
import { RoomEnvironment } from "three/examples/jsm/environments/RoomEnvironment.js";
import { Reflector } from "three/examples/jsm/objects/Reflector.js";
import { createNoise2D, fbm, ridged } from "./noise";
import { createBirds, createRenderer, dotTexture, fitCameraToDisc, flowingWaterMaterial, mistTexture, ribbonAlongPath, downhillPath, smoothstep, type TerrainHandle } from "./sceneKit";

const R = 4.6; // radius of the lake disc / island base

/** One mountain: a pyramid-like cone, sharpened by a power curve and carved by ridged noise. */
function mountain(x: number, z: number, cx: number, cz: number, radius: number, height: number, sharp: number) {
  const d = Math.hypot((x - cx) * 1.0, (z - cz) * 1.15);
  const t = Math.max(0, 1 - d / radius);
  return Math.pow(t, sharp) * height;
}

function makeHeightField() {
  const n1 = createNoise2D(11);
  const n2 = createNoise2D(29);
  return (x: number, z: number) => {
    const r = Math.hypot(x, z);
    const edge = smoothstep(R * 0.97, R * 0.8, r);
    // The main peak sits toward the back so the lake in front can mirror it.
    const peak = mountain(x, z, 0.1, -2.0, 2.45, 5.4, 1.7);
    const leftRidge = mountain(x, z, -2.45, -2.1, 1.75, 2.3, 1.15);
    const rightRidge = mountain(x, z, 2.45, -2.0, 1.7, 2.7, 1.3);
    const backHills = Math.max(mountain(x, z, -1.1, -3.4, 1.6, 1.5, 1.0), mountain(x, z, 1.4, -3.5, 1.5, 1.8, 1.1));
    const land = Math.max(peak, leftRidge, rightRidge, backHills);
    const relief = smoothstep(0.05, 1.2, land);
    const crags = ridged(n1, x * 0.6 + 4.1, z * 0.6 + 2.7, 5) * 0.55 * relief;
    const detail = fbm(n2, x * 1.4, z * 1.4, 4) * 0.18 * relief;
    return (land + crags + detail) * edge - 0.06;
  };
}

/** Lake shader: mirror reflection where there is something to reflect, deep blue sky-water elsewhere. */
const LakeShader = {
  name: "TamixaLakeShader",
  uniforms: {
    color: { value: null as THREE.Color | null },
    tDiffuse: { value: null as THREE.Texture | null },
    textureMatrix: { value: null as THREE.Matrix4 | null },
    uTime: { value: 0 },
  },
  vertexShader: /* glsl */ `
    uniform mat4 textureMatrix;
    varying vec4 vUv;
    varying vec3 vWorld;
    #include <common>
    #include <logdepthbuf_pars_vertex>
    void main() {
      vUv = textureMatrix * vec4( position, 1.0 );
      vWorld = ( modelMatrix * vec4( position, 1.0 ) ).xyz;
      gl_Position = projectionMatrix * modelViewMatrix * vec4( position, 1.0 );
      #include <logdepthbuf_vertex>
    }
  `,
  fragmentShader: /* glsl */ `
    uniform vec3 color;
    uniform sampler2D tDiffuse;
    uniform float uTime;
    varying vec4 vUv;
    varying vec3 vWorld;
    #include <logdepthbuf_pars_fragment>
    void main() {
      #include <logdepthbuf_fragment>
      // A whisper of movement so the mirror feels like water, not glass.
      vec4 uv = vUv;
      uv.x += sin( vWorld.z * 9.0 + uTime * 1.3 ) * 0.0025 * uv.w;
      vec4 refl = texture2DProj( tDiffuse, uv );
      float depth = clamp( length( vWorld.xz ) / 4.6, 0.0, 1.0 );
      vec3 water = mix( vec3( 0.08, 0.32, 0.62 ), vec3( 0.03, 0.16, 0.42 ), depth );
      vec3 mirrored = refl.rgb * color;
      float fade = 1.0 - smoothstep( 0.8, 0.995, depth );
      gl_FragColor = vec4( mix( water, mirrored, refl.a * 0.88 ), fade );
      #include <tonemapping_fragment>
      #include <colorspace_fragment>
    }
  `,
};

export function createKurinjiScene(canvas: HTMLCanvasElement, quality: "high" | "low"): TerrainHandle {
  const renderer = createRenderer(canvas, quality);
  const scene = new THREE.Scene();
  // Blue aerial haze: distant ridges and the upper peak soften like real mountain air.
  const haze = new THREE.Fog(0x9fbbdc, 1, 2);
  scene.fog = haze;
  const pmrem = new THREE.PMREMGenerator(renderer);
  const envTexture = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
  scene.environment = envTexture;

  const camera = new THREE.PerspectiveCamera(24, 0.6, 0.5, 200);
  const island = new THREE.Group();
  scene.add(island);

  /* ---------------------------------------------------------------- lights */
  const sun = new THREE.DirectionalLight(0xfff1dc, 2.8);
  sun.position.set(-6, 9, 4);
  sun.castShadow = true;
  sun.shadow.mapSize.set(quality === "high" ? 2048 : 1024, quality === "high" ? 2048 : 1024);
  Object.assign(sun.shadow.camera, { left: -6, right: 6, top: 7, bottom: -6, near: 1, far: 30 });
  sun.shadow.bias = -0.0008;
  sun.shadow.normalBias = 0.02;
  scene.add(sun);
  scene.add(new THREE.HemisphereLight(0xb9dcff, 0x1e3a1c, 0.8));
  const rimLight = new THREE.DirectionalLight(0x9ec8ff, 0.9);
  rimLight.position.set(6, 4, -6);
  scene.add(rimLight);

  /* --------------------------------------------------------------- terrain */
  const heightAt = makeHeightField();
  const colourNoise = createNoise2D(41);
  const rings = quality === "high" ? 170 : 100;
  const segments = quality === "high" ? 320 : 180;
  const positions: number[] = [0, heightAt(0, 0), 0];
  for (let i = 1; i <= rings; i++) {
    const r = (i / rings) * (R - 0.02);
    for (let s = 0; s < segments; s++) {
      const a = (s / segments) * Math.PI * 2;
      const x = Math.cos(a) * r;
      const z = Math.sin(a) * r;
      positions.push(x, heightAt(x, z), z);
    }
  }
  const index: number[] = [];
  for (let s = 0; s < segments; s++) index.push(0, 1 + ((s + 1) % segments), 1 + s);
  for (let i = 1; i < rings; i++) {
    const a0 = 1 + (i - 1) * segments;
    const b0 = 1 + i * segments;
    for (let s = 0; s < segments; s++) {
      const s1 = (s + 1) % segments;
      index.push(a0 + s, a0 + s1, b0 + s, a0 + s1, b0 + s1, b0 + s);
    }
  }
  const terrainGeo = new THREE.BufferGeometry();
  terrainGeo.setAttribute("position", new THREE.Float32BufferAttribute(positions, 3));
  terrainGeo.setIndex(index);
  terrainGeo.computeVertexNormals();

  const normals = terrainGeo.getAttribute("normal");
  const colours = new Float32Array((positions.length / 3) * 4);
  const c = new THREE.Color();
  const snow = new THREE.Color("#f4f7fb");
  const snowShade = new THREE.Color("#c9d6e6");
  const rockLight = new THREE.Color("#8f8c88");
  const rockDark = new THREE.Color("#55534f");
  const forestDark = new THREE.Color("#163a1b");
  const forestLight = new THREE.Color("#23532a");
  const meadow = new THREE.Color("#4f7a34");
  const shore = new THREE.Color("#2c3a24");
  const bloom = new THREE.Color("#6a5fae");
  for (let v = 0; v < positions.length / 3; v++) {
    const x = positions[v * 3];
    const h = positions[v * 3 + 1];
    const z = positions[v * 3 + 2];
    const e = 0.12;
    const slope = Math.hypot(heightAt(x + e, z) - heightAt(x - e, z), heightAt(x, z + e) - heightAt(x, z - e)) / (2 * e);
    const up = normals.getY(v);
    const n = colourNoise(x * 2.2, z * 2.2) * 0.5 + 0.5;

    // Dense forest below, thinning with altitude.
    const forest = forestDark.clone().lerp(forestLight, n * 0.6 + smoothstep(0.2, 2.2, h) * 0.3);
    forest.lerp(meadow, smoothstep(2.2, 3.0, h) * 0.3);
    if (n > 0.86 && h > 0.5 && h < 2.0) forest.lerp(bloom, 0.25); // kurinji flowers on the lower hills

    // Bare rock on steep faces and above the tree line.
    const rock = rockDark.clone().lerp(rockLight, n * 0.6 + smoothstep(2.4, 4.6, h) * 0.4);
    const rockiness = Math.max(smoothstep(2.6, 3.6, slope) * smoothstep(0.62, 0.38, up), smoothstep(3.0, 3.6, h + n * 0.4));
    c.copy(forest).lerp(rock, rockiness);

    // Snow cap, settling on the gentler ledges first.
    const snowLine = 3.5 + (n - 0.5) * 0.8;
    const snowAmount = smoothstep(snowLine - 0.25, snowLine + 0.35, h) * (0.55 + 0.45 * smoothstep(0.35, 0.75, up));
    c.lerp(snowShade.clone().lerp(snow, smoothstep(0.4, 0.85, up)), snowAmount);

    c.lerp(shore, smoothstep(0.18, 0.0, h));
    const rr = Math.hypot(x, z) / R;
    colours[v * 4] = c.r;
    colours[v * 4 + 1] = c.g;
    colours[v * 4 + 2] = c.b;
    colours[v * 4 + 3] = 1 - smoothstep(0.82, 0.99, rr);
  }
  terrainGeo.setAttribute("color", new THREE.BufferAttribute(colours, 4));
  const terrainMat = new THREE.MeshStandardMaterial({ vertexColors: true, transparent: true, roughness: 0.9, metalness: 0, envMapIntensity: 0.18 });
  const terrain = new THREE.Mesh(terrainGeo, terrainMat);
  terrain.castShadow = true;
  terrain.receiveShadow = true;
  island.add(terrain);

  /* ------------------------------------------------------------ mirror lake */
  const pixel = renderer.getPixelRatio();
  const lakeGeo = new THREE.CircleGeometry(R, 128);
  const lake = new Reflector(lakeGeo, {
    clipBias: 0.003,
    textureWidth: Math.min(1024, Math.round(canvas.clientWidth * pixel) || 512),
    textureHeight: Math.min(1024, Math.round(canvas.clientHeight * pixel) || 512),
    color: 0xa9c6e2,
    multisample: quality === "high" ? 4 : 0,
    shader: LakeShader,
  });
  (lake.material as THREE.ShaderMaterial).transparent = true;
  lake.rotation.x = -Math.PI / 2;
  lake.position.y = 0.0;
  island.add(lake);
  const lakeUniforms = (lake.material as THREE.ShaderMaterial).uniforms;

  /* -------------------------------------------------------------- waterfall */
  const { material: fallMat, uniforms: fallUniforms } = flowingWaterMaterial();
  const fallEnds: THREE.Vector3[] = [];
  const fallGeos: THREE.BufferGeometry[] = [];
  // Falls start on camera-facing slopes and follow the steepest descent down to the lake.
  for (const [sx, sz, width] of [
    [0.55, -1.15, 0.12],
    [2.1, -1.2, 0.1],
  ]) {
    const path = downhillPath(heightAt, sx, sz, 0.03);
    if (path.length < 6) continue;
    const g = ribbonAlongPath(path, (t) => width * (0.7 + 0.7 * t));
    fallGeos.push(g);
    island.add(new THREE.Mesh(g, fallMat));
    fallEnds.push(path[path.length - 1].clone());
  }

  /* ---------------------------------------------------------- spray mist */
  const dot = dotTexture();
  const sprayCount = quality === "high" ? 22 : 12;
  const sprayGeo = new THREE.BufferGeometry();
  const sprayPos = new Float32Array(fallEnds.length * sprayCount * 3);
  const spraySeed = Array.from({ length: fallEnds.length * sprayCount }, () => [Math.random(), Math.random() * Math.PI * 2, 0.4 + Math.random()]);
  sprayGeo.setAttribute("position", new THREE.BufferAttribute(sprayPos, 3));
  const sprayMat = new THREE.PointsMaterial({ map: dot, size: 0.32, transparent: true, opacity: 0.5, depthWrite: false, color: 0xffffff });
  island.add(new THREE.Points(sprayGeo, sprayMat));

  /* --------------------------------------------------------- lake ripples */
  const rippleGeo = new THREE.RingGeometry(0.9, 1.0, 48);
  rippleGeo.rotateX(-Math.PI / 2);
  const rippleMat = new THREE.MeshBasicMaterial({ color: 0xe8f6ff, transparent: true, opacity: 0.5, depthWrite: false });
  const ripples = fallEnds.flatMap((end) =>
    [0, 0.33, 0.66].map((offset) => {
      const m = new THREE.Mesh(rippleGeo, rippleMat.clone());
      m.position.set(end.x, 0.012, end.z);
      island.add(m);
      return { mesh: m, offset };
    }),
  );

  /* ---------------------------------------------------------------- birds */
  const birdCount = quality === "high" ? 5 : 3;
  const birds = createBirds(island, birdCount, (i, t) => {
    const a = i * 1.3 + t * (0.22 + i * 0.03);
    const radius = 2.2 + (i % 3) * 0.45;
    return { x: 0.1 + Math.cos(a) * radius, y: 3.4 + (i % 2) * 0.5 + Math.sin(t * 0.6 + i) * 0.15, z: -2.0 + Math.sin(a) * radius * 0.7, heading: -a };
  });

  /* ------------------------------------------------- low mist wrapping peak */
  const cloudTex = mistTexture();
  const mistBands = (quality === "high"
    ? [
        [0.0, 2.2, 3.4, 0.95],
        [1.2, 2.6, 2.8, 0.85],
        [2.6, 2.0, 3.0, 0.9],
        [4.0, 2.8, 2.6, 0.8],
        [5.2, 2.3, 3.0, 0.85],
        [0.6, 0.6, 3.6, 0.7],
        [3.4, 0.5, 3.2, 0.65],
      ]
    : [
        [0.0, 2.2, 3.2, 0.95],
        [2.1, 2.6, 2.8, 0.85],
        [4.2, 2.1, 3.0, 0.9],
        [1.0, 0.6, 3.4, 0.7],
      ]
  ).map(([angle, y, scale, opacity]) => {
    const mat = new THREE.SpriteMaterial({ map: cloudTex, transparent: true, opacity, depthWrite: false });
    const sprite = new THREE.Sprite(mat);
    sprite.scale.set(scale, scale * 0.32, 1);
    island.add(sprite);
    return { sprite, angle, y, orbit: y > 1 ? 1.7 : 2.6, speed: 0.04 + Math.random() * 0.03 };
  });

  /* ------------------------------------------------------------------ frame */
  let time = 0;
  const fitCamera = (aspect: number) => {
    const dist = fitCameraToDisc(camera, aspect, R, 21);
    // Haze starts just behind the front of the scene, so only the far ridges soften.
    haze.near = dist - 1.5;
    haze.far = dist + 26;
  };

  const draw = () => {
    fallUniforms.uTime.value = time;
    lakeUniforms.uTime.value = time;
    island.rotation.y = Math.sin(time * 0.1) * 0.32;

    for (const r of ripples) {
      const life = (time * 0.45 + r.offset) % 1;
      const scale = 0.06 + life * 0.42;
      r.mesh.scale.set(scale, 1, scale);
      (r.mesh.material as THREE.MeshBasicMaterial).opacity = 0.55 * (1 - life);
    }

    birds.update(time);

    let k = 0;
    for (const end of fallEnds) {
      for (let m = 0; m < sprayCount; m++, k++) {
        const [o, a, sp] = spraySeed[k];
        const life = (o + time * 0.35 * sp) % 1;
        sprayPos[k * 3] = end.x + Math.cos(a) * (0.08 + life * 0.3);
        sprayPos[k * 3 + 1] = 0.05 + life * 0.45;
        sprayPos[k * 3 + 2] = end.z + Math.sin(a) * (0.08 + life * 0.3);
      }
    }
    sprayGeo.getAttribute("position").needsUpdate = true;

    for (const band of mistBands) {
      const a = band.angle + time * band.speed;
      band.sprite.position.set(0.1 + Math.cos(a) * band.orbit, band.y + Math.sin(time * 0.3 + band.angle) * 0.08, -2.0 + Math.sin(a) * band.orbit * 0.7);
    }

    renderer.render(scene, camera);
  };

  return {
    resize(width, height) {
      if (width < 2 || height < 2) return;
      renderer.setSize(width, height, false);
      const px = renderer.getPixelRatio();
      lake.getRenderTarget().setSize(Math.min(1024, Math.round(width * px)), Math.min(1024, Math.round(height * px)));
      fitCamera(width / height);
      draw();
    },
    frame(dt) {
      time += Math.min(dt, 0.1);
      draw();
    },
    dispose() {
      [terrainGeo, lakeGeo, sprayGeo, rippleGeo, ...fallGeos].forEach((g) => g.dispose());
      [terrainMat, fallMat, sprayMat, rippleMat, ...mistBands.map((b) => b.sprite.material)].forEach((m) => m.dispose());
      lake.dispose();
      birds.dispose();
      ripples.forEach((r) => (r.mesh.material as THREE.Material).dispose());
      [dot, cloudTex, envTexture].forEach((t) => t.dispose());
      pmrem.dispose();
      renderer.dispose();
    },
  };
}

export const createScene = createKurinjiScene;
