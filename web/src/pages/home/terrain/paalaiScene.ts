/**
 * Paalai (parched wasteland) landscape in real 3D: cracked sun-baked earth, a dry riverbed,
 * rocky ridges and boulders, bare twisted trees, dry grass in the hot wind, a camel caravan on a
 * dusty path, heat shimmer, a dust devil and circling vultures.
 */
import * as THREE from "three";
import { RoomEnvironment } from "three/examples/jsm/environments/RoomEnvironment.js";
import { createNoise2D, fbm, ridged } from "./noise";
import { rockGeometry } from "./models";
import {
  addWind,
  colourise,
  createBirds,
  createRenderer,
  dotTexture,
  fitCameraToDisc,
  mergeGeometries,
  mistTexture,
  smoothstep,
  type TerrainHandle,
} from "./sceneKit";

const R = 4.6;

/** Dusty caravan path, winding from the front left toward the back right. */
const pathX = (z: number) => -0.4 + 0.55 * Math.sin(z * 0.7 - 0.3) + z * 0.25;
/** Dry riverbed (x as a function of z is awkward here, so use z as a function of x). */
const bedZ = (x: number) => 0.9 + 0.35 * Math.sin(x * 0.9 + 1.2);

function makeHeightField() {
  const n1 = createNoise2D(19);
  const n2 = createNoise2D(87);
  return (x: number, z: number) => {
    const r = Math.hypot(x, z);
    const edge = smoothstep(R * 0.98, R * 0.8, r);
    const ridges = smoothstep(-1.8, -3.6, z) * (0.6 + ridged(n1, x * 0.5 + 2, z * 0.5, 4) * 1.6);
    const mesa = smoothstep(1.3, 0.9, Math.hypot((x - 2.4) * 0.8, z + 1.6)) * 0.55;
    const rolling = fbm(n2, x * 0.55, z * 0.55, 4) * 0.22;
    const bed = (1 - smoothstep(0.0, 0.42, Math.abs(z - bedZ(x)))) * 0.14;
    return (0.25 + ridges + mesa + rolling - bed) * edge;
  };
}

function deadTreeGeometry(variant: number) {
  const parts: THREE.BufferGeometry[] = [];
  const bark = variant ? "#5e4a38" : "#6b5440";
  parts.push(colourise(new THREE.CylinderGeometry(0.035, 0.06, 0.62, 7).rotateZ(0.08).translate(0.02, 0.31, 0), bark));
  const branches: [number, number, number, number, number][] = [
    [0.04, 0.55, 0.32, 0.9, 0.0],
    [0.0, 0.5, 0.3, -0.8, 0.6],
    [0.03, 0.62, 0.26, 0.4, -1.2],
    [0.0, 0.45, 0.22, -0.4, 2.2],
  ];
  for (const [x, y, len, tilt, yaw] of branches) {
    const b = new THREE.CylinderGeometry(0.012, 0.026, len, 5).translate(0, len / 2, 0).rotateZ(tilt).rotateY(yaw).translate(x, y, 0);
    parts.push(colourise(b, bark));
  }
  return mergeGeometries(parts);
}

export function createPaalaiScene(canvas: HTMLCanvasElement, quality: "high" | "low"): TerrainHandle {
  const high = quality === "high";
  const renderer = createRenderer(canvas, quality);
  renderer.toneMappingExposure = 1.05;
  const scene = new THREE.Scene();
  const haze = new THREE.Fog(0xf2c98a, 1, 2);
  scene.fog = haze;
  const pmrem = new THREE.PMREMGenerator(renderer);
  const envTexture = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
  scene.environment = envTexture;
  const camera = new THREE.PerspectiveCamera(24, 0.6, 0.5, 200);
  const world = new THREE.Group();
  scene.add(world);
  const windTime = { value: 0 };

  /* ---------------------------------------------------------------- lights */
  const sun = new THREE.DirectionalLight(0xffc27a, 3.4); // harsh, low, golden-orange sun
  sun.position.set(6, 5, -3);
  sun.castShadow = true;
  sun.shadow.mapSize.set(high ? 2048 : 1024, high ? 2048 : 1024);
  Object.assign(sun.shadow.camera, { left: -6, right: 6, top: 6, bottom: -6, near: 1, far: 30 });
  sun.shadow.bias = -0.0008;
  sun.shadow.normalBias = 0.03;
  scene.add(sun);
  scene.add(new THREE.HemisphereLight(0xffe2b8, 0x5a3a20, 0.75));

  /* --------------------------------------------------------------- terrain */
  const heightAt = makeHeightField();
  const cracks = createNoise2D(5);
  const cn = createNoise2D(41);
  const rings = high ? 160 : 96;
  const segments = high ? 320 : 180;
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
  const ochre = new THREE.Color("#b8743a");
  const redEarth = new THREE.Color("#94461f");
  const bleached = new THREE.Color("#e2bf86");
  const rockCol = new THREE.Color("#8a6a52");
  const crackCol = new THREE.Color("#5e3a22");
  const dust = new THREE.Color("#ead0a0");
  for (let v = 0; v < positions.length / 3; v++) {
    const x = positions[v * 3];
    const z = positions[v * 3 + 2];
    const up = normals.getY(v);
    const n = cn(x * 2.2, z * 2.2) * 0.5 + 0.5;
    c.copy(ochre).lerp(redEarth, n * 0.6).lerp(bleached, smoothstep(0.65, 0.95, n) * 0.5);
    c.lerp(rockCol, smoothstep(0.78, 0.5, up) * 0.85);
    // Cracked mud: thin dark lines where noise crosses zero, strongest in the dry riverbed.
    const inBed = 1 - smoothstep(0.1, 0.45, Math.abs(z - bedZ(x)));
    const line = 1 - smoothstep(0.0, 0.06, Math.abs(cracks(x * 4.5, z * 4.5)));
    c.lerp(bleached, inBed * 0.6);
    c.lerp(crackCol, line * (0.35 + inBed * 0.55));
    // Dusty path.
    c.lerp(dust, (1 - smoothstep(0.08, 0.24, Math.abs(x - pathX(z)))) * 0.75 * smoothstep(-2.0, -1.4, z));
    colours[v * 4] = c.r;
    colours[v * 4 + 1] = c.g;
    colours[v * 4 + 2] = c.b;
    colours[v * 4 + 3] = 1 - smoothstep(0.7, 0.93, Math.hypot(x, z) / R);
  }
  terrainGeo.setAttribute("color", new THREE.BufferAttribute(colours, 4));
  const terrainMat = new THREE.MeshStandardMaterial({ vertexColors: true, transparent: true, roughness: 1, metalness: 0, envMapIntensity: 0.1 });
  const terrain = new THREE.Mesh(terrainGeo, terrainMat);
  terrain.receiveShadow = true;
  world.add(terrain);

  let seed = 31337;
  const rand = () => ((seed = (seed * 16807) % 2147483647) - 1) / 2147483646;
  const m4 = new THREE.Matrix4();
  const q = new THREE.Quaternion();
  const sVec = new THREE.Vector3();
  const pVec = new THREE.Vector3();
  const clearOfPath = (x: number, z: number, gap: number) => Math.abs(x - pathX(z)) > gap;

  /* ---------------------------------------------------------------- rocks */
  const rockGeo = rockGeometry("#7a5a44", "#b08860", 13);
  const rockMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.95, metalness: 0 });
  const rockCount = high ? 34 : 20;
  const rocks = new THREE.InstancedMesh(rockGeo, rockMat, rockCount);
  let rc = 0;
  for (let i = 0; i < rockCount * 4 && rc < rockCount; i++) {
    const a = rand() * Math.PI * 2;
    const r = Math.sqrt(rand()) * R * 0.8;
    const x = Math.cos(a) * r;
    const z = Math.sin(a) * r;
    if (!clearOfPath(x, z, 0.35)) continue;
    const size = 0.08 + rand() * 0.22 + (z < -1.4 ? 0.12 : 0);
    pVec.set(x, heightAt(x, z) + size * 0.2, z);
    q.setFromEuler(new THREE.Euler(0, rand() * Math.PI * 2, (rand() - 0.5) * 0.3));
    sVec.set(size * (1 + rand() * 0.5), size * (0.8 + rand() * 0.6), size);
    rocks.setMatrixAt(rc++, m4.compose(pVec, q, sVec));
  }
  rocks.count = rc;
  rocks.castShadow = rocks.receiveShadow = true;
  world.add(rocks);

  /* ----------------------------------------------------- trees and shrubs */
  const plantMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.9, metalness: 0 });
  addWind(plantMat, windTime, 0.02);
  const deadGeo = deadTreeGeometry(0);
  const place = (geo: THREE.BufferGeometry, count: number, scaleMin: number, scaleMax: number, gap: number) => {
    const mesh = new THREE.InstancedMesh(geo, plantMat, count);
    let n = 0;
    for (let i = 0; i < count * 20 && n < count; i++) {
      const a = rand() * Math.PI * 2;
      const r = Math.sqrt(rand()) * R * 0.78;
      const x = Math.cos(a) * r;
      const z = Math.sin(a) * r;
      if (!clearOfPath(x, z, gap) || z < -2.6) continue;
      pVec.set(x, heightAt(x, z) - 0.01, z);
      q.setFromEuler(new THREE.Euler(0, rand() * Math.PI * 2, 0));
      sVec.setScalar(scaleMin + rand() * (scaleMax - scaleMin));
      mesh.setMatrixAt(n++, m4.compose(pVec, q, sVec));
    }
    mesh.count = n;
    mesh.castShadow = true;
    world.add(mesh);
    return mesh;
  };
  place(deadGeo, high ? 12 : 7, 1.1, 2.0, 0.55);

  // Dry grass tufts swaying in the hot wind.
  const tuftGeo = new THREE.ConeGeometry(0.03, 0.14, 4).translate(0, 0.07, 0);
  const grassMat = new THREE.MeshStandardMaterial({ roughness: 0.9, metalness: 0 });
  addWind(grassMat, windTime, 0.25);
  const tuftCount = high ? 520 : 260;
  const grass = new THREE.InstancedMesh(tuftGeo, grassMat, tuftCount);
  const colourVec = new THREE.Color();
  let gc = 0;
  for (let i = 0; i < tuftCount * 4 && gc < tuftCount; i++) {
    const x = (rand() - 0.5) * 2 * R * 0.8;
    const z = (rand() - 0.5) * 2 * R * 0.8;
    if (Math.hypot(x, z) > R * 0.8 || !clearOfPath(x, z, 0.2) || Math.abs(z - bedZ(x)) < 0.35) continue;
    pVec.set(x, heightAt(x, z) - 0.01, z);
    q.setFromEuler(new THREE.Euler((rand() - 0.5) * 0.3, rand() * Math.PI, (rand() - 0.5) * 0.3));
    sVec.setScalar(0.7 + rand() * 0.7);
    grass.setMatrixAt(gc, m4.compose(pVec, q, sVec));
    grass.setColorAt(gc, colourVec.set(rand() < 0.5 ? "#c9a052" : "#a8823e"));
    gc++;
  }
  grass.count = gc;
  world.add(grass);

  /* ----------------------------------------------------------------- camels */
  const camelMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.9, metalness: 0 });
  const camelParts = (() => {
    const fur = "#9a6a3c";
    const furDark = "#6e4626";
    const body = mergeGeometries([
      colourise(new THREE.SphereGeometry(0.16, 16, 12).scale(1.45, 0.82, 0.78).translate(0, 0.42, 0), fur),
      colourise(new THREE.SphereGeometry(0.11, 14, 10).scale(1.1, 0.95, 0.9).translate(-0.02, 0.58, 0), furDark), // hump
      colourise(new THREE.CylinderGeometry(0.04, 0.055, 0.32, 8).rotateZ(-0.75).translate(0.27, 0.56, 0), fur), // neck
    ]);
    const head = mergeGeometries([
      colourise(new THREE.SphereGeometry(0.055, 12, 10).scale(1.6, 0.85, 0.85).translate(0.05, 0, 0), fur),
      colourise(new THREE.SphereGeometry(0.018, 6, 6).translate(-0.02, 0.05, 0.03), furDark), // ears
      colourise(new THREE.SphereGeometry(0.018, 6, 6).translate(-0.02, 0.05, -0.03), furDark),
    ]);
    const leg = colourise(new THREE.CylinderGeometry(0.022, 0.017, 0.34, 6).translate(0, -0.17, 0), furDark);
    const resting = mergeGeometries([
      colourise(new THREE.SphereGeometry(0.16, 16, 12).scale(1.45, 0.7, 0.85).translate(0, 0.12, 0), fur),
      colourise(new THREE.SphereGeometry(0.11, 14, 10).scale(1.1, 0.95, 0.9).translate(-0.02, 0.26, 0), furDark),
      colourise(new THREE.CylinderGeometry(0.04, 0.055, 0.3, 8).rotateZ(-0.6).translate(0.26, 0.26, 0), fur),
      colourise(new THREE.SphereGeometry(0.055, 12, 10).scale(1.6, 0.85, 0.85).translate(0.39, 0.4, 0), fur),
    ]);
    return { body, head, leg, resting, geometries: [body, head, leg, resting] };
  })();
  type Camel = { root: THREE.Group; head: THREE.Mesh; legs: THREE.Mesh[]; offset: number };
  const caravan: Camel[] = [0, 1, 2].map((i) => {
    const root = new THREE.Group();
    const bodyMesh = new THREE.Mesh(camelParts.body, camelMat);
    const head = new THREE.Mesh(camelParts.head, camelMat);
    head.position.set(0.38, 0.68, 0);
    const legs = [
      [0.13, 0.08],
      [0.13, -0.08],
      [-0.15, 0.08],
      [-0.15, -0.08],
    ].map(([x, z]) => {
      const l = new THREE.Mesh(camelParts.leg, camelMat);
      l.position.set(x, 0.34, z);
      l.castShadow = true;
      root.add(l);
      return l;
    });
    bodyMesh.castShadow = head.castShadow = true;
    root.add(bodyMesh, head);
    root.scale.setScalar(1.7);
    world.add(root);
    return { root, head, legs, offset: i * 0.13 };
  });
  const restingCamel = new THREE.Mesh(camelParts.resting, camelMat);
  restingCamel.position.set(-1.7, heightAt(-1.7, 1.4), 1.4);
  restingCamel.rotation.y = 2.3;
  restingCamel.scale.setScalar(1.7);
  restingCamel.castShadow = true;
  world.add(restingCamel);

  /* ------------------------------------------------- heat haze and dust devil */
  const mistTex = mistTexture(0.6);
  const shimmer = [
    [0.0, 0.35, -1.6, 4.4, 0.35],
    [-1.4, 0.3, -0.6, 3.2, 0.22],
  ].map(([x, y, z, s, o]) => {
    const sp = new THREE.Sprite(new THREE.SpriteMaterial({ map: mistTex, color: 0xffd9a0, transparent: true, opacity: o, depthWrite: false }));
    sp.position.set(x, y, z);
    sp.scale.set(s, s * 0.2, 1);
    world.add(sp);
    return { sp, x, o };
  });
  // Mirage: a pale, flickering sheet low over the distant ground.
  const mirageMat = new THREE.MeshBasicMaterial({ color: 0xcfe2f0, transparent: true, opacity: 0.25, depthWrite: false });
  const mirageGeo = new THREE.PlaneGeometry(2.4, 0.5).rotateX(-Math.PI / 2);
  const mirage = new THREE.Mesh(mirageGeo, mirageMat);
  mirage.position.set(-0.4, heightAt(-0.4, -1.9) + 0.03, -1.9);
  world.add(mirage);

  const dot = dotTexture();
  const dustCount = high ? 140 : 70;
  const dustPos = new Float32Array(dustCount * 3);
  const dustSeed = Array.from({ length: dustCount }, () => [rand(), rand() * Math.PI * 2]);
  const dustGeo = new THREE.BufferGeometry();
  dustGeo.setAttribute("position", new THREE.BufferAttribute(dustPos, 3));
  const dustMat = new THREE.PointsMaterial({ map: dot, size: 0.07, color: 0xd9b07a, transparent: true, opacity: 0.6, depthWrite: false });
  world.add(new THREE.Points(dustGeo, dustMat));

  /* --------------------------------------------------------------- vultures */
  const vultures = createBirds(world, high ? 4 : 3, (i, t) => {
    const a = t * 0.16 + (i / 4) * Math.PI * 2;
    const radius = 1.4 + (i % 2) * 0.5;
    return { x: 0.6 + Math.cos(a) * radius, y: 3.0 + i * 0.22, z: -0.9 + Math.sin(a) * radius * 0.7, heading: -a };
  }, 0x2a1d16);

  /* ------------------------------------------------------------------ frame */
  let time = 0;
  const draw = () => {
    windTime.value = time;
    world.rotation.y = Math.sin(time * 0.1) * 0.3;

    // Camel caravan walks the path in a line, looping from the front toward the ridges.
    for (const camel of caravan) {
      const span = 4.6;
      const zPos = 2.6 - ((((time * 0.09 + camel.offset) % 1) + 1) % 1) * span;
      const x = pathX(zPos);
      camel.root.position.set(x, heightAt(x, zPos), zPos);
      const ahead = pathX(zPos - 0.1);
      // Models face +x; turn them to walk toward -z along the path.
      camel.root.rotation.y = Math.atan2(0.1, ahead - x);
      const stride = time * 4 + camel.offset * 20;
      // Diagonal legs move together (front-left with back-right, front-right with back-left).
      camel.legs.forEach((leg, k) => (leg.rotation.z = Math.sin(stride + (k === 0 || k === 3 ? 0 : Math.PI)) * 0.35));
      camel.head.position.y = 0.68 + Math.sin(stride * 2) * 0.012;
      camel.head.rotation.z = Math.sin(stride) * 0.08;
      camel.root.visible = zPos < 2.4 && zPos > -1.8;
    }
    restingCamel.rotation.z = Math.sin(time * 0.6) * 0.01;

    for (const s of shimmer) {
      s.sp.position.x = s.x + Math.sin(time * 0.7 + s.x) * 0.15;
      s.sp.scale.y = s.sp.scale.x * (0.2 + Math.sin(time * 2.3 + s.x) * 0.03);
      (s.sp.material as THREE.SpriteMaterial).opacity = s.o * (0.75 + 0.25 * Math.sin(time * 1.7 + s.x));
    }
    mirageMat.opacity = 0.18 + Math.sin(time * 2.1) * 0.08;

    // Dust devil: a spinning column drifting slowly across the plain.
    const cx = 1.2 + Math.sin(time * 0.07) * 1.4;
    const cz = 0.2 + Math.cos(time * 0.05) * 0.8;
    const groundY = heightAt(cx, cz);
    for (let i = 0; i < dustCount; i++) {
      const [o, a] = dustSeed[i];
      const life = (o + time * 0.25) % 1;
      const ang = a + time * 4 + life * 6;
      const rad = 0.04 + life * 0.28;
      dustPos[i * 3] = cx + Math.cos(ang) * rad;
      dustPos[i * 3 + 1] = groundY + life * 1.3;
      dustPos[i * 3 + 2] = cz + Math.sin(ang) * rad;
    }
    dustGeo.getAttribute("position").needsUpdate = true;

    vultures.update(time);
    renderer.render(scene, camera);
  };

  return {
    resize(width, height) {
      if (width < 2 || height < 2) return;
      renderer.setSize(width, height, false);
      const dist = fitCameraToDisc(camera, width / height, R, 27);
      haze.near = dist + 2;
      haze.far = dist + 26;
      draw();
    },
    frame(dt) {
      time += Math.min(dt, 0.1);
      draw();
    },
    dispose() {
      [terrainGeo, rockGeo, deadGeo, tuftGeo, mirageGeo, dustGeo, ...camelParts.geometries].forEach((g) => g.dispose());
      [terrainMat, rockMat, plantMat, grassMat, camelMat, mirageMat, dustMat, ...shimmer.map((s) => s.sp.material)].forEach((m) => m.dispose());
      [mistTex, dot, envTexture].forEach((t) => t.dispose());
      vultures.dispose();
      pmrem.dispose();
      renderer.dispose();
    },
  };
}

export const createScene = createPaalaiScene;
