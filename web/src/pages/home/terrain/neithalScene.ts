/**
 * Neithal (seashore) landscape in real 3D: a Tamil fishing village beach with rolling sea, surf
 * washing on the sand, kattumaram log boats, fisherfolk hauling and mending nets, salt pans,
 * coconut palms, a backwater lagoon with neithal (water lily) flowers and seagulls.
 */
import * as THREE from "three";
import { RoomEnvironment } from "three/examples/jsm/environments/RoomEnvironment.js";
import { createNoise2D, fbm } from "./noise";
import { hutGeometry, palmGeometry, personGeometry } from "./models";
import {
  addWind,
  colourise,
  createBirds,
  createRenderer,
  dotTexture,
  fitCameraToDisc,
  flowingWaterMaterial,
  mergeGeometries,
  ribbonAlongPath,
  smoothstep,
  type TerrainHandle,
} from "./sceneKit";

const R = 4.6;

/** Shoreline: sand in front (z greater), sea behind. */
const shoreZ = (x: number) => 0.35 + 0.32 * Math.sin(x * 0.62 + 0.8);

/** Backwater lagoon centre (neithal flowers). */
const LAGOON = new THREE.Vector2(2.3, 2.1);

function makeHeightField() {
  const n1 = createNoise2D(31);
  return (x: number, z: number) => {
    const r = Math.hypot(x, z);
    const edge = smoothstep(R * 0.98, R * 0.8, r);
    const d = z - shoreZ(x); // >0 on land
    const beach = d > 0 ? 0.04 + d * 0.07 + smoothstep(1.2, 3.2, d) * 0.18 : d * 0.25;
    const dunes = d > 0 ? fbm(n1, x * 0.9, z * 0.9, 3) * 0.06 * smoothstep(0.2, 1.4, d) : 0;
    const lagoon = Math.exp(-((x - LAGOON.x) ** 2 + ((z - LAGOON.y) * 1.3) ** 2) / (2 * 0.5 * 0.5)) * 0.32;
    return (beach + dunes - lagoon) * edge;
  };
}

function kattumaramGeometry(withSail: boolean) {
  const parts: THREE.BufferGeometry[] = [];
  for (let i = -2; i <= 2; i++) {
    const log = new THREE.CylinderGeometry(0.035, 0.035, 0.62 - Math.abs(i) * 0.06, 8).rotateZ(Math.PI / 2).translate(0, 0.03, i * 0.068);
    parts.push(colourise(log, i % 2 ? "#7a5232" : "#8a5e3a"));
  }
  parts.push(colourise(new THREE.BoxGeometry(0.02, 0.025, 0.36).translate(-0.18, 0.07, 0), "#5a3a22"));
  parts.push(colourise(new THREE.BoxGeometry(0.02, 0.025, 0.36).translate(0.16, 0.07, 0), "#5a3a22"));
  if (withSail) {
    parts.push(colourise(new THREE.CylinderGeometry(0.008, 0.01, 0.62, 6).translate(0, 0.37, 0), "#6a4a2a"));
    const sail = new THREE.BufferGeometry();
    sail.setAttribute("position", new THREE.Float32BufferAttribute([0, 0.66, 0, 0, 0.12, 0, 0.32, 0.14, 0, 0, 0.66, 0, 0.32, 0.14, 0, 0, 0.12, 0], 3));
    sail.computeVertexNormals();
    parts.push(colourise(sail, "#f1e6cc"));
  }
  return mergeGeometries(parts);
}

function netTexture() {
  const c = document.createElement("canvas");
  c.width = c.height = 128;
  const g = c.getContext("2d");
  if (g) {
    g.strokeStyle = "rgba(60,70,80,0.9)";
    g.lineWidth = 2;
    for (let i = 0; i <= 128; i += 12) {
      g.beginPath();
      g.moveTo(i, 0);
      g.lineTo(i - 40, 128);
      g.stroke();
      g.beginPath();
      g.moveTo(i - 40, 0);
      g.lineTo(i, 128);
      g.stroke();
    }
  }
  const t = new THREE.CanvasTexture(c);
  t.wrapS = t.wrapT = THREE.RepeatWrapping;
  t.repeat.set(3, 1.5);
  return t;
}

export function createNeithalScene(canvas: HTMLCanvasElement, quality: "high" | "low"): TerrainHandle {
  const high = quality === "high";
  const renderer = createRenderer(canvas, quality);
  const scene = new THREE.Scene();
  const haze = new THREE.Fog(0xcfe6f2, 1, 2);
  scene.fog = haze;
  const pmrem = new THREE.PMREMGenerator(renderer);
  const envTexture = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
  scene.environment = envTexture;
  const camera = new THREE.PerspectiveCamera(24, 0.6, 0.5, 200);
  const world = new THREE.Group();
  scene.add(world);
  const windTime = { value: 0 };

  /* ---------------------------------------------------------------- lights */
  const sun = new THREE.DirectionalLight(0xfff0d6, 3.0);
  sun.position.set(-3, 6, -7); // low sun over the sea for glints
  sun.castShadow = true;
  sun.shadow.mapSize.set(high ? 2048 : 1024, high ? 2048 : 1024);
  Object.assign(sun.shadow.camera, { left: -6, right: 6, top: 6, bottom: -6, near: 1, far: 30 });
  sun.shadow.bias = -0.0008;
  sun.shadow.normalBias = 0.03;
  scene.add(sun);
  const fill = new THREE.DirectionalLight(0xcfe6ff, 1.0);
  fill.position.set(4, 5, 6);
  scene.add(fill);
  scene.add(new THREE.HemisphereLight(0xdff2ff, 0x8a7a5a, 0.8));

  /* ----------------------------------------------------------- sand terrain */
  const heightAt = makeHeightField();
  const cn = createNoise2D(77);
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
  const colours = new Float32Array((positions.length / 3) * 4);
  const c = new THREE.Color();
  const drySand = new THREE.Color("#e6d3a3");
  const wetSand = new THREE.Color("#b49b6a");
  const grassy = new THREE.Color("#7d9a4a");
  const seabed = new THREE.Color("#2f6f7a");
  for (let v = 0; v < positions.length / 3; v++) {
    const x = positions[v * 3];
    const z = positions[v * 3 + 2];
    const d = z - shoreZ(x);
    const n = cn(x * 3, z * 3) * 0.5 + 0.5;
    c.copy(drySand).multiplyScalar(0.92 + n * 0.12);
    c.lerp(wetSand, 1 - smoothstep(0.0, 0.45, d));
    c.lerp(grassy, smoothstep(2.4, 3.4, d) * 0.7);
    c.lerp(seabed, 1 - smoothstep(-0.25, 0.0, d));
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

  /* -------------------------------------------------------------------- sea */
  const seaGeo = new THREE.CircleGeometry(R, high ? 140 : 80, 0, Math.PI * 2);
  seaGeo.rotateX(-Math.PI / 2);
  // Densify with a grid-like circle: rebuild as a polar grid so waves can move vertices.
  const seaRings = high ? 60 : 36;
  const seaSegs = high ? 140 : 80;
  const seaPos: number[] = [0, 0, 0];
  for (let i = 1; i <= seaRings; i++) {
    const r = (i / seaRings) * R;
    for (let s = 0; s < seaSegs; s++) {
      const a = (s / seaSegs) * Math.PI * 2;
      seaPos.push(Math.cos(a) * r, 0, Math.sin(a) * r);
    }
  }
  const seaIdx: number[] = [];
  for (let s = 0; s < seaSegs; s++) seaIdx.push(0, 1 + ((s + 1) % seaSegs), 1 + s);
  for (let i = 1; i < seaRings; i++) {
    const a0 = 1 + (i - 1) * seaSegs;
    const b0 = 1 + i * seaSegs;
    for (let s = 0; s < seaSegs; s++) {
      const s1 = (s + 1) % seaSegs;
      seaIdx.push(a0 + s, a0 + s1, b0 + s, a0 + s1, b0 + s1, b0 + s);
    }
  }
  seaGeo.dispose();
  const waves = new THREE.BufferGeometry();
  waves.setAttribute("position", new THREE.Float32BufferAttribute(seaPos, 3));
  waves.setIndex(seaIdx);
  const seaColours = new Float32Array((seaPos.length / 3) * 4);
  const deep = new THREE.Color("#0b5a96");
  const shallow = new THREE.Color("#26b5c6");
  for (let v = 0; v < seaPos.length / 3; v++) {
    const x = seaPos[v * 3];
    const z = seaPos[v * 3 + 2];
    const d = shoreZ(x) - z; // >0 out at sea
    c.copy(shallow).lerp(deep, smoothstep(0.0, 2.2, d));
    seaColours[v * 4] = c.r;
    seaColours[v * 4 + 1] = c.g;
    seaColours[v * 4 + 2] = c.b;
    seaColours[v * 4 + 3] = (1 - smoothstep(0.82, 0.98, Math.hypot(x, z) / R)) * 0.97;
  }
  waves.setAttribute("color", new THREE.BufferAttribute(seaColours, 4));
  const seaMat = new THREE.MeshPhysicalMaterial({ vertexColors: true, transparent: true, roughness: 0.12, metalness: 0, clearcoat: 1, clearcoatRoughness: 0.08, envMapIntensity: 1.1 });
  const sea = new THREE.Mesh(waves, seaMat);
  sea.position.y = 0.0;
  sea.receiveShadow = true;
  world.add(sea);
  const seaBase = Float32Array.from(seaPos);

  /* -------------------------------------------------------- surf on the beach */
  const { material: surfMat, uniforms: surfUniforms } = flowingWaterMaterial({ speed: 2.5, density: 30, tint: [0.85, 0.94, 0.98], alpha: 0.75 });
  const surfPath: THREE.Vector3[] = [];
  for (let x = -R * 0.72; x <= R * 0.72; x += 0.05) surfPath.push(new THREE.Vector3(x, 0.03, shoreZ(x) + 0.05));
  const surfGeo = ribbonAlongPath(surfPath, (t) => 0.12 * Math.min(1, Math.sin(t * Math.PI) * 3));
  const surf = new THREE.Mesh(surfGeo, surfMat);
  surf.renderOrder = 3;
  world.add(surf);

  /* --------------------------------------------------------------- glints */
  const dot = dotTexture();
  const glintCount = high ? 90 : 45;
  const glintPos = new Float32Array(glintCount * 3);
  let seed = 9001;
  const rand = () => ((seed = (seed * 16807) % 2147483647) - 1) / 2147483646;
  for (let i = 0; i < glintCount; i++) {
    const x = (rand() - 0.5) * R * 1.4;
    const z = shoreZ(x) - 0.4 - rand() * 2.6;
    glintPos.set([x, 0.03, z], i * 3);
  }
  const glintGeo = new THREE.BufferGeometry();
  glintGeo.setAttribute("position", new THREE.BufferAttribute(glintPos, 3));
  const glintMat = new THREE.PointsMaterial({ map: dot, size: 0.08, color: 0xfff6d8, transparent: true, depthWrite: false, blending: THREE.AdditiveBlending });
  world.add(new THREE.Points(glintGeo, glintMat));

  /* ------------------------------------------------------ boats (kattumaram) */
  const boatMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.85, metalness: 0, side: THREE.DoubleSide });
  const sailBoatGeo = kattumaramGeometry(true);
  const beachBoatGeo = kattumaramGeometry(false);
  const sailBoat = new THREE.Mesh(sailBoatGeo, boatMat);
  sailBoat.scale.setScalar(1.6);
  sailBoat.castShadow = true;
  world.add(sailBoat);
  const beachBoats = [
    [-1.4, 0.55, 0.6],
    [-0.65, 0.75, 0.2],
  ].map(([x, dz, rot]) => {
    const m = new THREE.Mesh(beachBoatGeo, boatMat);
    const z = shoreZ(x) + dz;
    m.position.set(x, heightAt(x, z), z);
    m.rotation.y = rot;
    m.scale.setScalar(1.6);
    m.castShadow = true;
    world.add(m);
    return m;
  });

  /* --------------------------------------------------------- palms and huts */
  const treeMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.85, metalness: 0 });
  addWind(treeMat, windTime, 0.04);
  const palmGeo = palmGeometry();
  const palmSpots: [number, number][] = [
    [-3.0, 2.3],
    [-3.4, 1.4],
    [-2.2, 3.0],
    [3.2, 1.3],
    [3.4, 2.2],
    [1.6, 3.2],
  ];
  const palms = new THREE.InstancedMesh(palmGeo, treeMat, palmSpots.length);
  const m4 = new THREE.Matrix4();
  const q = new THREE.Quaternion();
  const sVec = new THREE.Vector3();
  const pVec = new THREE.Vector3();
  let pc = 0;
  for (const [x, z] of palmSpots) {
    if (Math.hypot(x, z) > R * 0.85) continue;
    pVec.set(x, heightAt(x, z) - 0.02, z);
    q.setFromEuler(new THREE.Euler((rand() - 0.5) * 0.25, rand() * Math.PI * 2, (rand() - 0.5) * 0.2));
    sVec.setScalar(1.0 + rand() * 0.4);
    palms.setMatrixAt(pc++, m4.compose(pVec, q, sVec));
  }
  palms.count = pc;
  palms.castShadow = true;
  world.add(palms);
  const hutGeo = hutGeometry();
  const huts = [
    [-2.5, 1.9, 0.4],
    [-1.8, 2.6, -0.2],
  ].map(([x, z, rot]) => {
    const h = new THREE.Mesh(hutGeo, treeMat);
    h.position.set(x, heightAt(x, z), z);
    h.rotation.y = rot;
    h.castShadow = true;
    world.add(h);
    return h;
  });

  /* ---------------------------------------------------------- net on poles */
  const netTex = netTexture();
  const netMat = new THREE.MeshStandardMaterial({ map: netTex, transparent: true, alphaTest: 0.2, side: THREE.DoubleSide, roughness: 1, color: 0x9aa4ae });
  const netGeo = new THREE.PlaneGeometry(0.9, 0.36, 12, 4);
  const netBase = Float32Array.from(netGeo.getAttribute("position").array as Float32Array);
  const net = new THREE.Mesh(netGeo, netMat);
  const netX = 0.9;
  const netZ = 2.0;
  net.position.set(netX, heightAt(netX, netZ) + 0.24, netZ);
  net.rotation.y = -0.3;
  world.add(net);
  const poleGeo = new THREE.CylinderGeometry(0.012, 0.014, 0.5, 6).translate(0, 0.25, 0);
  const poleMat = new THREE.MeshStandardMaterial({ color: 0x6a4a2a, roughness: 0.9 });
  for (const s of [-1, 1]) {
    const p = new THREE.Mesh(poleGeo, poleMat);
    const px = netX + Math.cos(-0.3) * 0.45 * s;
    const pz = netZ - Math.sin(-0.3) * 0.45 * s;
    p.position.set(px, heightAt(px, pz), pz);
    world.add(p);
  }

  /* -------------------------------------------------------------- salt pans */
  const saltParts: THREE.BufferGeometry[] = [];
  for (let i = 0; i < 3; i++) {
    for (let j = 0; j < 2; j++) {
      const x = -3.1 + i * 0.42;
      const z = 1.0 + j * 0.42;
      const y = heightAt(x, z) + 0.008;
      saltParts.push(colourise(new THREE.BoxGeometry(0.36, 0.01, 0.36).translate(x, y, z), j === 0 && i === 1 ? "#cfe6ee" : "#f2f0ea"));
    }
  }
  [
    [-2.4, 1.15, 0.13],
    [-2.25, 1.42, 0.1],
  ].forEach(([x, z, r]) => saltParts.push(colourise(new THREE.ConeGeometry(r, r * 1.3, 10).translate(x, heightAt(x, z) + r * 0.65, z), "#fbfaf6")));
  const saltGeo = mergeGeometries(saltParts);
  const saltMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.6, metalness: 0 });
  const salt = new THREE.Mesh(saltGeo, saltMat);
  salt.receiveShadow = salt.castShadow = true;
  world.add(salt);

  /* -------------------------------------------- lagoon with neithal flowers */
  const lagoonGeo = new THREE.CircleGeometry(0.55, 40).rotateX(-Math.PI / 2).scale(1, 1, 0.78);
  const lagoonMat = new THREE.MeshPhysicalMaterial({ color: 0x2f7f86, roughness: 0.05, clearcoat: 1, transparent: true, opacity: 0.9, envMapIntensity: 1.2 });
  const lagoon = new THREE.Mesh(lagoonGeo, lagoonMat);
  lagoon.position.set(LAGOON.x, heightAt(LAGOON.x, LAGOON.y) + 0.17, LAGOON.y);
  lagoon.renderOrder = 2;
  world.add(lagoon);
  const padParts: THREE.BufferGeometry[] = [];
  const flowerPos: number[] = [];
  for (let i = 0; i < 9; i++) {
    const a = rand() * Math.PI * 2;
    const r = rand() * 0.4;
    const x = LAGOON.x + Math.cos(a) * r;
    const z = LAGOON.y + Math.sin(a) * r * 0.75;
    padParts.push(colourise(new THREE.CircleGeometry(0.06, 12, 0.3, Math.PI * 2 - 0.6).rotateX(-Math.PI / 2).translate(x, lagoon.position.y + 0.006, z), "#3f8a3a"));
    if (i % 2 === 0) flowerPos.push(x, lagoon.position.y + 0.04, z);
  }
  const padGeo = mergeGeometries(padParts);
  const pads = new THREE.Mesh(padGeo, saltMat);
  pads.renderOrder = 3;
  world.add(pads);
  const flowerGeo = new THREE.BufferGeometry();
  flowerGeo.setAttribute("position", new THREE.Float32BufferAttribute(flowerPos, 3));
  const flowerMat = new THREE.PointsMaterial({ map: dot, size: 0.13, color: 0x8a7cf0, transparent: true, depthWrite: false });
  world.add(new THREE.Points(flowerGeo, flowerMat));

  /* ------------------------------------------------------------- fisherfolk */
  const personMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.7, metalness: 0 });
  const fisherA = personGeometry("man", { lower: "#2f5fa8", upper: "#e8e2d4", head: "#c23c3c" });
  const fisherB = personGeometry("man", { lower: "#3a7a6a", upper: "#d8cfb8", head: "#f1ece0" });
  const fisherWoman = personGeometry("woman", { lower: "#2a8a8a", upper: "#1f6e70" });
  type Person = { root: THREE.Group; upper: THREE.Mesh; role: "haul" | "mend" | "walk"; phase: number; base: THREE.Vector3 };
  const people: Person[] = [];
  const addPerson = (g: { lower: THREE.BufferGeometry; upper: THREE.BufferGeometry }, x: number, z: number, role: Person["role"], phase: number, facing: number, upperY = 0.2) => {
    const root = new THREE.Group();
    const lower = new THREE.Mesh(g.lower, personMat);
    const upper = new THREE.Mesh(g.upper, personMat);
    upper.position.y = upperY;
    lower.castShadow = upper.castShadow = true;
    root.add(lower, upper);
    root.position.set(x, heightAt(x, z), z);
    root.rotation.y = facing;
    root.scale.setScalar(2.0);
    world.add(root);
    people.push({ root, upper, role, phase, base: root.position.clone() });
    return root;
  };
  // Two fishermen hauling a net in from the sea (lean back, pull, step).
  const hx = 0.1;
  addPerson(fisherA, hx - 0.18, shoreZ(hx - 0.18) + 0.42, "haul", 0, Math.PI);
  addPerson(fisherB, hx + 0.18, shoreZ(hx + 0.18) + 0.5, "haul", 0.6, Math.PI);
  // Haul rope running out into the sea.
  const ropeGeo = new THREE.BufferGeometry().setFromPoints([
    new THREE.Vector3(hx, heightAt(hx, shoreZ(hx) + 0.4) + 0.3, shoreZ(hx) + 0.4),
    new THREE.Vector3(hx + 0.05, 0.02, shoreZ(hx) - 1.3),
  ]);
  const ropeMat = new THREE.LineBasicMaterial({ color: 0x7a6a4a });
  world.add(new THREE.Line(ropeGeo, ropeMat));
  // Floats where the net is out at sea.
  const floatGeo = new THREE.SphereGeometry(0.03, 8, 6);
  const floatMat = new THREE.MeshStandardMaterial({ color: 0xf2a33a, roughness: 0.5 });
  const floats = Array.from({ length: 7 }, (_, i) => {
    const f = new THREE.Mesh(floatGeo, floatMat);
    const a = (i / 6) * Math.PI;
    f.position.set(hx + Math.cos(a) * 0.5, 0.02, shoreZ(hx) - 1.3 - Math.sin(a) * 0.25);
    world.add(f);
    return f;
  });
  // A fisherman mending the drying net.
  addPerson(fisherB, netX - 0.25, netZ + 0.3, "mend", 1.2, -2.6);
  // A woman carrying a basket of fish on her head along the beach.
  const walker = addPerson(fisherWoman, -0.4, 2.6, "walk", 0, Math.PI / 2, 0.22);
  const basket = new THREE.Mesh(new THREE.CylinderGeometry(0.06, 0.045, 0.05, 10), new THREE.MeshStandardMaterial({ color: 0xa8824a, roughness: 0.9 }));
  basket.position.set(0, 0.5, 0);
  walker.add(basket);

  /* ---------------------------------------------------------------- gulls */
  const gulls = createBirds(world, high ? 7 : 4, (i, t) => {
    const a = t * 0.25 + i * 0.9;
    const x = Math.sin(a) * 2.8;
    const z = shoreZ(0) - 0.6 + Math.cos(a * 0.7) * 1.3;
    return { x, y: 1.3 + (i % 3) * 0.22 + Math.sin(t * 1.1 + i) * 0.1, z, heading: Math.atan2(Math.cos(a) * 2.8, -Math.sin(a * 0.7) * 0.91) - Math.PI / 2 };
  }, 0xf3f4f6);

  /* ------------------------------------------------------------------ frame */
  let time = 0;
  const seaAttr = waves.getAttribute("position");
  const draw = () => {
    windTime.value = time;
    surfUniforms.uTime.value = time;
    world.rotation.y = Math.sin(time * 0.1) * 0.28;

    // Rolling swell heading toward the shore.
    for (let i = 0; i < seaAttr.count; i++) {
      const x = seaBase[i * 3];
      const z = seaBase[i * 3 + 2];
      const swell = Math.sin(z * 3.2 + time * 1.6 + Math.sin(x * 0.8) * 0.6) * 0.022 + Math.sin(x * 2.1 - time * 0.9) * 0.01;
      seaAttr.setY(i, swell);
    }
    seaAttr.needsUpdate = true;
    waves.computeVertexNormals();

    // Surf washes up and back.
    surf.position.z = Math.sin(time * 0.9) * 0.09;

    // Glints twinkle.
    glintMat.opacity = 0.55 + Math.sin(time * 3.1) * 0.25;

    // Boat at sea bobs and drifts.
    const bx = -0.6 + Math.sin(time * 0.08) * 0.9;
    const bz = shoreZ(bx) - 1.9;
    sailBoat.position.set(bx, 0.02 + Math.sin(time * 1.6) * 0.018, bz);
    sailBoat.rotation.set(Math.sin(time * 1.3) * 0.06, 1.2, Math.sin(time * 1.6) * 0.05);
    beachBoats.forEach((b, i) => (b.rotation.z = Math.sin(time * 0.5 + i) * 0.004));

    floats.forEach((f, i) => (f.position.y = 0.02 + Math.sin(time * 1.6 + i) * 0.012));

    // Net sways in the breeze.
    const netPos = netGeo.getAttribute("position");
    for (let i = 0; i < netPos.count; i++) {
      const x = netBase[i * 3];
      const y = netBase[i * 3 + 1];
      netPos.setZ(i, Math.sin(x * 6 + time * 2) * 0.02 * (0.5 - y));
    }
    netPos.needsUpdate = true;

    for (const p of people) {
      const t = time + p.phase;
      if (p.role === "haul") {
        p.upper.rotation.x = -0.25 - Math.max(0, Math.sin(t * 1.6)) * 0.3;
        p.root.position.z = p.base.z + Math.max(0, Math.sin(t * 1.6)) * 0.03;
      } else if (p.role === "mend") {
        p.upper.rotation.x = 0.35 + Math.sin(t * 2.2) * 0.08;
      } else {
        const s = Math.sin(time * 0.22);
        p.root.position.x = p.base.x + s * 1.3;
        p.root.position.y = heightAt(p.root.position.x, p.base.z) + Math.abs(Math.sin(time * 5)) * 0.008;
        p.root.rotation.y = Math.cos(time * 0.22) > 0 ? Math.PI / 2 : -Math.PI / 2;
      }
    }
    gulls.update(time);
    renderer.render(scene, camera);
  };

  return {
    resize(width, height) {
      if (width < 2 || height < 2) return;
      renderer.setSize(width, height, false);
      const dist = fitCameraToDisc(camera, width / height, R, 32);
      haze.near = dist + 1;
      haze.far = dist + 24;
      draw();
    },
    frame(dt) {
      time += Math.min(dt, 0.1);
      draw();
    },
    dispose() {
      [terrainGeo, waves, surfGeo, glintGeo, sailBoatGeo, beachBoatGeo, palmGeo, hutGeo, netGeo, poleGeo, saltGeo, lagoonGeo, padGeo, flowerGeo, ropeGeo, floatGeo, basket.geometry, fisherA.lower, fisherA.upper, fisherB.lower, fisherB.upper, fisherWoman.lower, fisherWoman.upper].forEach((g) => g.dispose());
      [terrainMat, seaMat, surfMat, glintMat, boatMat, treeMat, netMat, poleMat, saltMat, lagoonMat, flowerMat, personMat, ropeMat, floatMat, basket.material as THREE.Material].forEach((m) => m.dispose());
      [dot, netTex, envTexture].forEach((t) => t.dispose());
      void huts;
      gulls.dispose();
      pmrem.dispose();
      renderer.dispose();
    },
  };
}

export const createScene = createNeithalScene;
