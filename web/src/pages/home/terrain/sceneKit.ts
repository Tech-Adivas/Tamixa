/** Shared building blocks for the 3D landscape scenes (Kurinji, Mullai, …). */
import * as THREE from "three";

export type TerrainHandle = {
  resize: (width: number, height: number) => void;
  /** Advance the animation by dt seconds and draw a frame. */
  frame: (dt: number) => void;
  dispose: () => void;
};

export type SceneFactory = (canvas: HTMLCanvasElement, quality: "high" | "low") => TerrainHandle;

export const smoothstep = (e0: number, e1: number, x: number) => {
  const t = Math.min(1, Math.max(0, (x - e0) / (e1 - e0)));
  return t * t * (3 - 2 * t);
};

/** Soft round dot (spray, pollen, flowers). */
export function dotTexture() {
  const c = document.createElement("canvas");
  c.width = c.height = 64;
  const g = c.getContext("2d");
  if (g) {
    const grad = g.createRadialGradient(32, 32, 0, 32, 32, 32);
    grad.addColorStop(0, "rgba(255,255,255,1)");
    grad.addColorStop(1, "rgba(255,255,255,0)");
    g.fillStyle = grad;
    g.fillRect(0, 0, 64, 64);
  }
  return new THREE.CanvasTexture(c);
}

/** Wispy horizontal mist band made of many soft puffs. */
export function mistTexture(strength = 0.75) {
  const c = document.createElement("canvas");
  c.width = 512;
  c.height = 160;
  const g = c.getContext("2d");
  if (g) {
    for (let i = 0; i < 26; i++) {
      const x = 40 + Math.random() * 432;
      const y = 70 + (Math.random() - 0.5) * 40;
      const rad = 26 + Math.random() * 46;
      const grad = g.createRadialGradient(x, y, 0, x, y, rad);
      grad.addColorStop(0, `rgba(255,255,255,${strength})`);
      grad.addColorStop(1, "rgba(255,255,255,0)");
      g.fillStyle = grad;
      g.fillRect(0, 0, 512, 160);
    }
  }
  const t = new THREE.CanvasTexture(c);
  t.colorSpace = THREE.SRGBColorSpace;
  return t;
}

/** Shader for flowing white water (waterfalls, cascades, stream foam). */
export function flowingWaterMaterial(opts: { speed?: number; density?: number; tint?: [number, number, number]; alpha?: number } = {}) {
  const { speed = 9, density = 46, tint = [0.7, 0.86, 0.97], alpha = 0.85 } = opts;
  const uniforms = { uTime: { value: 0 } };
  const material = new THREE.ShaderMaterial({
    uniforms,
    transparent: true,
    depthWrite: false,
    side: THREE.DoubleSide,
    vertexShader: `
      varying vec2 vUv;
      void main() { vUv = uv; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0); }
    `,
    fragmentShader: `
      uniform float uTime;
      varying vec2 vUv;
      void main() {
        float flow = sin(vUv.y * ${density.toFixed(1)} - uTime * ${speed.toFixed(1)} + sin(vUv.x * 18.0) * 1.6) * 0.5 + 0.5;
        float streak = sin(vUv.y * 13.0 - uTime * ${(speed * 0.55).toFixed(2)} + vUv.x * 7.0) * 0.5 + 0.5;
        float edge = smoothstep(0.0, 0.3, vUv.x) * smoothstep(1.0, 0.7, vUv.x);
        float ends = smoothstep(0.0, 0.06, vUv.y) * (0.75 + 0.25 * smoothstep(1.0, 0.85, vUv.y));
        vec3 colour = mix(vec3(${tint.map((v) => v.toFixed(2)).join(", ")}), vec3(1.0), flow * 0.7 + streak * 0.3);
        gl_FragColor = vec4(colour, edge * ends * ${alpha.toFixed(2)} * (0.85 + 0.15 * flow));
      }
    `,
  });
  return { material, uniforms };
}

/** Builds a ribbon mesh that follows a path (for water running over terrain). */
export function ribbonAlongPath(path: THREE.Vector3[], width: (t: number) => number) {
  const verts: number[] = [];
  const uvs: number[] = [];
  const idx: number[] = [];
  for (let i = 0; i < path.length; i++) {
    const p = path[i];
    const q = path[Math.min(path.length - 1, i + 1)];
    const r = path[Math.max(0, i - 1)];
    const dirX = q.x - r.x;
    const dirZ = q.z - r.z;
    const l = Math.hypot(dirX, dirZ) || 1;
    const w = width(i / Math.max(1, path.length - 1));
    const px = (-dirZ / l) * w;
    const pz = (dirX / l) * w;
    verts.push(p.x + px, p.y, p.z + pz, p.x - px, p.y, p.z - pz);
    uvs.push(0, i / (path.length - 1), 1, i / (path.length - 1));
    if (i < path.length - 1) {
      const a = i * 2;
      idx.push(a, a + 1, a + 2, a + 1, a + 3, a + 2);
    }
  }
  const g = new THREE.BufferGeometry();
  g.setAttribute("position", new THREE.Float32BufferAttribute(verts, 3));
  g.setAttribute("uv", new THREE.Float32BufferAttribute(uvs, 2));
  g.setIndex(idx);
  g.computeVertexNormals();
  // Make flat-ish ribbons (streams) face upward so they are lit from above.
  const normals = g.getAttribute("normal");
  let upward = 0;
  for (let i = 0; i < normals.count; i++) upward += normals.getY(i);
  if (upward < 0) {
    for (let i = 0; i < idx.length; i += 3) [idx[i + 1], idx[i + 2]] = [idx[i + 2], idx[i + 1]];
    g.setIndex(idx);
    g.computeVertexNormals();
  }
  return g;
}

/** Follows the steepest descent of a height field from a start point down to `stopHeight`. */
export function downhillPath(heightAt: (x: number, z: number) => number, sx: number, sz: number, stopHeight: number, lift = 0.04, step = 0.04) {
  let x = sx;
  let z = sz;
  const path: THREE.Vector3[] = [];
  for (let i = 0; i < 260; i++) {
    const h = heightAt(x, z);
    path.push(new THREE.Vector3(x, h + lift, z));
    if (h < stopHeight) break;
    const e = 0.02;
    const gx = heightAt(x + e, z) - heightAt(x - e, z);
    const gz = heightAt(x, z + e) - heightAt(x, z - e);
    const len = Math.hypot(gx, gz) || 1;
    x -= (gx / len) * step;
    z -= (gz / len) * step;
  }
  return path;
}

/**
 * A flock of simple gliding birds (two-segment wings that flap). Each bird follows its own
 * path function; call `update(time)` every frame.
 */
export function createBirds(
  parent: THREE.Object3D,
  count: number,
  path: (i: number, time: number) => { x: number; y: number; z: number; heading: number },
  colour = 0x1d2433,
) {
  const geometry = new THREE.BufferGeometry();
  geometry.setAttribute("position", new THREE.Float32BufferAttribute([-0.11, 0.025, 0, 0, 0, 0, 0, 0, 0, 0.11, 0.025, 0], 3));
  const material = new THREE.LineBasicMaterial({ color: colour });
  const birds = Array.from({ length: count }, () => {
    // Each bird gets its own geometry copy so wings can flap out of sync.
    const g = geometry.clone();
    const line = new THREE.LineSegments(g, material);
    parent.add(line);
    return { line, g, phase: Math.random() * Math.PI * 2 };
  });
  return {
    update(time: number) {
      birds.forEach((b, i) => {
        const flap = Math.sin(time * 8 + b.phase) * 0.045;
        const pos = b.g.getAttribute("position");
        pos.setY(0, 0.025 + flap);
        pos.setY(3, 0.025 + flap);
        pos.needsUpdate = true;
        const p = path(i, time);
        b.line.position.set(p.x, p.y, p.z);
        b.line.rotation.y = p.heading;
      });
    },
    dispose() {
      birds.forEach((b) => b.g.dispose());
      geometry.dispose();
      material.dispose();
    },
  };
}

/** Standard renderer setup shared by the landscapes (transparent canvas over the hero). */
export function createRenderer(canvas: HTMLCanvasElement, quality: "high" | "low") {
  const renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: quality === "high", powerPreference: "high-performance" });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, quality === "high" ? 2 : 1.5));
  renderer.setClearColor(0x000000, 0);
  renderer.toneMapping = THREE.NeutralToneMapping;
  renderer.toneMappingExposure = 1.0;
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFSoftShadowMap;
  return renderer;
}

/**
 * Places the camera so a disc of radius `radius` fills the frame width and its near edge sits
 * just inside the bottom of the frame. Returns the camera distance (for fog tuning).
 */
export function fitCameraToDisc(camera: THREE.PerspectiveCamera, aspect: number, radius: number, elevationDeg: number) {
  camera.aspect = aspect;
  const vHalf = THREE.MathUtils.degToRad(camera.fov / 2);
  const hHalf = Math.atan(Math.tan(vHalf) * aspect);
  const dist = (radius + 0.35) / Math.tan(hHalf);
  const elev = THREE.MathUtils.degToRad(elevationDeg);
  camera.position.set(0, dist * Math.sin(elev), dist * Math.cos(elev));
  const horiz = dist * Math.cos(elev);
  const toBottom = Math.atan2(camera.position.y, horiz - radius);
  const pitch = toBottom - vHalf * 0.9;
  camera.lookAt(0, camera.position.y - Math.tan(pitch) * horiz, 0);
  camera.updateProjectionMatrix();
  return dist;
}

/** Adds a gentle wind sway to an instanced material (tops move, roots stay put). */
export function addWind(material: THREE.MeshStandardMaterial, time: { value: number }, amount: number) {
  material.onBeforeCompile = (shader) => {
    shader.uniforms.uTime = time;
    shader.vertexShader = shader.vertexShader
      .replace("#include <common>", "#include <common>\nuniform float uTime;")
      .replace(
        "#include <begin_vertex>",
        `#include <begin_vertex>
        #ifdef USE_INSTANCING
          vec3 basePos = vec3(instanceMatrix[3][0], instanceMatrix[3][1], instanceMatrix[3][2]);
        #else
          vec3 basePos = vec3(0.0);
        #endif
        float sway = sin(uTime * 1.3 + basePos.x * 1.7 + basePos.z * 1.3) * ${amount.toFixed(3)} * max(position.y, 0.0);
        transformed.x += sway;
        transformed.z += sway * 0.4;`,
      );
  };
}

/** Merges geometries that share position/normal/color attributes (indexed or not). */
export function mergeGeometries(parts: THREE.BufferGeometry[]) {
  const nonIndexed = parts.map((g) => (g.index ? g.toNonIndexed() : g));
  let count = 0;
  nonIndexed.forEach((g) => (count += g.getAttribute("position").count));
  const pos = new Float32Array(count * 3);
  const nor = new Float32Array(count * 3);
  const col = new Float32Array(count * 3);
  let offset = 0;
  for (const g of nonIndexed) {
    const n = g.getAttribute("position").count;
    pos.set(g.getAttribute("position").array as Float32Array, offset * 3);
    nor.set(g.getAttribute("normal").array as Float32Array, offset * 3);
    col.set(g.getAttribute("color").array as Float32Array, offset * 3);
    offset += n;
  }
  parts.forEach((g) => g.dispose());
  nonIndexed.forEach((g) => g.dispose());
  const merged = new THREE.BufferGeometry();
  merged.setAttribute("position", new THREE.BufferAttribute(pos, 3));
  merged.setAttribute("normal", new THREE.BufferAttribute(nor, 3));
  merged.setAttribute("color", new THREE.BufferAttribute(col, 3));
  return merged;
}


/** Paints a whole geometry one colour (vertex colours), for merging into multi-colour models. */
export function colourise(g: THREE.BufferGeometry, hex: string) {
  const col = new THREE.Color(hex);
  const arr = new Float32Array(g.getAttribute("position").count * 3);
  for (let i = 0; i < arr.length; i += 3) arr.set([col.r, col.g, col.b], i);
  g.setAttribute("color", new THREE.BufferAttribute(arr, 3));
  return g;
}
