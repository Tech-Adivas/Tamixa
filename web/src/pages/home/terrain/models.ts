/** Reusable low-poly models (people, palms, huts) shared by the landscape scenes. */
import * as THREE from "three";
import { createNoise2D } from "./noise";
import { colourise, mergeGeometries, smoothstep } from "./sceneKit";


export type PersonStyle = { lower?: string; upper?: string; head?: string; skin?: string };

/**
 * Simple standing person in traditional Tamil clothing (veshti/lungi + head cloth, or saree).
 * Returns separate lower and upper parts so the upper body can bend at the hips.
 */
export function personGeometry(kind: "man" | "woman", style: PersonStyle = {}) {
  const skin = style.skin ?? "#7a4a2c";
  const parts: THREE.BufferGeometry[] = [];
  // Lower body pivot is at y = 0 (feet). Bending is applied to the upper body mesh separately.
  if (kind === "man") {
    parts.push(colourise(new THREE.CylinderGeometry(0.055, 0.075, 0.2, 10).translate(0, 0.1, 0), style.lower ?? "#f2efe6")); // veshti / lungi
  } else {
    parts.push(colourise(new THREE.CylinderGeometry(0.06, 0.085, 0.22, 10).translate(0, 0.11, 0), style.lower ?? "#b8326a")); // saree
  }
  const lower = mergeGeometries(parts);

  const up: THREE.BufferGeometry[] = [];
  const torsoColour = style.upper ?? (kind === "man" ? "#e8e2d4" : "#c23c78");
  up.push(colourise(new THREE.CylinderGeometry(0.05, 0.055, 0.15, 10).translate(0, 0.075, 0), torsoColour));
  up.push(colourise(new THREE.SphereGeometry(0.042, 12, 10).translate(0, 0.2, 0), skin));
  if (kind === "man") {
    up.push(colourise(new THREE.TorusGeometry(0.036, 0.014, 6, 14).rotateX(Math.PI / 2).translate(0, 0.225, 0), style.head ?? "#f4f1e8")); // head cloth
  } else {
    up.push(colourise(new THREE.SphereGeometry(0.03, 10, 8).translate(0, 0.2, -0.04), "#1d1410")); // hair bun
    up.push(colourise(new THREE.BoxGeometry(0.02, 0.15, 0.1).rotateZ(0.5).translate(-0.03, 0.08, 0.0), "#d4a440")); // pallu
  }
  up.push(colourise(new THREE.CylinderGeometry(0.014, 0.012, 0.13, 6).rotateX(0.5).translate(0.06, 0.06, 0.03), skin)); // arms
  up.push(colourise(new THREE.CylinderGeometry(0.014, 0.012, 0.13, 6).rotateX(0.5).translate(-0.06, 0.06, 0.03), skin));
  const upper = mergeGeometries(up);
  return { lower, upper };
}

export function palmGeometry() {
  const parts: THREE.BufferGeometry[] = [];
  for (let i = 0; i < 6; i++) {
    const y = i * 0.17;
    parts.push(colourise(new THREE.CylinderGeometry(0.03, 0.036, 0.18, 7).translate(i * i * 0.004, y + 0.09, 0), i % 2 ? "#7a5a3a" : "#6a4c30"));
  }
  const top = new THREE.Vector3(0.1, 1.05, 0);
  for (let k = 0; k < 8; k++) {
    const frond = new THREE.ConeGeometry(0.06, 0.62, 4).scale(1, 1, 0.18).rotateZ(-Math.PI / 2 + 0.55).translate(0.28, -0.08, 0).rotateY((k / 8) * Math.PI * 2);
    parts.push(colourise(frond.translate(top.x, top.y, top.z), k % 2 ? "#2f6e2a" : "#3b7f30"));
  }
  parts.push(colourise(new THREE.SphereGeometry(0.05, 8, 6).translate(top.x, top.y - 0.04, top.z), "#5a4a1e")); // coconuts
  return mergeGeometries(parts);
}

export function hutGeometry() {
  return mergeGeometries([
    colourise(new THREE.BoxGeometry(0.62, 0.32, 0.44).translate(0, 0.16, 0), "#cfa86a"),
    colourise(new THREE.BoxGeometry(0.12, 0.2, 0.01).translate(0, 0.1, 0.225), "#5a3a20"),
    colourise(new THREE.ConeGeometry(0.52, 0.36, 4).rotateY(Math.PI / 4).scale(1.05, 1, 0.85).translate(0, 0.5, 0), "#8a6a3a"),
  ]);
}


/** A lumpy boulder, flattened, coloured from `base` (sides) to `top`. Unit size: scale per instance. */
export function rockGeometry(base: string, top: string, seed = 9) {
  const geo = new THREE.IcosahedronGeometry(1, 2);
  const noise = createNoise2D(seed);
  const pos = geo.getAttribute("position");
  const colours = new Float32Array(pos.count * 3);
  const baseColour = new THREE.Color(base);
  const topColour = new THREE.Color(top);
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i);
    const y = pos.getY(i);
    const z = pos.getZ(i);
    const k = 1 + noise(x * 1.8 + z, y * 1.8) * 0.22;
    pos.setXYZ(i, x * k, y * k * 0.62, z * k);
    const col = baseColour.clone().lerp(topColour, smoothstep(0.1, 0.7, y) * 0.85);
    colours.set([col.r, col.g, col.b], i * 3);
  }
  geo.setAttribute("color", new THREE.BufferAttribute(colours, 3));
  geo.computeVertexNormals();
  return geo;
}
