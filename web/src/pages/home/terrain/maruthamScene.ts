/**
 * Marutham (farmland by rivers) landscape in real 3D: paddy fields at different stages divided by
 * earth bunds, a winding river, coconut palms, a thatched farmhouse, the marutham tree in blossom,
 * Tamil farmers at work and egrets flying over the fields. Edges fade into the hero background.
 */
import * as THREE from "three";
import { RoomEnvironment } from "three/examples/jsm/environments/RoomEnvironment.js";
import { createNoise2D, fbm } from "./noise";
import {
  addWind,
  colourise,
  createBirds,
  createRenderer,
  dotTexture,
  fitCameraToDisc,
  flowingWaterMaterial,
  mergeGeometries,
  mistTexture,
  ribbonAlongPath,
  smoothstep,
  type TerrainHandle,
} from "./sceneKit";
import { personGeometry, hutGeometry, palmGeometry } from "./models";

const R = 4.6;
const PLAIN = 0.3;
const CELL = 0.95; // paddy field size

/** River centre line (z as a function of x): crosses the farmland in front of the fields. */
const riverZ = (x: number) => 1.45 + 0.42 * Math.sin(x * 0.75 + 0.4);

/** Field stage by grid cell: 0 flooded (transplanting), 1 green, 2 golden (harvest). */
function stageOf(ix: number, iz: number) {
  const h = Math.abs(Math.sin(ix * 12.9898 + iz * 78.233) * 43758.5453) % 1;
  return h < 0.3 ? 0 : h < 0.7 ? 1 : 2;
}

function makeHeightField() {
  const n1 = createNoise2D(23);
  return (x: number, z: number) => {
    const r = Math.hypot(x, z);
    const edge = smoothstep(R * 0.98, R * 0.8, r);
    const hills = smoothstep(-2.3, -4.0, z) * (1.1 + fbm(n1, x * 0.7, z * 0.7, 3) * 0.8);
    const roll = fbm(n1, x * 0.35 + 9, z * 0.35, 2) * 0.05;
    // Earth bunds along the field grid.
    const gx = Math.abs(((x / CELL) % 1 + 1) % 1 - 0.5);
    const gz = Math.abs(((z / CELL) % 1 + 1) % 1 - 0.5);
    const bund = smoothstep(0.45, 0.5, Math.max(gx, gz)) * 0.05 * (1 - smoothstep(-2.3, -2.8, z));
    const d = Math.abs(z - riverZ(x));
    const channel = (1 - smoothstep(0.0, 0.48, d)) * 0.24;
    return (PLAIN + hills + roll + bund - channel) * edge;
  };
}

function maruthamTreeGeometry() {
  const parts = [colourise(new THREE.CylinderGeometry(0.06, 0.09, 0.7, 8).translate(0, 0.35, 0), "#6a4a30")];
  [
    [0, 0.9, 0, 0.42, "#2f6a2a"],
    [0.26, 0.8, 0.1, 0.3, "#3a7a30"],
    [-0.26, 0.82, -0.08, 0.3, "#2a5e26"],
    [0.05, 1.18, 0.0, 0.28, "#458a36"],
  ].forEach(([x, y, z, r, c]) => parts.push(colourise(new THREE.IcosahedronGeometry(r as number, 1).translate(x as number, y as number, z as number), c as string)));
  return mergeGeometries(parts);
}

/* ------------------------------------------------------------------ scene */

export function createMaruthamScene(canvas: HTMLCanvasElement, quality: "high" | "low"): TerrainHandle {
  const high = quality === "high";
  const renderer = createRenderer(canvas, quality);
  const scene = new THREE.Scene();
  const haze = new THREE.Fog(0xeadfb8, 1, 2);
  scene.fog = haze;
  const pmrem = new THREE.PMREMGenerator(renderer);
  const envTexture = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
  scene.environment = envTexture;
  const camera = new THREE.PerspectiveCamera(24, 0.6, 0.5, 200);
  const world = new THREE.Group();
  scene.add(world);
  const windTime = { value: 0 };

  /* ---------------------------------------------------------------- lights */
  const sun = new THREE.DirectionalLight(0xffe2b0, 3.0);
  sun.position.set(5, 7, 3);
  sun.castShadow = true;
  sun.shadow.mapSize.set(high ? 2048 : 1024, high ? 2048 : 1024);
  Object.assign(sun.shadow.camera, { left: -6, right: 6, top: 6, bottom: -6, near: 1, far: 30 });
  sun.shadow.bias = -0.0008;
  sun.shadow.normalBias = 0.03;
  scene.add(sun);
  scene.add(new THREE.HemisphereLight(0xe6f0ff, 0x3a4a1c, 0.8));

  /* --------------------------------------------------------------- terrain */
  const heightAt = makeHeightField();
  const cn = createNoise2D(61);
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
  const colours = new Float32Array((positions.length / 3) * 4);
  const c = new THREE.Color();
  const mud = new THREE.Color("#5e5a3e");
  const green = new THREE.Color("#4f8a2a");
  const gold = new THREE.Color("#b8962e");
  const bundCol = new THREE.Color("#7a6440");
  const hillCol = new THREE.Color("#3f6e2c");
  const bedCol = new THREE.Color("#3a4a3c");
  for (let v = 0; v < positions.length / 3; v++) {
    const x = positions[v * 3];
    const z = positions[v * 3 + 2];
    const n = cn(x * 3, z * 3) * 0.5 + 0.5;
    const stage = stageOf(Math.floor(x / CELL), Math.floor(z / CELL));
    c.copy(stage === 0 ? mud : stage === 1 ? green : gold).multiplyScalar(0.85 + n * 0.3);
    const gx = Math.abs(((x / CELL) % 1 + 1) % 1 - 0.5);
    const gz = Math.abs(((z / CELL) % 1 + 1) % 1 - 0.5);
    c.lerp(bundCol, smoothstep(0.44, 0.49, Math.max(gx, gz)));
    c.lerp(hillCol, smoothstep(-2.3, -2.9, z));
    c.lerp(bedCol, 1 - smoothstep(0.15, 0.5, Math.abs(z - riverZ(x))));
    c.lerp(new THREE.Color("#6a8f3a"), smoothstep(0.5, 0.75, Math.abs(z - riverZ(x))) * (1 - smoothstep(0.75, 0.95, Math.abs(z - riverZ(x)))) * 0.6); // grassy river bank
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

  const inField = (x: number, z: number) => {
    const gx = Math.abs(((x / CELL) % 1 + 1) % 1 - 0.5);
    const gz = Math.abs(((z / CELL) % 1 + 1) % 1 - 0.5);
    return Math.max(gx, gz) < 0.4 && Math.abs(z - riverZ(x)) > 0.75 && z > -2.3 && Math.hypot(x, z) < R * 0.78;
  };

  /* --------------------------------------------- flooded paddies (water sheen) */
  const floodVerts: number[] = [];
  const floodIdx: number[] = [];
  for (let ix = -5; ix <= 5; ix++) {
    for (let iz = -3; iz <= 5; iz++) {
      if (stageOf(ix, iz) !== 0) continue;
      const cx = (ix + 0.5) * CELL;
      const cz = (iz + 0.5) * CELL;
      if (!inField(cx, cz)) continue;
      const hw = CELL * 0.42;
      const y = PLAIN + 0.012;
      const b = floodVerts.length / 3;
      floodVerts.push(cx - hw, y, cz - hw, cx + hw, y, cz - hw, cx + hw, y, cz + hw, cx - hw, y, cz + hw);
      floodIdx.push(b, b + 2, b + 1, b, b + 3, b + 2);
    }
  }
  const floodGeo = new THREE.BufferGeometry();
  floodGeo.setAttribute("position", new THREE.Float32BufferAttribute(floodVerts, 3));
  floodGeo.setIndex(floodIdx);
  floodGeo.computeVertexNormals();
  const floodMat = new THREE.MeshPhysicalMaterial({ color: 0x8fb4c4, roughness: 0.05, transparent: true, opacity: 0.55, clearcoat: 1, envMapIntensity: 1.3, fog: false });
  const flood = new THREE.Mesh(floodGeo, floodMat);
  flood.renderOrder = 2;
  world.add(flood);

  /* ------------------------------------------------------------ paddy plants */
  const tuftGeo = new THREE.ConeGeometry(0.03, 0.15, 4).translate(0, 0.075, 0);
  const paddyMat = new THREE.MeshStandardMaterial({ roughness: 0.8, metalness: 0 });
  addWind(paddyMat, windTime, 0.22);
  const maxTufts = high ? 2600 : 1200;
  const paddy = new THREE.InstancedMesh(tuftGeo, paddyMat, maxTufts);
  const m4 = new THREE.Matrix4();
  const q = new THREE.Quaternion();
  const sVec = new THREE.Vector3();
  const pVec = new THREE.Vector3();
  const colourVec = new THREE.Color();
  let seed = 4242;
  const rand = () => ((seed = (seed * 16807) % 2147483647) - 1) / 2147483646;
  const step = high ? 0.11 : 0.15;
  let tufts = 0;
  for (let x = -R; x <= R && tufts < maxTufts; x += step) {
    for (let z = -2.3; z <= R && tufts < maxTufts; z += step) {
      if (!inField(x, z)) continue;
      const stage = stageOf(Math.floor(x / CELL), Math.floor(z / CELL));
      const jitter = step * 0.25;
      const px = x + (rand() - 0.5) * jitter;
      const pz = z + (rand() - 0.5) * jitter;
      const size = stage === 0 ? 0.5 + rand() * 0.2 : stage === 1 ? 1.0 + rand() * 0.3 : 1.15 + rand() * 0.25;
      pVec.set(px, heightAt(px, pz) - 0.01, pz);
      q.setFromEuler(new THREE.Euler((rand() - 0.5) * 0.25, rand() * Math.PI, (rand() - 0.5) * 0.25));
      sVec.set(size, size, size);
      paddy.setMatrixAt(tufts, m4.compose(pVec, q, sVec));
      colourVec.set(stage === 0 ? "#7fc04a" : stage === 1 ? "#4f9a2c" : "#d0aa3a").multiplyScalar(0.85 + rand() * 0.3);
      paddy.setColorAt(tufts, colourVec);
      tufts++;
    }
  }
  paddy.count = tufts;
  paddy.castShadow = true;
  world.add(paddy);

  /* ----------------------------------------------------------------- river */
  const riverPath: THREE.Vector3[] = [];
  for (let x = -R * 0.8; x <= R * 0.8; x += 0.05) {
    const z = riverZ(x);
    riverPath.push(new THREE.Vector3(x, PLAIN - 0.1, z));
  }
  const riverGeo = ribbonAlongPath(riverPath, (t) => 0.42 * Math.min(1, Math.sin(t * Math.PI) * 3));
  const riverMat = new THREE.MeshPhysicalMaterial({ color: 0x3a82b8, roughness: 0.05, transparent: true, opacity: 0.92, clearcoat: 1, envMapIntensity: 1.4, fog: false });
  const river = new THREE.Mesh(riverGeo, riverMat);
  river.renderOrder = 2;
  world.add(river);
  const { material: ripMat, uniforms: ripUniforms } = flowingWaterMaterial({ speed: 3, density: 60, tint: [0.6, 0.8, 0.95], alpha: 0.25 });
  const ripGeo = ribbonAlongPath(riverPath.map((p) => p.clone().setY(p.y + 0.008)), (t) => 0.36 * Math.min(1, Math.sin(t * Math.PI) * 3));
  const rip = new THREE.Mesh(ripGeo, ripMat);
  rip.renderOrder = 3;
  world.add(rip);

  /* ------------------------------------------------- palms, hut, marutham tree */
  const treeMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.85, metalness: 0 });
  addWind(treeMat, windTime, 0.03);
  const palmGeo = palmGeometry();
  const palmSpots = [-3.4, -2.6, -1.4, 0.6, 1.9, 3.0, 3.6].map((x, i) => {
    const z = riverZ(x) + (i % 2 ? 0.62 : -0.62);
    return [x, z] as const;
  });
  const palms = new THREE.InstancedMesh(palmGeo, treeMat, palmSpots.length + 4);
  let pc = 0;
  for (const [x, z] of [...palmSpots, [-3.0, -2.0], [-2.4, -2.2], [2.7, -2.0], [3.2, -1.6]] as const) {
    if (Math.hypot(x, z) > R * 0.86) continue;
    pVec.set(x, heightAt(x, z) - 0.02, z);
    q.setFromEuler(new THREE.Euler(0, rand() * Math.PI * 2, 0));
    sVec.setScalar(0.9 + rand() * 0.4);
    palms.setMatrixAt(pc++, m4.compose(pVec, q, sVec));
  }
  palms.count = pc;
  palms.castShadow = true;
  world.add(palms);

  const hutGeo = hutGeometry();
  const hut = new THREE.Mesh(hutGeo, treeMat);
  hut.position.set(-1.9, heightAt(-1.9, -1.6), -1.6);
  hut.rotation.y = 0.5;
  hut.castShadow = true;
  world.add(hut);

  const mTreeGeo = maruthamTreeGeometry();
  const mTree = new THREE.Mesh(mTreeGeo, treeMat);
  mTree.position.set(1.7, heightAt(1.7, -1.9), -1.9);
  mTree.scale.setScalar(1.25);
  mTree.castShadow = true;
  world.add(mTree);
  // Pink marutham blossoms on the crown.
  const dot = dotTexture();
  const bloomPos: number[] = [];
  for (let i = 0; i < 40; i++) {
    const a = rand() * Math.PI * 2;
    const r = 0.25 + rand() * 0.3;
    bloomPos.push(1.7 + Math.cos(a) * r, heightAt(1.7, -1.9) + 1.05 + rand() * 0.5, -1.9 + Math.sin(a) * r * 0.8);
  }
  const bloomGeo = new THREE.BufferGeometry();
  bloomGeo.setAttribute("position", new THREE.Float32BufferAttribute(bloomPos, 3));
  const bloomMat = new THREE.PointsMaterial({ map: dot, size: 0.09, color: 0xf3a6c8, transparent: true, depthWrite: false });
  world.add(new THREE.Points(bloomGeo, bloomMat));

  /* --------------------------------------------------------------- farmers */
  const farmerMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.7, metalness: 0 });
  const man = personGeometry("man");
  const woman = personGeometry("woman");
  // Find a flooded field near the front for the planters.
  let plantField = new THREE.Vector2(-0.5, 0.0);
  outer: for (let iz = 0; iz >= -2; iz--) {
    for (let ix = -1; ix <= 1; ix++) {
      const cx = (ix + 0.5) * CELL;
      const cz = (iz + 0.5) * CELL;
      if (stageOf(ix, iz) === 0 && inField(cx, cz)) {
        plantField = new THREE.Vector2(cx, cz);
        break outer;
      }
    }
  }
  type Farmer = { root: THREE.Group; upper: THREE.Mesh; role: "plant" | "walk" | "stand"; phase: number; base: THREE.Vector3 };
  const farmers: Farmer[] = [];
  const addFarmer = (kind: "man" | "woman", x: number, z: number, role: Farmer["role"], phase: number, facing: number) => {
    const g = kind === "man" ? man : woman;
    const root = new THREE.Group();
    const lower = new THREE.Mesh(g.lower, farmerMat);
    const upper = new THREE.Mesh(g.upper, farmerMat);
    upper.position.y = kind === "man" ? 0.2 : 0.22;
    lower.castShadow = upper.castShadow = true;
    root.add(lower, upper);
    root.position.set(x, heightAt(x, z) - 0.005, z);
    root.rotation.y = facing;
    root.scale.setScalar(2.0);
    world.add(root);
    farmers.push({ root, upper, role, phase, base: root.position.clone() });
    return root;
  };
  addFarmer("woman", plantField.x - 0.22, plantField.y + 0.1, "plant", 0, 0.3);
  addFarmer("woman", plantField.x + 0.05, plantField.y - 0.12, "plant", 1.4, -0.2);
  addFarmer("man", plantField.x + 0.28, plantField.y + 0.14, "plant", 2.6, 0.1);
  // Bundle on the walker's head.
  const walker = addFarmer("man", -1.0, riverZ(-1.0) - 0.7, "walk", 0, Math.PI / 2);
  const bundle = new THREE.Mesh(new THREE.CylinderGeometry(0.05, 0.05, 0.12, 8).rotateZ(Math.PI / 2), new THREE.MeshStandardMaterial({ color: 0xc9a43a, roughness: 0.9 }));
  bundle.position.set(0, 0.47, 0);
  bundle.scale.setScalar(0.9);
  walker.add(bundle);
  const stander = addFarmer("man", 1.1, -0.9, "stand", 0.7, -0.6);
  const hoe = new THREE.Mesh(new THREE.CylinderGeometry(0.007, 0.007, 0.32, 5).rotateZ(0.9), new THREE.MeshStandardMaterial({ color: 0x6a4a2a }));
  hoe.position.set(0.06, 0.4, 0);
  stander.add(hoe);

  /* ----------------------------------------------------------------- egrets */
  const egrets = createBirds(world, high ? 6 : 4, (i, t) => {
    const a = t * 0.22 + i * 0.9;
    const x = Math.sin(a) * 2.6;
    const z = -0.6 + Math.cos(a * 0.8) * 1.4;
    return { x, y: 1.1 + (i % 3) * 0.18 + Math.sin(t + i) * 0.06, z, heading: Math.atan2(Math.cos(a) * 2.6, -Math.sin(a * 0.8) * 1.12) - Math.PI / 2 };
  }, 0xf7f6f0);

  /* ------------------------------------------------------------------- haze */
  const mistTex = mistTexture(0.55);
  const mists = [
    [-1.0, 0.75, -2.6, 3.4, 0.55],
    [1.6, 0.85, -2.8, 3.0, 0.5],
  ].map(([x, y, z, s, o]) => {
    const sp = new THREE.Sprite(new THREE.SpriteMaterial({ map: mistTex, transparent: true, opacity: o, depthWrite: false }));
    sp.position.set(x, y, z);
    sp.scale.set(s, s * 0.3, 1);
    world.add(sp);
    return { sp, x };
  });

  /* ------------------------------------------------------------------ frame */
  let time = 0;
  const draw = () => {
    windTime.value = time;
    ripUniforms.uTime.value = time;
    world.rotation.y = Math.sin(time * 0.1) * 0.3;
    for (const f of farmers) {
      const t = time + f.phase;
      if (f.role === "plant") {
        // Bend down to plant a seedling, rise, step a little.
        const bend = 0.55 + Math.max(0, Math.sin(t * 1.4)) * 0.75;
        f.upper.rotation.x = bend;
        f.root.position.y = f.base.y - Math.max(0, Math.sin(t * 1.4)) * 0.01;
      } else if (f.role === "walk") {
        const s = Math.sin(time * 0.25);
        f.root.position.x = f.base.x + s * 1.1;
        f.root.position.z = riverZ(f.root.position.x) - 0.7;
        f.root.position.y = heightAt(f.root.position.x, f.root.position.z) + Math.abs(Math.sin(time * 5)) * 0.008;
        f.root.rotation.y = Math.cos(time * 0.25) > 0 ? Math.PI / 2 : -Math.PI / 2;
      } else {
        f.upper.rotation.z = Math.sin(t * 0.6) * 0.06;
      }
    }
    egrets.update(time);
    for (const m of mists) m.sp.position.x = m.x + Math.sin(time * 0.12 + m.x) * 0.4;
    renderer.render(scene, camera);
  };

  return {
    resize(width, height) {
      if (width < 2 || height < 2) return;
      renderer.setSize(width, height, false);
      const dist = fitCameraToDisc(camera, width / height, R, 31);
      haze.near = dist + 1;
      haze.far = dist + 24;
      draw();
    },
    frame(dt) {
      time += Math.min(dt, 0.1);
      draw();
    },
    dispose() {
      [terrainGeo, floodGeo, tuftGeo, riverGeo, ripGeo, palmGeo, hutGeo, mTreeGeo, bloomGeo, man.lower, man.upper, woman.lower, woman.upper, bundle.geometry, hoe.geometry].forEach((g) => g.dispose());
      [terrainMat, floodMat, paddyMat, riverMat, ripMat, treeMat, bloomMat, farmerMat, bundle.material as THREE.Material, hoe.material as THREE.Material, ...mists.map((m) => m.sp.material)].forEach((m) => m.dispose());
      [dot, mistTex, envTexture].forEach((t) => t.dispose());
      egrets.dispose();
      pmrem.dispose();
      renderer.dispose();
    },
  };
}

export const createScene = createMaruthamScene;
