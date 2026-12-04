/**
 * Reusable discovery illustration + reveal — port of mobile `DiscoveryReveal.kt`, driven by the discovery's animation
 * template (one template per category, not a custom animation per fact). Before `revealed` the subject is a soft
 * silhouette with a gentle idle motion; revealing plays a ~2.5 s template animation and places the reveal symbols
 * (❤️ ×3 around the octopus…). With reduced motion the final state is shown still.
 */
import { useEffect, useLayoutEffect, useRef, useState, type CSSProperties } from "react";
import type { AnimationTemplate, Illustration } from "./model";
import { symbolAngle } from "./rules";
import "./discovery.css";

const REVEAL_MS = 2500;
const ease = (x: number) => {
  const c = Math.min(1, Math.max(0, x));
  return c * c * (3 - 2 * c);
};

export function DiscoveryReveal({
  illustration,
  template,
  revealed,
  reducedMotion,
  description,
  subjectSize = 132,
  className = "",
  style,
}: {
  illustration: Illustration;
  template: AnimationTemplate;
  revealed: boolean;
  reducedMotion: boolean;
  description: string;
  subjectSize?: number;
  className?: string;
  style?: CSSProperties;
}) {
  const box = useRef<HTMLDivElement>(null);
  const [size, setSize] = useState({ w: subjectSize * 1.8, h: subjectSize * 1.6 });

  // Animate only when the reveal happens while on screen (mobile starts at 1 when already revealed).
  const [hiddenSeen, setHiddenSeen] = useState(!revealed);
  if (!revealed && !hiddenSeen) setHiddenSeen(true);
  const animate = revealed && hiddenSeen && !reducedMotion;
  const still = reducedMotion;

  useLayoutEffect(() => {
    const el = box.current;
    if (!el) return;
    const measure = () => {
      const r = el.getBoundingClientRect();
      if (r.width > 0 && r.height > 0) setSize({ w: r.width, h: r.height });
    };
    measure();
    if (typeof ResizeObserver === "undefined") return;
    const ro = new ResizeObserver(measure);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  const symbol = illustration.revealSymbol;
  const count = illustration.revealCount ?? 0;
  const hasSymbols = !!symbol && count > 0 && revealed;

  // Number template: the count appears visually 1, 2, 3…
  const [shown, setShown] = useState(count);
  useEffect(() => {
    if (template !== "number" || !animate) return;
    let frame = 0;
    const start = performance.now();
    const tick = (t: number) => {
      const p = (t - start) / REVEAL_MS;
      setShown(Math.max(0, Math.min(count, Math.floor(count * ease((p - 0.4) / 0.5)))));
      if (p < 1) frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [template, animate, count]);

  const radius = Math.min(size.w, size.h) * 0.38;
  const r = radius * 0.95;
  const stateCls = [revealed ? "is-revealed" : "is-hidden", animate ? "is-revealing" : "", still ? "is-still" : ""].join(" ");

  return (
    <div ref={box} className={`dyk-reveal tpl-${template} ${stateCls} ${className}`} style={style} role="img" aria-label={description}>
      <span className="dyk-glow" aria-hidden />
      {template === "space" ? (
        <svg className="dyk-orbit" width={size.w} height={size.h} aria-hidden>
          <circle cx={size.w / 2} cy={size.h / 2} r={radius} fill="none" stroke="#7C3AED" strokeWidth={2} strokeDasharray="10 10" />
        </svg>
      ) : null}
      <span className="dyk-enter" aria-hidden>
        <span className="dyk-idle">
          <span className="dyk-pulse" style={{ fontSize: subjectSize * 0.72 }}>
            <span className="dyk-subject">{illustration.emoji}</span>
            <span className="dyk-silhouette">{illustration.emoji}</span>
          </span>
        </span>
      </span>
      {hasSymbols ? (
        <span className="dyk-symbols" aria-hidden>
          {Array.from({ length: count }, (_, i) => {
            const a = symbolAngle(template, i, count);
            const start = 0.4 + i * (0.45 / count);
            return (
              <span
                key={i}
                className="dyk-symbol-pos"
                style={{ transform: `translate(calc(${r * Math.cos(a)}px - 50%), calc(${r * Math.sin(a)}px - 50%))` }}
              >
                <span className="dyk-symbol" style={{ animationDelay: animate ? `${start * REVEAL_MS}ms` : undefined }}>
                  <span className="dyk-upright">{symbol}</span>
                </span>
              </span>
            );
          })}
        </span>
      ) : null}
      {hasSymbols && template === "number" ? (
        <span className="dyk-count" aria-hidden>
          {animate ? shown : count}
        </span>
      ) : null}
    </div>
  );
}
