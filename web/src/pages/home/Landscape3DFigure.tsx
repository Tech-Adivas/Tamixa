import { useEffect, useRef, useState } from "react";
import { useMotionPrefs } from "./MotionPrefsProvider";
import { ThinaiFigure } from "./ThinaiFigure";
import { canUseWebGL } from "./webgl";
import type { SceneFactory, TerrainHandle } from "./terrain/sceneKit";

export type Landscape3DId = "kurinji" | "mullai" | "marutham" | "neithal" | "paalai";

const LOADERS: Record<Landscape3DId, () => Promise<{ createScene: SceneFactory }>> = {
  kurinji: () => import("./terrain/kurinjiScene"),
  mullai: () => import("./terrain/mullaiScene"),
  marutham: () => import("./terrain/maruthamScene"),
  neithal: () => import("./terrain/neithalScene"),
  paalai: () => import("./terrain/paalaiScene"),
};
const loading = new Map<Landscape3DId, Promise<{ createScene: SceneFactory }>>();

/** Loads a landscape's 3D code once and shares the download between renders. */
function loadScene(id: Landscape3DId) {
  let promise = loading.get(id);
  if (!promise) {
    promise = LOADERS[id]();
    loading.set(id, promise);
  }
  return promise;
}

/**
 * A landscape as real 3D terrain (three.js, loaded on demand). Shows a soft glow while loading (never the
 * old drawing), and shows the SVG drawing only on devices without hardware WebGL or if the 3D scene fails.
 */
export function Landscape3DFigure({ id }: { id: Landscape3DId }) {
  const [use3d] = useState(() => typeof window !== "undefined" && canUseWebGL());
  // Start fetching the 3D code immediately so the scene appears as soon as possible.
  const [sceneModule] = useState(() => (use3d ? loadScene(id) : null));
  const [ready, setReady] = useState(false);
  const [failed, setFailed] = useState(false);
  const hostRef = useRef<HTMLDivElement>(null);
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const handleRef = useRef<TerrainHandle | null>(null);
  const { paused } = useMotionPrefs();
  const pausedRef = useRef(paused);
  pausedRef.current = paused;
  const kickRef = useRef<() => void>(() => {});

  useEffect(() => {
    if (!use3d) return;
    const host = hostRef.current;
    const canvas = canvasRef.current;
    if (!host || !canvas) return;
    let cancelled = false;
    let raf = 0;
    let visible = true;
    let last = performance.now();
    let resizeObs: ResizeObserver | undefined;
    let io: IntersectionObserver | undefined;

    const loop = (now: number) => {
      raf = 0;
      const handle = handleRef.current;
      if (!handle || cancelled) return;
      const dt = (now - last) / 1000;
      last = now;
      if (!pausedRef.current && visible) handle.frame(dt);
      if (!pausedRef.current && visible) raf = requestAnimationFrame(loop);
    };
    const kick = () => {
      if (!raf && !cancelled) {
        last = performance.now();
        raf = requestAnimationFrame(loop);
      }
    };
    kickRef.current = kick;

    (sceneModule ?? loadScene(id))
      .then(({ createScene }) => {
        if (cancelled) return;
        const quality = window.matchMedia?.("(max-width: 640px)").matches ? "low" : "high";
        const handle = createScene(canvas, quality);
        handleRef.current = handle;
        const size = () => handle.resize(host.clientWidth, host.clientHeight);
        size();
        resizeObs = typeof ResizeObserver !== "undefined" ? new ResizeObserver(size) : undefined;
        resizeObs?.observe(host);
        if (typeof IntersectionObserver !== "undefined") {
          io = new IntersectionObserver(([entry]) => {
            visible = entry.isIntersecting;
            if (visible) kick();
          });
          io.observe(host);
        }
        setReady(true);
        kick();
      })
      .catch((error) => {
        console.warn(`${id} 3D landscape failed; showing the illustration instead.`, error);
        setFailed(true);
      });

    return () => {
      cancelled = true;
      if (raf) cancelAnimationFrame(raf);
      resizeObs?.disconnect();
      io?.disconnect();
      handleRef.current?.dispose();
      handleRef.current = null;
    };
  }, [use3d, sceneModule, id]);

  // Resume the render loop when animations are switched back on.
  useEffect(() => {
    if (!paused) kickRef.current();
  }, [paused]);

  const show3d = use3d && !failed;
  return (
    <div ref={hostRef} className="tx-landscape3d">
      {!show3d && <ThinaiFigure id={id} />}
      {show3d && !ready && <span className="tx-landscape3d-loading" aria-hidden />}
      {show3d && <canvas ref={canvasRef} className={`tx-landscape3d-canvas${ready ? " is-ready" : ""}`} aria-hidden />}
    </div>
  );
}
