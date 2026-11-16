import { useEffect, useMemo, useRef } from "react";
import { useFrame } from "@react-three/fiber";
import * as THREE from "three";
import { coverTexture, pageTexture } from "./textures";
import { LOOP_START, PAGES, introProgress, pageState } from "./timing";

/** Page faces. Fronts are seen on the right-hand side, backs once the page has turned. */
const FRONTS = [
  ["அறம் செய விரும்பு", "ஆறுவது சினம்", "இயல்வது கரவேல்", "ஈவது விலக்கேல்"],
  ["எண்ணென்ப ஏனை", "எழுத்தென்ப இவ்விரண்டும்", "கண்ணென்ப வாழும்", "உயிர்க்கு"],
  ["யாதும் ஊரே", "யாவரும் கேளிர்", "தீதும் நன்றும்", "பிறர்தர வாரா"],
  ["அ ஆ இ ஈ", "உ ஊ எ ஏ", "ஐ ஒ ஓ ஔ", "உயிர் எழுத்துகள்"],
  ["அன்னையும் பிதாவும்", "முன்னறி தெய்வம்", "ஆலயம் தொழுவது", "சாலவும் நன்று"],
  ["திங்களைப் போற்றுதும்", "ஞாயிறு போற்றுதும்", "மாமழை போற்றுதும்", "சிலப்பதிகாரம்"],
];
const BACKS = [
  ["உடையது விளம்பேல்", "ஊக்கமது கைவிடேல்", "ஆத்திசூடி", "ஔவையார்"],
  ["இனிய உளவாக", "இன்னாத கூறல்", "கனியிருப்பக்", "காய்கவர்ந் தற்று"],
  ["க் ங் ச் ஞ்", "ட் ண் த் ந்", "ப் ம் ய் ர்", "மெய் எழுத்துகள்"],
  ["அகர முதல", "எழுத்தெல்லாம் ஆதி", "பகவன் முதற்றே", "உலகு"],
  ["இல்லறம் அல்லது", "நல்லறம் அன்று", "கொன்றை வேந்தன்", "ஔவையார்"],
  ["மணிமேகலை", "அமுதசுரபி", "கண்ணகி", "சிலம்பு"],
];

const PAGE_W = 1.55;
const PAGE_H = 2.05;
const COVER_T = 0.05;
const STACK_T = 0.1;
const BOOK_TOP = COVER_T + STACK_T;

const SEG_U = 24;
const SEG_V = 2;

function makePageGeometry() {
  const geo = new THREE.BufferGeometry();
  const verts = (SEG_U + 1) * (SEG_V + 1);
  const uv = new Float32Array(verts * 2);
  const index: number[] = [];
  for (let j = 0; j <= SEG_V; j++) {
    for (let i = 0; i <= SEG_U; i++) {
      const k = j * (SEG_U + 1) + i;
      uv[k * 2] = i / SEG_U;
      uv[k * 2 + 1] = 1 - j / SEG_V;
      if (i < SEG_U && j < SEG_V) {
        const a = k;
        const b = k + 1;
        const c = k + SEG_U + 1;
        const d = c + 1;
        index.push(a, c, b, b, c, d);
      }
    }
  }
  geo.setAttribute("position", new THREE.BufferAttribute(new Float32Array(verts * 3), 3));
  geo.setAttribute("uv", new THREE.BufferAttribute(uv, 2));
  geo.setIndex(index);
  return geo;
}

const xs = new Float32Array(SEG_U + 1);
const ys = new Float32Array(SEG_U + 1);

/** Bends a page around the spine (z axis). theta 0 = lying right, PI = lying left. */
function shapePage(geo: THREE.BufferGeometry, theta: number, lift: number) {
  const curl = 0.55 * Math.sin(theta);
  const ds = PAGE_W / SEG_U;
  xs[0] = 0;
  ys[0] = 0;
  for (let i = 1; i <= SEG_U; i++) {
    const u = (i - 0.5) / SEG_U;
    const phi = Math.min(Math.PI, Math.max(0, theta - curl * Math.pow(u, 1.3)));
    xs[i] = xs[i - 1] + Math.cos(phi) * ds;
    ys[i] = ys[i - 1] + Math.sin(phi) * ds;
  }
  const pos = geo.attributes.position.array as Float32Array;
  for (let j = 0; j <= SEG_V; j++) {
    const z = -PAGE_H / 2 + (j / SEG_V) * PAGE_H;
    for (let i = 0; i <= SEG_U; i++) {
      const k = (j * (SEG_U + 1) + i) * 3;
      pos[k] = xs[i];
      pos[k + 1] = BOOK_TOP + lift + ys[i];
      pos[k + 2] = z;
    }
  }
  geo.attributes.position.needsUpdate = true;
  geo.computeVertexNormals();
}

export function Book({ textureSize, timeRef }: { textureSize: number; timeRef: React.MutableRefObject<number> }) {
  const leftHalf = useRef<THREE.Group>(null);

  const { fronts, backs, cover, geometries } = useMemo(
    () => ({
      fronts: FRONTS.map((lines, i) => pageTexture(lines, i + 1, textureSize)),
      backs: BACKS.map((lines, i) => pageTexture(lines, i + 40, textureSize, true)),
      cover: coverTexture(textureSize),
      geometries: FRONTS.map(() => makePageGeometry()),
    }),
    [textureSize],
  );

  const materials = useMemo(() => {
    const leather = new THREE.MeshStandardMaterial({ color: "#7a1530", roughness: 0.55, metalness: 0.1 });
    const coverFace = new THREE.MeshStandardMaterial({ map: cover, roughness: 0.5, metalness: 0.15 });
    const edges = new THREE.MeshStandardMaterial({ color: "#f3e1b6", roughness: 0.9 });
    return {
      leather,
      edges,
      // Box face order: +x, -x, +y, -y, +z, -z. The outside of a cover is its -y face.
      leftCover: [leather, leather, leather, coverFace, leather, leather],
      fronts: fronts.map((map) => new THREE.MeshStandardMaterial({ map, roughness: 0.85, side: THREE.FrontSide })),
      backs: backs.map((map) => new THREE.MeshStandardMaterial({ map, roughness: 0.85, side: THREE.BackSide })),
    };
  }, [cover, fronts, backs]);

  useEffect(
    () => () => {
      [...fronts, ...backs, cover].forEach((t) => t.dispose());
      geometries.forEach((g) => g.dispose());
      [materials.leather, materials.edges, ...materials.leftCover, ...materials.fronts, ...materials.backs].forEach((m) => m.dispose());
    },
    [fronts, backs, cover, geometries, materials],
  );

  useFrame(() => {
    const t = timeRef.current;
    const opened = introProgress(t);
    const coverAngle = -Math.PI + Math.PI * opened;
    if (leftHalf.current) leftHalf.current.rotation.z = coverAngle;
    const loopT = Math.max(0, t - LOOP_START);
    for (let i = 0; i < PAGES; i++) {
      const s = pageState(i, loopT);
      shapePage(geometries[i], Math.min(s.theta, Math.PI + coverAngle), s.lift);
    }
  });

  const coverW = PAGE_W + 0.06;
  const coverH = PAGE_H + 0.12;

  return (
    <group>
      {/* Right half: back cover + page block */}
      <mesh position={[coverW / 2, COVER_T / 2, 0]} material={materials.leather} castShadow>
        <boxGeometry args={[coverW, COVER_T, coverH]} />
      </mesh>
      <mesh position={[PAGE_W / 2, COVER_T + STACK_T / 2, 0]} material={materials.edges}>
        <boxGeometry args={[PAGE_W, STACK_T, PAGE_H]} />
      </mesh>

      {/* Spine */}
      <mesh position={[0, BOOK_TOP * 0.45, 0]} rotation={[Math.PI / 2, 0, 0]} material={materials.leather}>
        <cylinderGeometry args={[BOOK_TOP * 0.55, BOOK_TOP * 0.55, coverH, 20, 1, false, Math.PI / 2, Math.PI]} />
      </mesh>

      {/* Left half pivots on the spine to open the book */}
      <group ref={leftHalf} position={[0, BOOK_TOP, 0]}>
        <mesh position={[-coverW / 2, -BOOK_TOP + COVER_T / 2, 0]} material={materials.leftCover}>
          <boxGeometry args={[coverW, COVER_T, coverH]} />
        </mesh>
        <mesh position={[-PAGE_W / 2, -BOOK_TOP + COVER_T + STACK_T / 2, 0]} material={materials.edges}>
          <boxGeometry args={[PAGE_W, STACK_T, PAGE_H]} />
        </mesh>
      </group>

      {geometries.map((geo, i) => (
        <group key={i}>
          <mesh geometry={geo} material={materials.fronts[i]} frustumCulled={false} />
          <mesh geometry={geo} material={materials.backs[i]} frustumCulled={false} />
        </group>
      ))}
    </group>
  );
}
