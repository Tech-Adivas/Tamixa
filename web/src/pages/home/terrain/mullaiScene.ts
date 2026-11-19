/**
 * Mullai (forest and pasture) landscape in real 3D, styled after a sunlit forest valley:
 * tall pines and leafy trees, a rocky stream running toward the viewer, a cascade over mossy
 * rocks, low mist with golden light shafts, distant misty peaks, white jasmine (mullai)
 * flowers and a flock of birds. Floats over the hero with edges fading into the background.
 */
import * as THREE from "three";
import { RoomEnvironment } from "three/examples/jsm/environments/RoomEnvironment.js";
import { createNoise2D, fbm } from "./noise";
import {
  createBirds,
  createRenderer,
  dotTexture,
  downhillPath,
  fitCameraToDisc,
  flowingWaterMaterial,
  mistTexture,
  ribbonAlongPath,
  smoothstep,
  addWind,
  mergeGeometries,
  colourise,
  type TerrainHandle,
} from "./sceneKit";
import { rockGeometry } from "./models";

const R = 4.6;

/** Stream centre line: winds from the back of the valley toward the viewer. */
const streamX = (z: number) => 0.55 * Math.sin(z * 0.85 + 0.6) + 0.12 * z;

function makeHeightField() {
  const n1 = createNoise2D(17);
  const n2 = createNoise2D(53);
  return (x: number, z: number) => {
    const r = Math.hypot(x, z);
    const edge = smoothstep(R * 0.98, R * 0.8, r);
    // Valley rising toward the back and the sides.
    const back = smoothstep(1.0, -3.8, z) * 1.25;
    const sides = Math.pow(Math.abs(x) / R, 2) * 1.6;
    // Rocky ledge on the left for the cascade.
    const ledge = Math.exp(-((x + 2.0) ** 2 + (z + 0.6) ** 2) / (2 * 0.75 * 0.75)) * 1.1;
    // Distant misty peaks at the very back.
    const peaks =
      Math.pow(Math.max(0, 1 - Math.hypot(x - 0.4, (z + 3.9) * 1.3) / 1.7), 1.5) * 3.8 +
      Math.pow(Math.max(0, 1 - Math.hypot(x + 1.6, (z + 4.1) * 1.4) / 1.3), 1.4) * 2.2;
    const rolling = fbm(n1, x * 0.6, z * 0.6, 4) * 0.35 + fbm(n2, x * 2.2, z * 2.2, 3) * 0.06;
    // Carve the stream bed.
    const d = Math.abs(x - streamX(z));
    const channel = (1 - smoothstep(0.0, 0.55, d)) * 0.32;
    return (0.35 + back + sides + ledge + peaks + rolling - channel) * edge;
  };
}

/** Golden light shaft texture (soft vertical beam). */
function beamTexture() {
  const c = document.createElement("canvas");
  c.width = 64;
  c.height = 256;
  const g = c.getContext("2d");
  if (g) {
    const h = g.createLinearGradient(0, 0, 64, 0);
    h.addColorStop(0, "rgba(255,226,150,0)");
    h.addColorStop(0.5, "rgba(255,226,150,0.9)");
    h.addColorStop(1, "rgba(255,226,150,0)");
    g.fillStyle = h;
    g.fillRect(0, 0, 64, 256);
    g.globalCompositeOperation = "destination-in";
    const v = g.createLinearGradient(0, 0, 0, 256);
    v.addColorStop(0, "rgba(0,0,0,0.9)");
    v.addColorStop(1, "rgba(0,0,0,0)");
    g.fillStyle = v;
    g.fillRect(0, 0, 64, 256);
  }
  const t = new THREE.CanvasTexture(c);
  t.colorSpace = THREE.SRGBColorSpace;
  return t;
}

export function createMullaiScene(canvas: HTMLCanvasElement, quality: "high" | "low"): TerrainHandle {
  const high = quality === "high";
  const renderer = createRenderer(canvas, quality);
  const scene = new THREE.Scene();
  const haze = new THREE.Fog(0xd8e2cc, 1, 2);
  scene.fog = haze;
  const pmrem = new THREE.PMREMGenerator(renderer);
  const envTexture = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
  scene.environment = envTexture;

  const camera = new THREE.PerspectiveCamera(24, 0.6, 0.5, 200);
  const world = new THREE.Group();
  scene.add(world);
  const windTime = { value: 0 };

  /* ---------------------------------------------------------------- lights */
  // Low golden sun from the back left, like early morning light through the trees.
  const sun = new THREE.DirectionalLight(0xffd9a0, 3.0);
  sun.position.set(-5, 6, -6);
  sun.castShadow = true;
  sun.shadow.mapSize.set(high ? 2048 : 1024, high ? 2048 : 1024);
  Object.assign(sun.shadow.camera, { left: -6, right: 6, top: 6, bottom: -6, near: 1, far: 30 });
  sun.shadow.bias = -0.0008;
  sun.shadow.normalBias = 0.03;
  scene.add(sun);
  const fill = new THREE.DirectionalLight(0xbcd6ff, 0.9);
  fill.position.set(4, 5, 6);
  scene.add(fill);
  scene.add(new THREE.HemisphereLight(0xdff0ff, 0x2a3a1c, 0.75));

  /* --------------------------------------------------------------- terrain */
  const heightAt = makeHeightField();
  const colourNoise = createNoise2D(71);
  const rings = high ? 150 : 90;
  const segments = high ? 300 : 170;
  const positions: number[] = [0, heightAt(0, 0), 0];
  for (let i = 1; i <= rings; i++) {
    const r = (i / rings) * (R - 0.02);
    for (let s = 0; s < segments; s++) {
      const a = (s / segments) * Math.PI * 2;
      positions.push(Math.cos(a) * r, heightAt(Math.cos(a) * r, Math.sin(a) * r), Math.sin(a) * r);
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
  const moss = new THREE.Color("#2f5422");
  const grass = new THREE.Color("#4f7a2e");
  const earth = new THREE.Color("#5a4a34");
  const rock = new THREE.Color("#6f706c");
  const bed = new THREE.Color("#2e3c34");
  const snow = new THREE.Color("#eef3f8");
  const farForest = new THREE.Color("#2f5a3a");
  for (let v = 0; v < positions.length / 3; v++) {
    const x = positions[v * 3];
    const h = positions[v * 3 + 1];
    const z = positions[v * 3 + 2];
    const up = normals.getY(v);
    const n = colourNoise(x * 2.5, z * 2.5) * 0.5 + 0.5;
    c.copy(moss).lerp(grass, n * 0.7);
    c.lerp(earth, smoothstep(0.7, 0.95, n) * 0.4);
    c.lerp(rock, smoothstep(0.75, 0.5, up) * 0.85);
    const d = Math.abs(x - streamX(z));
    c.lerp(bed, (1 - smoothstep(0.1, 0.5, d)) * 0.8);
    if (z < -3.0) c.lerp(farForest, smoothstep(-3.0, -3.5, z) * 0.7);
    c.lerp(snow, smoothstep(2.4, 3.0, h) * smoothstep(0.4, 0.7, up));
    colours[v * 4] = c.r;
    colours[v * 4 + 1] = c.g;
    colours[v * 4 + 2] = c.b;
    colours[v * 4 + 3] = 1 - smoothstep(0.7, 0.93, Math.hypot(x, z) / R);
  }
  terrainGeo.setAttribute("color", new THREE.BufferAttribute(colours, 4));
  const terrainMat = new THREE.MeshStandardMaterial({ vertexColors: true, transparent: true, roughness: 0.95, metalness: 0, envMapIntensity: 0.15 });
  const terrain = new THREE.Mesh(terrainGeo, terrainMat);
  terrain.receiveShadow = true;
  world.add(terrain);

  /* ---------------------------------------------------------------- stream */
  const streamPath: THREE.Vector3[] = [];
  for (let z = -3.2; z <= R * 0.86; z += 0.05) {
    const x = streamX(z);
    streamPath.push(new THREE.Vector3(x, heightAt(x, z) + 0.09, z));
  }
  const streamGeo = ribbonAlongPath(streamPath, (t) => 0.2 + t * 0.32);
  const streamBaseMat = new THREE.MeshPhysicalMaterial({ color: 0x2f78b8, roughness: 0.05, metalness: 0, transparent: true, opacity: 0.92, clearcoat: 1, envMapIntensity: 1.4, fog: false });
  const streamMesh = new THREE.Mesh(streamGeo, streamBaseMat);
  streamMesh.renderOrder = 2; // draw after the (transparent-edged) ground so the water stays visible
  world.add(streamMesh);
  const { material: foamMat, uniforms: foamUniforms } = flowingWaterMaterial({ speed: 4, density: 70, tint: [0.55, 0.78, 0.95], alpha: 0.28 });
  const foamGeo = ribbonAlongPath(
    streamPath.map((p) => p.clone().setY(p.y + 0.008)),
    (t) => 0.12 + t * 0.2,
  );
  const foamMesh = new THREE.Mesh(foamGeo, foamMat);
  foamMesh.renderOrder = 3;
  world.add(foamMesh);

  /* --------------------------------------------------------------- cascade */
  const { material: fallMat, uniforms: fallUniforms } = flowingWaterMaterial({ speed: 8, alpha: 0.9 });
  const cascadePath = downhillPath(heightAt, -2.15, -0.75, 0.0, 0.05, 0.035);
  const cascadeGeo = ribbonAlongPath(cascadePath, (t) => 0.12 + t * 0.12);
  const cascadeMesh = new THREE.Mesh(cascadeGeo, fallMat);
  cascadeMesh.renderOrder = 3;
  world.add(cascadeMesh);

  /* ----------------------------------------------------------------- rocks */
  const rockGeo = rockGeometry("#707370", "#4f7a2c", 9);
  const rockMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.9, metalness: 0 });
  const rockCount = high ? 30 : 18;
  const rocks = new THREE.InstancedMesh(rockGeo, rockMat, rockCount);
  rocks.castShadow = true;
  rocks.receiveShadow = true;
  const m4 = new THREE.Matrix4();
  const q = new THREE.Quaternion();
  const sVec = new THREE.Vector3();
  const pVec = new THREE.Vector3();
  let seed = 12345;
  const rand = () => ((seed = (seed * 16807) % 2147483647) - 1) / 2147483646;
  for (let i = 0; i < rockCount; i++) {
    const z = -2.4 + rand() * (R * 0.85 + 2.4);
    const side = rand() < 0.5 ? -1 : 1;
    const x = streamX(z) + side * (0.25 + rand() * 0.5);
    const size = 0.09 + rand() * 0.18 + (i < 6 ? 0.12 : 0);
    pVec.set(x, heightAt(x, z) + size * 0.25, z);
    q.setFromEuler(new THREE.Euler(0, rand() * Math.PI * 2, (rand() - 0.5) * 0.3));
    sVec.set(size * (1 + rand() * 0.4), size, size);
    rocks.setMatrixAt(i, m4.compose(pVec, q, sVec));
  }
  world.add(rocks);

  /* ----------------------------------------------------------------- trees */
  // Pines: three stacked cones on a trunk.
  const pineGeo = (() => {
    const parts: THREE.BufferGeometry[] = [];
    const trunk = new THREE.CylinderGeometry(0.035, 0.05, 0.45, 6).translate(0, 0.22, 0);
    parts.push(colourise(trunk, "#4a3424"));
    [
      [0.34, 0.55, 0.55],
      [0.27, 0.48, 0.85],
      [0.19, 0.42, 1.12],
    ].forEach(([r, h, y], k) => parts.push(colourise(new THREE.ConeGeometry(r, h, 8).translate(0, y, 0), ["#173a22", "#1c4526", "#22502c"][k])));
    return mergeGeometries(parts);
  })();
  // Leafy trees: a trunk with a cluster of rounded crowns.
  const leafyGeo = (() => {
    const parts: THREE.BufferGeometry[] = [];
    parts.push(colourise(new THREE.CylinderGeometry(0.04, 0.06, 0.6, 6).translate(0, 0.3, 0), "#4a3424"));
    [
      [0, 0.75, 0, 0.3, "#2f5e26"],
      [0.16, 0.66, 0.05, 0.22, "#3a6c2c"],
      [-0.15, 0.68, -0.04, 0.22, "#284f22"],
      [0.02, 0.92, 0.0, 0.2, "#467a32"],
    ].forEach(([x, y, z, r, hex]) => parts.push(colourise(new THREE.IcosahedronGeometry(r as number, 1).translate(x as number, y as number, z as number), hex as string)));
    return mergeGeometries(parts);
  })();
  const treeMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.85, metalness: 0 });
  addWind(treeMat, windTime, 0.035);
  const pineCount = high ? 80 : 46;
  const leafyCount = high ? 34 : 20;
  const pines = new THREE.InstancedMesh(pineGeo, treeMat, pineCount);
  const leafy = new THREE.InstancedMesh(leafyGeo, treeMat, leafyCount);
  pines.castShadow = leafy.castShadow = true;
  const placeTrees = (mesh: THREE.InstancedMesh, count: number, scaleMin: number, scaleMax: number) => {
    let placed = 0;
    let guard = 0;
    while (placed < count && guard++ < count * 40) {
      const a = rand() * Math.PI * 2;
      const r = Math.sqrt(rand()) * R * 0.86;
      const x = Math.cos(a) * r;
      const z = Math.sin(a) * r;
      // Keep a wide open valley down the middle (stream view to the peaks), trees frame the sides.
      const open = z > -2.6 ? 1.15 + (z + 2.6) * 0.12 : 0.6;
      if (Math.abs(x - streamX(z)) < open) continue;
      if (z > 2.0 && Math.abs(x) < 2.2) continue; // keep the foreground view open
      if (z < -3.3) continue; // distant peaks stay bare
      const scale = scaleMin + rand() * (scaleMax - scaleMin) + Math.max(0, Math.abs(x) - 1.8) * 0.35; // taller framing trees at the sides
      pVec.set(x, heightAt(x, z) - 0.02, z);
      q.setFromEuler(new THREE.Euler(0, rand() * Math.PI * 2, 0));
      sVec.setScalar(scale);
      mesh.setMatrixAt(placed++, m4.compose(pVec, q, sVec));
    }
    mesh.count = placed;
  };
  placeTrees(pines, pineCount, 0.9, 1.7);
  placeTrees(leafy, leafyCount, 0.8, 1.4);
  world.add(pines, leafy);

  /* ------------------------------------------------- jasmine (mullai) flowers */
  const dot = dotTexture();
  const flowerCount = high ? 160 : 80;
  const flowerPos = new Float32Array(flowerCount * 3);
  for (let i = 0; i < flowerCount; i++) {
    const z = -2.2 + rand() * (R * 0.8 + 2.2);
    const x = (rand() - 0.5) * 2 * R * 0.75;
    if (Math.abs(x - streamX(z)) < 0.35) {
      i--;
      continue;
    }
    flowerPos.set([x, heightAt(x, z) + 0.04, z], i * 3);
  }
  const flowerGeo = new THREE.BufferGeometry();
  flowerGeo.setAttribute("position", new THREE.BufferAttribute(flowerPos, 3));
  const flowerMat = new THREE.PointsMaterial({ map: dot, size: 0.07, transparent: true, depthWrite: false, color: 0xffffff });
  world.add(new THREE.Points(flowerGeo, flowerMat));

  /* ------------------------------------------------- mist and light shafts */
  const mistTex = mistTexture(0.65);
  const mists = (high
    ? [
        [-0.6, 1.0, -2.6, 3.6, 0.8],
        [1.4, 1.2, -2.9, 3.2, 0.7],
        [0.3, 0.55, -1.4, 3.0, 0.45],
        [-1.8, 0.75, -0.6, 2.4, 0.4],
      ]
    : [
        [-0.4, 1.0, -2.6, 3.6, 0.8],
        [1.2, 0.6, -1.4, 3.0, 0.5],
      ]
  ).map(([x, y, z, s, o]) => {
    const sp = new THREE.Sprite(new THREE.SpriteMaterial({ map: mistTex, transparent: true, opacity: o, depthWrite: false }));
    sp.position.set(x, y, z);
    sp.scale.set(s, s * 0.3, 1);
    world.add(sp);
    return { sp, x, o };
  });

  const beamTex = beamTexture();
  const beams = [
    [-1.6, 2.2, -1.6, 1.0, 0.5],
    [-0.6, 2.3, -2.0, 0.8, 0.42],
    [0.6, 2.2, -2.3, 0.9, 0.34],
  ].map(([x, y, z, w, o], i) => {
    const mat = new THREE.MeshBasicMaterial({ map: beamTex, transparent: true, opacity: o, depthWrite: false, blending: THREE.AdditiveBlending, side: THREE.DoubleSide, fog: false });
    const mesh = new THREE.Mesh(new THREE.PlaneGeometry(w, 4.2), mat);
    mesh.position.set(x, y, z);
    mesh.rotation.z = -0.42;
    world.add(mesh);
    return { mesh, o, phase: i * 1.7 };
  });

  /* ---------------------------------------------------------------- birds */
  const birds = createBirds(world, high ? 7 : 4, (i, t) => {
    // A loose flock sweeping across the valley.
    const lane = (i % 3) - 1;
    const a = t * 0.18 + i * 0.35;
    const x = Math.sin(a) * 3.0 + lane * 0.25;
    const z = -1.6 + Math.cos(a * 0.7) * 1.2 + lane * 0.2;
    const y = 2.4 + (i % 4) * 0.18 + Math.sin(t * 0.8 + i) * 0.12;
    return { x, y, z, heading: Math.atan2(Math.cos(a) * 3.0, -Math.sin(a * 0.7) * 0.84) - Math.PI / 2 };
  }, 0x23202a);

  /* ------------------------------------------------------------------ frame */
  let time = 0;
  const draw = () => {
    windTime.value = time;
    foamUniforms.uTime.value = time;
    fallUniforms.uTime.value = time;
    world.rotation.y = Math.sin(time * 0.1) * 0.3;
    for (const m of mists) {
      m.sp.position.x = m.x + Math.sin(time * 0.12 + m.x) * 0.5;
      (m.sp.material as THREE.SpriteMaterial).opacity = m.o * (0.8 + 0.2 * Math.sin(time * 0.3 + m.x));
    }
    for (const b of beams) (b.mesh.material as THREE.MeshBasicMaterial).opacity = b.o * (0.65 + 0.35 * Math.sin(time * 0.5 + b.phase));
    birds.update(time);
    renderer.render(scene, camera);
  };

  return {
    resize(width, height) {
      if (width < 2 || height < 2) return;
      renderer.setSize(width, height, false);
      const dist = fitCameraToDisc(camera, width / height, R, 19);
      haze.near = dist + 1;
      haze.far = dist + 24;
      draw();
    },
    frame(dt) {
      time += Math.min(dt, 0.1);
      draw();
    },
    dispose() {
      [terrainGeo, streamGeo, foamGeo, cascadeGeo, rockGeo, pineGeo, leafyGeo, flowerGeo, ...beams.map((b) => b.mesh.geometry)].forEach((g) => g.dispose());
      [terrainMat, streamBaseMat, foamMat, fallMat, rockMat, treeMat, flowerMat, ...mists.map((m) => m.sp.material), ...beams.map((b) => b.mesh.material)].forEach((m) => m.dispose());
      [dot, mistTex, beamTex, envTexture].forEach((t) => t.dispose());
      birds.dispose();
      pmrem.dispose();
      renderer.dispose();
    },
  };
}

export const createScene = createMullaiScene;
