import { useEffect, useMemo, useRef } from "react";
import { useFrame } from "@react-three/fiber";
import * as THREE from "three";
import { cubeFaceTexture, glowDotTexture, glowLetterTexture, leafTexture } from "./textures";

type TimeRef = React.MutableRefObject<number>;

function useDisposables<T extends { dispose: () => void }>(items: T[]) {
  useEffect(() => () => items.forEach((i) => i.dispose()), [items]);
}

/* ------------------------------------------------------------ letter cube */

export function LetterCube({
  letters,
  hue,
  size,
  position,
  speed,
  timeRef,
}: {
  letters: string[];
  hue: number;
  size: number;
  position: [number, number, number];
  speed: number;
  timeRef: TimeRef;
}) {
  const ref = useRef<THREE.Mesh>(null);
  const materials = useMemo(
    () => letters.map((l, i) => new THREE.MeshStandardMaterial({ map: cubeFaceTexture(l, hue + i * 4), roughness: 0.35, metalness: 0.05 })),
    [letters, hue],
  );
  useEffect(() => () => materials.forEach((m) => (m.map?.dispose(), m.dispose())), [materials]);

  useFrame(() => {
    const t = timeRef.current;
    const m = ref.current;
    if (!m) return;
    m.rotation.x = -0.35 + Math.sin(t * 0.4 * speed) * 0.25;
    m.rotation.y = t * 0.45 * speed;
    m.position.y = position[1] + Math.sin(t * 0.9 * speed + position[0]) * 0.12;
  });

  return (
    <mesh ref={ref} position={position} material={materials}>
      <boxGeometry args={[size, size, size]} />
    </mesh>
  );
}

/* ------------------------------------------------ glowing letters rising */

const RISING = ["அ", "ஆ", "இ", "ஈ", "உ"];
const RISING_COLORS = ["#FFD447", "#FF69AC", "#6ACDFF", "#62D99B", "#C7A7FF"];
const RISE_PERIOD = 7;

export function RisingLetters({ timeRef, active }: { timeRef: TimeRef; active: () => number }) {
  const sprites = useRef<(THREE.Sprite | null)[]>([]);
  const materials = useMemo(
    () =>
      RISING.map(
        (l, i) =>
          new THREE.SpriteMaterial({
            map: glowLetterTexture(l, RISING_COLORS[i]),
            transparent: true,
            depthWrite: false,
            blending: THREE.AdditiveBlending,
          }),
      ),
    [],
  );
  useEffect(() => () => materials.forEach((m) => (m.map?.dispose(), m.dispose())), [materials]);

  useFrame(() => {
    const t = timeRef.current;
    const strength = active();
    sprites.current.forEach((s, i) => {
      if (!s) return;
      const p = (((t / RISE_PERIOD + i / RISING.length) % 1) + 1) % 1;
      const x = Math.sin(i * 2.1 + p * Math.PI * 2) * 0.6 + (i - 2) * 0.32;
      s.position.set(x, 0.35 + p * 2.1, Math.cos(i * 1.7) * 0.3);
      const envelope = Math.sin(p * Math.PI);
      const scale = 0.42 + envelope * 0.22;
      s.scale.set(scale, scale, 1);
      (s.material as THREE.SpriteMaterial).opacity = envelope * strength;
    });
  });

  return (
    <group>
      {materials.map((m, i) => (
        <sprite key={i} material={m} ref={(el) => (sprites.current[i] = el)} />
      ))}
    </group>
  );
}

/* --------------------------------------------------------- gold particles */

export function GoldParticles({ count, timeRef, active }: { count: number; timeRef: TimeRef; active: () => number }) {
  const points = useRef<THREE.Points>(null);
  const { geometry, material, seeds } = useMemo(() => {
    const geo = new THREE.BufferGeometry();
    const positions = new Float32Array(count * 3);
    const s = new Float32Array(count * 4);
    for (let i = 0; i < count; i++) {
      s[i * 4] = Math.random();
      s[i * 4 + 1] = Math.random() * Math.PI * 2;
      s[i * 4 + 2] = 0.3 + Math.random() * 1.3;
      s[i * 4 + 3] = 0.6 + Math.random() * 0.8;
    }
    geo.setAttribute("position", new THREE.BufferAttribute(positions, 3));
    const mat = new THREE.PointsMaterial({
      size: 0.07,
      map: glowDotTexture(),
      transparent: true,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
      color: "#ffd772",
      sizeAttenuation: true,
    });
    return { geometry: geo, material: mat, seeds: s };
  }, [count]);
  useEffect(() => () => (geometry.dispose(), material.map?.dispose(), material.dispose()), [geometry, material]);

  useFrame(() => {
    const t = timeRef.current;
    const pos = geometry.attributes.position.array as Float32Array;
    for (let i = 0; i < count; i++) {
      const offset = seeds[i * 4];
      const angle = seeds[i * 4 + 1];
      const radius = seeds[i * 4 + 2];
      const speed = seeds[i * 4 + 3];
      const p = (offset + t * 0.09 * speed) % 1;
      const a = angle + p * 2.5;
      pos[i * 3] = Math.cos(a) * radius * (0.4 + p * 0.8);
      pos[i * 3 + 1] = 0.2 + p * 2.6;
      pos[i * 3 + 2] = Math.sin(a) * radius * 0.6 * (0.4 + p * 0.8);
    }
    geometry.attributes.position.needsUpdate = true;
    material.opacity = 0.9 * active();
  });

  return <points ref={points} geometry={geometry} material={material} frustumCulled={false} />;
}

/* --------------------------------------------------- agal vilakku (lamp) */

export function OilLamp({ position, timeRef }: { position: [number, number, number]; timeRef: TimeRef }) {
  const flame = useRef<THREE.Mesh>(null);
  const light = useRef<THREE.PointLight>(null);
  const bowl = useMemo(() => {
    const pts = [
      new THREE.Vector2(0, 0),
      new THREE.Vector2(0.16, 0.01),
      new THREE.Vector2(0.24, 0.07),
      new THREE.Vector2(0.27, 0.13),
      new THREE.Vector2(0.25, 0.135),
      new THREE.Vector2(0.2, 0.09),
      new THREE.Vector2(0, 0.08),
    ];
    return new THREE.LatheGeometry(pts, 28);
  }, []);
  useDisposables([bowl]);

  useFrame(() => {
    const t = timeRef.current;
    const flicker = 1 + Math.sin(t * 13) * 0.06 + Math.sin(t * 7.3) * 0.05;
    if (flame.current) {
      flame.current.scale.set(0.55 * flicker, 1.1 * (2 - flicker), 0.55 * flicker);
      flame.current.rotation.z = Math.sin(t * 3) * 0.08;
    }
    if (light.current) light.current.intensity = 2.2 * flicker;
  });

  return (
    <group position={position}>
      <mesh geometry={bowl}>
        <meshStandardMaterial color="#b4532a" roughness={0.8} side={THREE.DoubleSide} />
      </mesh>
      <mesh position={[0.25, 0.13, 0]} rotation={[0, 0, -0.5]}>
        <coneGeometry args={[0.04, 0.12, 12]} />
        <meshStandardMaterial color="#9c4523" roughness={0.8} />
      </mesh>
      <mesh ref={flame} position={[0.29, 0.24, 0]}>
        <sphereGeometry args={[0.07, 16, 16]} />
        <meshBasicMaterial color="#ffcf5a" />
      </mesh>
      <mesh position={[0.29, 0.22, 0]} scale={[1, 1.4, 1]}>
        <sphereGeometry args={[0.035, 12, 12]} />
        <meshBasicMaterial color="#fff6d6" />
      </mesh>
      <pointLight ref={light} position={[0.29, 0.35, 0]} color="#ffb347" distance={3.5} decay={2} />
    </group>
  );
}

/* --------------------------------------------- palm-leaf manuscript bundle */

const LEAF_LINES = ["அகர முதல எழுத்தெல்லாம்", "யாதும் ஊரே", "அறம் செய விரும்பு", "திங்களைப் போற்றுதும்", "ஊக்கமது கைவிடேல்"];

export function PalmLeafBundle({ position, timeRef }: { position: [number, number, number]; timeRef: TimeRef }) {
  const leaves = useRef<(THREE.Group | null)[]>([]);
  const materials = useMemo(
    () => LEAF_LINES.map((line, i) => new THREE.MeshStandardMaterial({ map: leafTexture(i + 7, line), roughness: 0.8 })),
    [],
  );
  useEffect(() => () => materials.forEach((m) => (m.map?.dispose(), m.dispose())), [materials]);
  const wood = useMemo(() => new THREE.MeshStandardMaterial({ color: "#6b3a1e", roughness: 0.7 }), []);
  useDisposables([wood]);

  useFrame(() => {
    const t = timeRef.current;
    const open = 0.5 + 0.5 * Math.sin(t * 0.45);
    leaves.current.forEach((g, i) => {
      if (!g) return;
      g.rotation.y = (i - (LEAF_LINES.length - 1) / 2) * 0.16 * open;
    });
  });

  const L = 1.5;
  const W = 0.21;
  return (
    <group position={position} rotation={[0.35, 0.5, 0.1]}>
      <mesh position={[L / 2 - 0.15, -0.03, 0]} material={wood}>
        <boxGeometry args={[L + 0.04, 0.03, W + 0.03]} />
      </mesh>
      {materials.map((m, i) => (
        <group key={i} ref={(el) => (leaves.current[i] = el)} position={[0, i * 0.012, 0]}>
          <mesh position={[L / 2 - 0.15, 0, 0]} rotation={[-Math.PI / 2, 0, 0]} material={m}>
            <planeGeometry args={[L, W]} />
          </mesh>
        </group>
      ))}
      <mesh position={[0, 0.03, 0]}>
        <cylinderGeometry args={[0.012, 0.012, 0.16, 8]} />
        <meshStandardMaterial color="#c0392b" />
      </mesh>
    </group>
  );
}

/* ------------------------------------------------------ Kili the parrot */

export function Parrot({
  position,
  timeRef,
  onGreet,
  pointer,
}: {
  position: [number, number, number];
  timeRef: TimeRef;
  onGreet: () => void;
  pointer: React.MutableRefObject<{ x: number; y: number }>;
}) {
  const root = useRef<THREE.Group>(null);
  const head = useRef<THREE.Group>(null);
  const leftWing = useRef<THREE.Mesh>(null);
  const rightWing = useRef<THREE.Mesh>(null);
  const waveUntil = useRef(0);

  useFrame(() => {
    const t = timeRef.current;
    const waving = t < waveUntil.current;
    if (root.current) {
      root.current.position.y = position[1] + Math.abs(Math.sin(t * 2.2)) * (waving ? 0.12 : 0.04);
      root.current.rotation.y = -0.5 + pointer.current.x * 0.35;
    }
    if (head.current) {
      head.current.rotation.z = Math.sin(t * 1.3) * 0.12;
      head.current.rotation.x = -pointer.current.y * 0.25;
    }
    const flap = waving ? Math.sin(t * 18) * 0.7 : Math.sin(t * 2) * 0.08;
    if (leftWing.current) leftWing.current.rotation.z = 0.35 + flap;
    if (rightWing.current) rightWing.current.rotation.z = -0.35 - flap;
  });

  const handleClick = (e: { stopPropagation: () => void }) => {
    e.stopPropagation();
    waveUntil.current = timeRef.current + 1.6;
    onGreet();
  };

  const setCursor = (c: string) => {
    if (typeof document !== "undefined") document.body.style.cursor = c;
  };

  return (
    <group
      ref={root}
      position={position}
      onClick={handleClick}
      onPointerOver={() => setCursor("pointer")}
      onPointerOut={() => setCursor("")}
      scale={0.85}
    >
      {/* body */}
      <mesh position={[0, 0.32, 0]} scale={[0.26, 0.34, 0.24]}>
        <sphereGeometry args={[1, 24, 24]} />
        <meshStandardMaterial color="#2ec26a" roughness={0.45} />
      </mesh>
      <mesh position={[0, 0.25, 0.12]} scale={[0.17, 0.22, 0.12]}>
        <sphereGeometry args={[1, 20, 20]} />
        <meshStandardMaterial color="#b9f27c" roughness={0.5} />
      </mesh>
      {/* tail */}
      <mesh position={[0, 0.02, -0.2]} rotation={[-0.9, 0, 0]}>
        <coneGeometry args={[0.09, 0.42, 12]} />
        <meshStandardMaterial color="#1f8f8a" roughness={0.5} />
      </mesh>
      {/* wings */}
      <mesh ref={leftWing} position={[0.24, 0.36, -0.02]} scale={[0.07, 0.22, 0.16]}>
        <sphereGeometry args={[1, 16, 16]} />
        <meshStandardMaterial color="#20a356" roughness={0.5} />
      </mesh>
      <mesh ref={rightWing} position={[-0.24, 0.36, -0.02]} scale={[0.07, 0.22, 0.16]}>
        <sphereGeometry args={[1, 16, 16]} />
        <meshStandardMaterial color="#20a356" roughness={0.5} />
      </mesh>
      {/* head */}
      <group ref={head} position={[0, 0.72, 0.03]}>
        <mesh scale={[0.22, 0.21, 0.21]}>
          <sphereGeometry args={[1, 24, 24]} />
          <meshStandardMaterial color="#34d27a" roughness={0.45} />
        </mesh>
        {[-1, 1].map((side) => (
          <group key={side} position={[side * 0.1, 0.03, 0.16]}>
            <mesh>
              <sphereGeometry args={[0.055, 16, 16]} />
              <meshStandardMaterial color="#ffffff" roughness={0.2} />
            </mesh>
            <mesh position={[0, 0, 0.035]}>
              <sphereGeometry args={[0.03, 12, 12]} />
              <meshStandardMaterial color="#1b1030" roughness={0.2} />
            </mesh>
            <mesh position={[side * -0.008, 0.012, 0.06]}>
              <sphereGeometry args={[0.009, 8, 8]} />
              <meshBasicMaterial color="#ffffff" />
            </mesh>
            <mesh position={[side * 0.03, -0.07, 0.02]} scale={[1, 0.6, 0.4]}>
              <sphereGeometry args={[0.035, 12, 12]} />
              <meshStandardMaterial color="#ff8fb8" roughness={0.6} />
            </mesh>
          </group>
        ))}
        <mesh position={[0, -0.05, 0.2]} rotation={[Math.PI / 2 + 0.5, 0, 0]}>
          <coneGeometry args={[0.065, 0.16, 16]} />
          <meshStandardMaterial color="#ff6a3d" roughness={0.4} />
        </mesh>
        <mesh position={[0, 0.2, -0.02]} rotation={[-0.4, 0, 0]}>
          <coneGeometry args={[0.04, 0.14, 10]} />
          <meshStandardMaterial color="#FFD447" roughness={0.5} />
        </mesh>
      </group>
      {/* feet */}
      {[-1, 1].map((side) => (
        <mesh key={side} position={[side * 0.08, -0.02, 0.04]} rotation={[Math.PI / 2, 0, 0]}>
          <torusGeometry args={[0.03, 0.012, 8, 12, Math.PI]} />
          <meshStandardMaterial color="#FF934A" />
        </mesh>
      ))}
    </group>
  );
}
