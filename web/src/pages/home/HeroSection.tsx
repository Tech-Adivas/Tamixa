import { Component, Suspense, lazy, useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { AnimatePresence, motion, useScroll, useTransform } from "motion/react";
import { ChevronDown, Sparkles } from "lucide-react";
import { Cloud, Kili, Lotus, TempleSkyline } from "./art";
import { useMotionPrefs } from "./motionPrefs";
import { useMediaQuery } from "./useMediaQuery";
import { useSpeech } from "./useSpeech";

const StorybookScene = lazy(() => import("./three/StorybookScene"));

type SceneMode = "pending" | "webgl" | "css";

/** True only for hardware-accelerated WebGL; software renderers can't animate the scene smoothly. */
function canUseWebGL(): boolean {
  try {
    const forced = new URLSearchParams(window.location.search).get("scene");
    if (forced === "css") return false;
    const canvas = document.createElement("canvas");
    const gl = (canvas.getContext("webgl2") ?? canvas.getContext("webgl")) as WebGLRenderingContext | null;
    if (!gl) return false;
    if (forced === "3d") return true;
    const info = gl.getExtension("WEBGL_debug_renderer_info");
    const renderer = String(info ? gl.getParameter(info.UNMASKED_RENDERER_WEBGL) : gl.getParameter(gl.RENDERER));
    gl.getExtension("WEBGL_lose_context")?.loseContext();
    return !/swiftshader|llvmpipe|softpipe|software|basic render/i.test(renderer);
  } catch {
    return false;
  }
}

function isLowPowerDevice(): boolean {
  const nav = navigator as Navigator & { deviceMemory?: number; connection?: { saveData?: boolean } };
  return (nav.hardwareConcurrency ?? 8) <= 2 || (nav.deviceMemory ?? 8) <= 2 || nav.connection?.saveData === true;
}

class SceneBoundary extends Component<{ fallback: ReactNode; children: ReactNode }, { failed: boolean }> {
  state = { failed: false };
  static getDerivedStateFromError() {
    return { failed: true };
  }
  componentDidCatch(error: unknown) {
    console.warn("Hero 3D scene failed; showing the lightweight version instead.", error);
  }
  render() {
    return this.state.failed ? this.props.fallback : this.props.children;
  }
}

/** Lightweight CSS storybook: loading state, low-power fallback and WebGL-less fallback. */
function CssStorybook({ onGreet }: { onGreet: () => void }) {
  return (
    <div className="tx-cssbook" aria-hidden>
      <div className="tx-cssbook-book">
        <div className="tx-cssbook-page tx-cssbook-page--left">
          <span lang="ta">அறம் செய விரும்பு</span>
        </div>
        <div className="tx-cssbook-page tx-cssbook-page--right">
          <span lang="ta">யாதும் ஊரே யாவரும் கேளிர்</span>
        </div>
        <div className="tx-cssbook-turn" />
      </div>
      {["அ", "ஆ", "இ"].map((l, i) => (
        <span key={l} className={`tx-cssbook-cube tx-cssbook-cube--${i}`} lang="ta">
          {l}
        </span>
      ))}
      <button type="button" className="tx-cssbook-kili" onClick={onGreet} tabIndex={-1}>
        <Kili />
      </button>
    </div>
  );
}

const GREETING = { ta: "வணக்கம்! வா, விளையாடலாம்!", en: "Hello! Come, let's play!" };

export function HeroSection() {
  const sectionRef = useRef<HTMLElement>(null);
  const { paused, reduced } = useMotionPrefs();
  const compact = useMediaQuery("(max-width: 900px)");
  const [mode, setMode] = useState<SceneMode>("pending");
  const [sceneReady, setSceneReady] = useState(false);
  const [visible, setVisible] = useState(true);
  const [greeting, setGreeting] = useState(false);
  const speech = useSpeech();

  useEffect(() => {
    const decide = () => setMode(canUseWebGL() && !isLowPowerDevice() ? "webgl" : "css");
    const w = window as Window & { requestIdleCallback?: (cb: () => void, o?: { timeout: number }) => number; cancelIdleCallback?: (id: number) => void };
    if (w.requestIdleCallback) {
      const id = w.requestIdleCallback(decide, { timeout: 1200 });
      return () => w.cancelIdleCallback?.(id);
    }
    const id = window.setTimeout(decide, 150);
    return () => window.clearTimeout(id);
  }, []);

  useEffect(() => {
    const el = sectionRef.current;
    if (!el || typeof IntersectionObserver === "undefined") return;
    const io = new IntersectionObserver(([entry]) => setVisible(entry.isIntersecting), { threshold: 0.02 });
    io.observe(el);
    return () => io.disconnect();
  }, []);

  useEffect(() => {
    if (!greeting) return;
    const id = window.setTimeout(() => setGreeting(false), 4200);
    return () => window.clearTimeout(id);
  }, [greeting]);

  const greet = useCallback(() => {
    setGreeting(true);
    speech.play(
      [
        { text: GREETING.ta, lang: "ta" },
        { text: GREETING.en, lang: "en" },
      ],
      0,
      { rate: 0.95 },
    );
  }, [speech]);

  const onSceneReady = useCallback(() => setSceneReady(true), []);
  const onSceneTooSlow = useCallback(() => {
    if (new URLSearchParams(window.location.search).get("scene") === "3d") return;
    setMode("css");
    setSceneReady(false);
  }, []);

  const { scrollYProgress } = useScroll({ target: sectionRef, offset: ["start start", "end start"] });
  const contentY = useTransform(scrollYProgress, [0, 1], [0, reduced ? 0 : 140]);
  const skyY = useTransform(scrollYProgress, [0, 1], [0, reduced ? 0 : 80]);
  const templeY = useTransform(scrollYProgress, [0, 1], [0, reduced ? 0 : 40]);
  const contentOpacity = useTransform(scrollYProgress, [0, 0.7], [1, reduced ? 1 : 0.2]);

  const showCss = mode !== "webgl" || !sceneReady;

  return (
    <section id="top" ref={sectionRef} className="tx-hero" aria-labelledby="tx-hero-title">
      <div className="tx-hero-sky" aria-hidden>
        <motion.div className="tx-hero-layer" style={{ y: skyY }}>
          <span className="tx-rays" />
          <span className="tx-stars-field" />
          <Cloud className="tx-cloud tx-cloud--1" />
          <Cloud className="tx-cloud tx-cloud--2" />
          <Cloud className="tx-cloud tx-cloud--3" />
          {["அ", "ஆ", "இ", "ஈ", "உ"].map((l, i) => (
            <span key={l} className={`tx-float-letter tx-float-letter--${i}`} lang="ta">
              {l}
            </span>
          ))}
          <Lotus className="tx-hero-lotus tx-hero-lotus--1" />
          <Lotus className="tx-hero-lotus tx-hero-lotus--2" />
        </motion.div>
        <motion.div className="tx-hero-temple" style={{ y: templeY }}>
          <TempleSkyline className="tx-hero-temple-svg" />
        </motion.div>
      </div>

      <div className="tx-hero-stage">
        {showCss && (
          <div className={`tx-hero-fallback${mode === "webgl" ? " is-loading" : ""}`}>
            <CssStorybook onGreet={greet} />
          </div>
        )}
        {mode === "webgl" && (
          <div className={`tx-hero-canvas${sceneReady ? " is-ready" : ""}`}>
            <SceneBoundary fallback={<CssStorybook onGreet={greet} />}>
              <Suspense fallback={null}>
                <StorybookScene
                  running={!paused && visible}
                  startStill={paused}
                  compact={compact}
                  onGreet={greet}
                  onReady={onSceneReady}
                  onTooSlow={onSceneTooSlow}
                />
              </Suspense>
            </SceneBoundary>
          </div>
        )}
        <AnimatePresence>
          {greeting && (
            <motion.div
              className="tx-greeting"
              role="status"
              initial={{ opacity: 0, scale: 0.8, y: 10 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.9 }}
            >
              <span lang="ta">{GREETING.ta}</span>
              <span>{GREETING.en}</span>
            </motion.div>
          )}
        </AnimatePresence>
      </div>

      <motion.div className="tx-hero-content" style={{ y: contentY, opacity: contentOpacity }}>
        <p className="tx-chip">
          <Sparkles size={16} aria-hidden /> <span lang="ta">பழந்தமிழ் கதைகளும் பாடல்களும்</span>
        </p>
        <h1 id="tx-hero-title" className="tx-hero-title">
          <span className="tx-hero-ta" lang="ta">
            தமிழோடு விளையாடு!
          </span>
          <span className="tx-hero-en">Discover the Magic of Tamil Stories &amp; Songs</span>
        </h1>
        <p className="tx-hero-lead">
          Step into a magical world of ancient Tamil stories, beautiful songs, timeless wisdom, and exciting adventures made
          especially for little learners.
        </p>
        <div className="tx-hero-ctas">
          <Link to="/register" className="tx-btn tx-btn--primary tx-btn--lg">
            Start Your Adventure
          </Link>
          <a href="#library" className="tx-btn tx-btn--ghost tx-btn--lg">
            Explore Magical Stories
          </a>
        </div>
        <button type="button" className="tx-hero-hint" onClick={greet}>
          <span className="tx-hero-hint-kili" aria-hidden>
            <Kili />
          </span>
          Say hello to Kili the parrot
        </button>
      </motion.div>

      <a href="#adventure" className="tx-scroll-cue" aria-label="Scroll to the adventure map">
        <ChevronDown size={22} aria-hidden />
      </a>
    </section>
  );
}
