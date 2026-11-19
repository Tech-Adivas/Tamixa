import { useEffect, useRef, useState, type CSSProperties } from "react";
import { ArrowLeft, ArrowRight } from "lucide-react";
import { THINAI } from "./reference";
import { Landscape3DFigure, type Landscape3DId } from "./Landscape3DFigure";

const COUNT = THINAI.length;
const DURATION = 650;
const EASE = "cubic-bezier(0.4, 0, 0.2, 1)";

type Role = "center" | "left" | "right" | "backLeft" | "backRight";

function roleOf(index: number, active: number): Role {
  const offset = (index - active + COUNT) % COUNT;
  if (offset === 0) return "center";
  if (offset === 1) return "right";
  if (offset === COUNT - 1) return "left";
  return offset === 2 ? "backRight" : "backLeft";
}

function roleStyle(role: Role, isMobile: boolean): CSSProperties {
  switch (role) {
    case "center":
      return { left: "50%", height: isMobile ? "52%" : "74%", bottom: isMobile ? "22%" : "0%", transform: "translateX(-50%) scale(1)", filter: "blur(0px)", opacity: 1, zIndex: 20 };
    case "left":
      return { left: isMobile ? "12%" : "27%", height: isMobile ? "21%" : "36%", bottom: isMobile ? "32%" : "16%", transform: "translateX(-50%) scale(1)", filter: "blur(2px)", opacity: 0.85, zIndex: 10 };
    case "right":
      return { left: isMobile ? "88%" : "73%", height: isMobile ? "21%" : "36%", bottom: isMobile ? "32%" : "16%", transform: "translateX(-50%) scale(1)", filter: "blur(2px)", opacity: 0.85, zIndex: 10 };
    case "backLeft":
      return { left: isMobile ? "32%" : "38%", height: isMobile ? "15%" : "26%", bottom: isMobile ? "35%" : "20%", transform: "translateX(-50%) scale(1)", filter: "blur(4px)", opacity: 0.9, zIndex: 5 };
    case "backRight":
      return { left: isMobile ? "68%" : "62%", height: isMobile ? "15%" : "26%", bottom: isMobile ? "35%" : "20%", transform: "translateX(-50%) scale(1)", filter: "blur(4px)", opacity: 0.9, zIndex: 5 };
  }
}

/** Photograph behind each landscape. */
const HERO_PHOTOS: Record<string, string> = {
  kurinji: "/landscapes/kurinji.webp",
  mullai: "/landscapes/mullai.webp",
  marutham: "/landscapes/marutham.webp",
  neithal: "/landscapes/neithal.webp",
  paalai: "/landscapes/paalai.webp",
};

const GRAIN =
  "url(\"data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='200' height='200'><filter id='n'><feTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='4' stitchTiles='stitch'/></filter><rect width='100%25' height='100%25' filter='url(%23n)' opacity='0.08'/></svg>\")";

const TRANSITION = ["transform", "filter", "opacity", "left", "height", "bottom"].map((p) => `${p} ${DURATION}ms ${EASE}`).join(", ");

export function HeroSection() {
  const [activeIndex, setActiveIndex] = useState(0);
  const [isAnimating, setIsAnimating] = useState(false);
  const [isMobile, setIsMobile] = useState(() => typeof window !== "undefined" && window.innerWidth < 640);
  const lockTimer = useRef<number | undefined>(undefined);

  useEffect(() => {
    const onResize = () => setIsMobile(window.innerWidth < 640);
    window.addEventListener("resize", onResize);
    return () => window.removeEventListener("resize", onResize);
  }, []);

  useEffect(() => () => window.clearTimeout(lockTimer.current), []);

  const navigate = (direction: "next" | "prev") => {
    if (isAnimating) return;
    setIsAnimating(true);
    setActiveIndex((prev) => (direction === "next" ? (prev + 1) % COUNT : (prev + COUNT - 1) % COUNT));
    lockTimer.current = window.setTimeout(() => setIsAnimating(false), DURATION);
  };

  // Photos download as they are needed: the one in front and the next one, not all five up front.
  const [loaded, setLoaded] = useState<ReadonlySet<number>>(() => new Set([0, 1]));
  useEffect(() => {
    setLoaded((cur) => {
      const next = (activeIndex + 1) % COUNT;
      const prev = (activeIndex + COUNT - 1) % COUNT;
      if (cur.has(activeIndex) && cur.has(next) && cur.has(prev)) return cur;
      return new Set(cur).add(activeIndex).add(next).add(prev);
    });
  }, [activeIndex]);

  const active = THINAI[activeIndex];

  return (
    <section id="landscapes" className="tx-hero" aria-labelledby="tx-hero-title" aria-roledescription="carousel">
      {THINAI.map((t, i) => (
        <span
          key={t.id}
          className="tx-hero-bg"
          aria-hidden
          data-photo={t.id}
          style={{
            backgroundImage: loaded.has(i) ? `url(${HERO_PHOTOS[t.id]})` : undefined,
            opacity: i === activeIndex ? 1 : 0,
            transition: `opacity ${DURATION}ms ${EASE}`,
          }}
        />
      ))}
      <span className="tx-hero-glow" aria-hidden />
      <span className="tx-stars-field" aria-hidden />
      <span className="tx-grain" aria-hidden style={{ backgroundImage: GRAIN }} />

      <h2 id="tx-hero-title" className="tx-visually-hidden">
        Tamixa: Tamil literature and culture. The five landscapes of Sangam poetry.
      </h2>

      <div className="tx-ghost" aria-hidden>
        {THINAI.map((t, i) => (
          <span key={t.id} lang="ta" className="tx-ghost-word" style={{ opacity: i === activeIndex ? 1 : 0, transition: `opacity ${DURATION}ms ${EASE}` }}>
            {t.tamil}
          </span>
        ))}
      </div>

      <p className="tx-hero-label">
        Tamixa · <span lang="ta">ஐந்திணை</span> · The five landscapes
      </p>

      <div className="tx-carousel" aria-hidden>
        {THINAI.map((t, i) => (
          <div key={t.id} className="tx-figure" style={{ ...roleStyle(roleOf(i, activeIndex), isMobile), transition: TRANSITION, willChange: "transform, filter, opacity" }}>
            <Landscape3DFigure id={t.id as Landscape3DId} />
          </div>
        ))}
      </div>

      <div className="tx-hero-info">
        <p className="tx-hero-count">
          {String(activeIndex + 1).padStart(2, "0")} / {String(COUNT).padStart(2, "0")}
        </p>
        <div aria-live="polite">
          <p className="tx-hero-name">
            <span lang="ta">{active.tamil}</span> {active.name}
          </p>
          <p className="tx-hero-desc">
            <strong>{active.land}.</strong> {active.life}. Mood: {active.mood.toLowerCase()} · Deity: {active.deity} · Flower: {active.flower}.
          </p>
        </div>
        <div className="tx-hero-nav">
          <button type="button" className="tx-round-btn" onClick={() => navigate("prev")} aria-label="Previous landscape">
            <ArrowLeft size={26} strokeWidth={2.25} aria-hidden />
          </button>
          <button type="button" className="tx-round-btn" onClick={() => navigate("next")} aria-label="Next landscape">
            <ArrowRight size={26} strokeWidth={2.25} aria-hidden />
          </button>
        </div>
      </div>

      <a href="#traditions" className="tx-discover">
        Explore culture
        <ArrowRight className="tx-discover-icon" strokeWidth={2.25} aria-hidden />
      </a>
    </section>
  );
}
