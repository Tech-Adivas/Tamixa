import { Suspense, useEffect, useMemo, useRef, useState } from "react";
import { Canvas, useFrame, useThree } from "@react-three/fiber";
import { PerformanceMonitor, Sparkles } from "@react-three/drei";
import * as THREE from "three";
import { Book } from "./Book";
import { STILL_TIME, introProgress } from "./timing";
import { GoldParticles, LetterCube, OilLamp, PalmLeafBundle, Parrot, RisingLetters } from "./Props";
import { ensureFonts, shadowTexture } from "./textures";

export type StorybookSceneProps = {
  /** Advance the animation clock (false when paused or off-screen). */
  running: boolean;
  /** Start from the frozen "open book" pose (reduced motion / paused on load). */
  startStill: boolean;
  /** Lighter scene for phones and small tablets. */
  compact: boolean;
  onGreet: () => void;
  onReady?: () => void;
  /** Frame rate stayed low even at reduced resolution: caller should switch to the CSS fallback. */
  onTooSlow?: () => void;
};

/** Suspends until the Tamil web font is ready, so canvas textures use it. */
const fonts = (() => {
  let done = false;
  let pending: Promise<void> | null = null;
  return {
    read() {
      if (done) return;
      if (!pending) pending = ensureFonts().then(() => void (done = true));
      throw pending;
    },
  };
})();

const CUBES: { letters: string[]; hue: number; size: number; position: [number, number, number]; speed: number; compact: boolean }[] = [
  { letters: ["அ", "ஆ", "இ", "ஈ", "உ", "ஊ"], hue: 38, size: 0.46, position: [-1.95, 1.35, -0.35], speed: 1, compact: true },
  { letters: ["க", "ங", "ச", "ஞ", "ட", "ண"], hue: 330, size: 0.36, position: [1.85, 1.6, -0.7], speed: 0.8, compact: true },
  { letters: ["த", "ந", "ப", "ம", "ய", "ர"], hue: 200, size: 0.3, position: [2.0, 0.55, 0.55], speed: 1.2, compact: false },
];

function World({ running, startStill, compact, onGreet, onReady }: Omit<StorybookSceneProps, "onTooSlow">) {
  fonts.read();
  const timeRef = useRef(startStill ? STILL_TIME : 0);
  const pointer = useRef({ x: 0, y: 0 });
  const target = useRef({ x: 0, y: 0 });
  const rig = useRef<THREE.Group>(null);
  const { size, viewport, camera } = useThree();
  const shadow = useMemo(() => shadowTexture(), []);
  useEffect(() => () => shadow.dispose(), [shadow]);

  useEffect(() => {
    camera.lookAt(0, 0.45, 0);
    onReady?.();
  }, [camera, onReady]);

  useEffect(() => {
    const onMove = (e: PointerEvent) => {
      if (e.pointerType !== "mouse") return;
      target.current.x = (e.clientX / window.innerWidth) * 2 - 1;
      target.current.y = (e.clientY / window.innerHeight) * 2 - 1;
    };
    window.addEventListener("pointermove", onMove, { passive: true });
    return () => window.removeEventListener("pointermove", onMove);
  }, []);

  const aspect = size.width / Math.max(1, size.height);
  const wide = aspect > 1.15;
  const layout = wide
    ? { x: Math.min(viewport.width * 0.2, 2.1), y: -0.1, scale: Math.min(0.86, viewport.width / 9.4) }
    : { x: 0, y: -0.25, scale: Math.min(0.95, viewport.width / 4.6) };
  const scrollFx = wide ? 1 : 0.3;

  useFrame((_, dt) => {
    if (running) timeRef.current += Math.min(dt, 0.1);
    const t = timeRef.current;
    pointer.current.x += (target.current.x - pointer.current.x) * 0.05;
    pointer.current.y += (target.current.y - pointer.current.y) * 0.05;
    const scroll = scrollFx * Math.min(1, Math.max(0, window.scrollY / Math.max(1, window.innerHeight)));
    const g = rig.current;
    if (!g) return;
    g.position.set(layout.x, layout.y + Math.sin(t * 0.8) * 0.06 + scroll * 0.9, scroll * -0.6);
    g.rotation.set(0.05 + pointer.current.y * 0.07 + scroll * 0.45, (wide ? -0.32 : -0.12) + pointer.current.x * 0.22 + scroll * 0.4, 0);
    g.scale.setScalar(layout.scale * (1 - scroll * 0.15));
  });

  const active = () => introProgress(timeRef.current);

  return (
    <>
      <ambientLight intensity={0.55} />
      <hemisphereLight args={["#e9dcff", "#ffcf9e", 0.9]} />
      <directionalLight position={[-3, 6, 4]} intensity={1.7} color="#fff3dc" />
      <pointLight position={[0, 1.6, -2.4]} intensity={6} distance={8} color="#7138DB" />
      <pointLight position={[0, 1.2, 0.4]} intensity={2.5} distance={4} color="#ffcf6b" />

      <group ref={rig}>
        <mesh position={[0, -0.005, 0.1]} rotation={[-Math.PI / 2, 0, 0]}>
          <planeGeometry args={[5.4, 3.8]} />
          <meshBasicMaterial map={shadow} transparent depthWrite={false} />
        </mesh>
        <Book textureSize={compact ? 384 : 512} timeRef={timeRef} />
        <RisingLetters timeRef={timeRef} active={active} />
        <GoldParticles count={compact ? 70 : 180} timeRef={timeRef} active={active} />
        {CUBES.filter((c) => !compact || c.compact).map((c) => (
          <LetterCube key={c.hue} {...c} timeRef={timeRef} />
        ))}
        <OilLamp position={[-1.45, 0, 1.3]} timeRef={timeRef} />
        {!compact && <PalmLeafBundle position={[-2.45, 0.35, -1.1]} timeRef={timeRef} />}
        <Parrot position={[1.55, 0, 1.2]} timeRef={timeRef} onGreet={onGreet} pointer={pointer} />
        <Sparkles count={compact ? 24 : 60} scale={[6, 3.2, 4]} position={[0, 1.4, 0]} size={3} speed={running ? 0.35 : 0} color="#ffe39a" />
      </group>
    </>
  );
}

export default function StorybookScene({ onTooSlow, ...props }: StorybookSceneProps) {
  const [dpr, setDpr] = useState<number>(() => Math.min(window.devicePixelRatio || 1, props.compact ? 1.5 : 1.75));
  const declines = useRef(0);

  return (
    <Canvas
      dpr={dpr}
      frameloop={props.running ? "always" : "demand"}
      camera={{ position: [0, 3.3, 5.6], fov: 38, near: 0.1, far: 50 }}
      gl={{ antialias: !props.compact, alpha: true, powerPreference: "high-performance" }}
      style={{ background: "transparent" }}
    >
      {props.running && (
        <PerformanceMonitor
          bounds={() => [28, 55]}
          onIncline={() => (declines.current = 0)}
          onDecline={() => {
            declines.current += 1;
            if (declines.current === 1) setDpr(1);
            else if (declines.current >= 3) onTooSlow?.();
          }}
        />
      )}
      <Suspense fallback={null}>
        <World {...props} />
      </Suspense>
    </Canvas>
  );
}
