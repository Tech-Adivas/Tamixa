import { useEffect, useLayoutEffect, useRef, useState, type PointerEvent as ReactPointerEvent } from "react";
import { Pause, Play } from "lucide-react";
import { useMotionPrefs } from "./MotionPrefsProvider";

export type CurvedCard = { id: string; image: string; title: string; position?: string };

/*
 * A row of tall cards bent like the inside of a cylinder.
 * Geometry is in "units": the row is 1440 units wide on desktop (640 on phones) and scaled to its box.
 * Each card's shape comes from its distance to the centre: centre cards are upright 170×280 rectangles,
 * edge cards grow wider and taller, with their outer edge taller than their inner edge.
 * The row drifts slowly right to left. It pauses while hovered, on the Pause button, when the page's
 * animations are paused, and for visitors who prefer reduced motion. Dragging moves it 1:1.
 * Each picture is locked to its card: it always fills the card the same way, whatever the card's shape.
 */
const PITCH = 196; // even spacing between card centres, before the outward push
const BASE_W = 170;
const BASE_H = 280;
const CORNER = 15;
const SPEED = 40; // units per second of automatic drift
// Every card lives in one fixed-size frame (large enough for the tallest, widest card on screen).
// The frame never changes size and is placed with a transform, so nothing is re-laid-out while dragging.
const BOX_W = 240;
const BOX_H = 430;
const MAX_Q = 1.2; // edges further out than this are off screen anyway

type Geometry = { k: number; centre: number; reach: number; bandH: number };

function measureGeometry(width: number): Geometry {
  const phone = width <= 820;
  const frame = phone ? 640 : 1440;
  // Scale to the box, but never grow cards past 115% so very wide screens show more cards instead.
  const k = phone ? width / frame : Math.min(width / frame, 1.15);
  const centre = width / k / 2;
  const reach = centre - 14;
  const bandH = phone ? 250 / k : 400;
  return { k, centre, reach, bandH };
}

/** Rounded quadrilateral with vertical sides at x0 and x1 and sloping top and bottom edges. */
function quadPath(x0: number, x1: number, top: [number, number], bottom: [number, number], r: number): string {
  const w = x1 - x0;
  const [tl, tr] = top;
  const [bl, br] = bottom;
  const st = (tr - tl) / w;
  const sb = (br - bl) / w;
  const f = (n: number) => n.toFixed(1);
  return [
    `M ${f(x0 + r)} ${f(tl + r * st)}`,
    `L ${f(x1 - r)} ${f(tr - r * st)}`,
    `Q ${f(x1)} ${f(tr)} ${f(x1)} ${f(tr + r)}`,
    `L ${f(x1)} ${f(br - r)}`,
    `Q ${f(x1)} ${f(br)} ${f(x1 - r)} ${f(br - r * sb)}`,
    `L ${f(x0 + r)} ${f(bl + r * sb)}`,
    `Q ${f(x0)} ${f(bl)} ${f(x0)} ${f(bl - r)}`,
    `L ${f(x0)} ${f(tl + r)}`,
    `Q ${f(x0)} ${f(tl)} ${f(x0 + r)} ${f(tl + r * st)}`,
    "Z",
  ].join(" ");
}

export function CurvedCarousel({ cards, label }: { cards: CurvedCard[]; label: string }) {
  const bandRef = useRef<HTMLDivElement>(null);
  const cardRefs = useRef<(HTMLLIElement | null)[]>([]);
  const [width, setWidth] = useState(0);
  const { reduced, paused: pagePaused } = useMotionPrefs();
  const [userPaused, setUserPaused] = useState(false);
  const [hovered, setHovered] = useState(false);
  const running = !reduced && !pagePaused && !userPaused && !hovered;

  const geo = measureGeometry(width || 1440);
  // Repeat the cards so the row stays full while it is dragged in either direction.
  const copies = Math.max(1, Math.ceil((2 * geo.centre + 2 * PITCH) / (cards.length * PITCH)));
  const items = Array.from({ length: copies }, (_, c) => cards.map((card) => ({ ...card, key: `${c}-${card.id}` }))).flat();
  const loop = items.length * PITCH;

  const drag = useRef({ scroll: 0, active: false, lastX: 0 });

  const layout = () => {
    if (!bandRef.current || !width) return;
    const { k, centre, reach, bandH } = geo;
    const { scroll } = drag.current;
    items.forEach((_, i) => {
      const el = cardRefs.current[i];
      if (!el) return;
      // Offset from the centre, wrapped into one loop length.
      let t = (((i * PITCH - scroll) % loop) + loop) % loop;
      if (t > loop / 2) t -= loop;
      const x = centre + t * (1 + 0.083 * (t / reach) ** 2);
      const d = Math.min(Math.abs(x - centre) / reach, MAX_Q);
      const w = BASE_W + 48 * d * d;
      const left = x - w / 2;
      const right = x + w / 2;
      const offscreen = right < -40 || left > 2 * centre + 40;
      el.style.visibility = offscreen ? "hidden" : "visible";
      if (offscreen) return;
      const hL = BASE_H + 92 * Math.min(Math.abs(left - centre) / reach, MAX_Q) ** 2.6;
      const hR = BASE_H + 92 * Math.min(Math.abs(right - centre) / reach, MAX_Q) ** 2.6;
      const yc = bandH / 2 + 6 - 12 * d * d;
      // Card outline inside its fixed frame, in pixels.
      const x0 = ((BOX_W - w) / 2) * k;
      const x1 = x0 + w * k;
      const mid = (BOX_H / 2) * k;
      el.style.transform = `translate3d(${((x - BOX_W / 2) * k).toFixed(2)}px, ${((yc - BOX_H / 2) * k).toFixed(2)}px, 0)`;
      el.style.clipPath = `path("${quadPath(x0, x1, [mid - (hL / 2) * k, mid - (hR / 2) * k], [mid + (hL / 2) * k, mid + (hR / 2) * k], CORNER * k)}")`;
      // Lock the picture to the card: scale it evenly so it always just covers the card's outline.
      el.style.setProperty("--img-scale", Math.max(w / BASE_W, Math.max(hL, hR) / BASE_H).toFixed(4));
      // Keep the name on the card's lower edge.
      const lift = mid - (Math.min(hL, hR) / 2) * k;
      el.style.setProperty("--card-shift", `translate3d(${(x0 + w * k * 0.1).toFixed(2)}px, ${(-lift).toFixed(2)}px, 0)`);
    });
  };

  // Track the band's width.
  useLayoutEffect(() => {
    const band = bandRef.current;
    if (!band) return;
    const read = () => setWidth(band.clientWidth);
    read();
    window.addEventListener("resize", read);
    return () => window.removeEventListener("resize", read);
  }, []);

  // Draw whenever the size changes.
  useLayoutEffect(layout);

  // Automatic drift, only while running and while the row is on screen.
  useEffect(() => {
    if (!width || !running || typeof requestAnimationFrame === "undefined") return;
    let frame = 0;
    let last = performance.now();
    let visible = true;
    const band = bandRef.current;
    const io =
      typeof IntersectionObserver !== "undefined" && band
        ? new IntersectionObserver(([e]) => {
            visible = e.isIntersecting;
          })
        : null;
    if (io && band) io.observe(band);
    const tick = (now: number) => {
      const dt = Math.min((now - last) / 1000, 0.1);
      last = now;
      if (!drag.current.active) drag.current.scroll += SPEED * dt;
      if (visible) layout();
      frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => {
      cancelAnimationFrame(frame);
      io?.disconnect();
    };
    // layout reads the latest geometry through closure each render
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [width, running, items.length]);

  const onPointerDown = (e: ReactPointerEvent<HTMLDivElement>) => {
    drag.current.active = true;
    drag.current.lastX = e.clientX;
    e.currentTarget.setPointerCapture(e.pointerId);
  };
  const onPointerMove = (e: ReactPointerEvent<HTMLDivElement>) => {
    const s = drag.current;
    if (!s.active) return;
    s.scroll -= (e.clientX - s.lastX) / geo.k;
    s.lastX = e.clientX;
    layout();
  };
  const endDrag = (e: ReactPointerEvent<HTMLDivElement>) => {
    drag.current.active = false;
    if (e.currentTarget.hasPointerCapture(e.pointerId)) e.currentTarget.releasePointerCapture(e.pointerId);
  };

  const imgBox = {
    width: `${(BASE_W * geo.k).toFixed(2)}px`,
    height: `${(BASE_H * geo.k).toFixed(2)}px`,
    left: `${(((BOX_W - BASE_W) / 2) * geo.k).toFixed(2)}px`,
    top: `${(((BOX_H - BASE_H) / 2) * geo.k).toFixed(2)}px`,
  };

  return (
    <div className="tx-curve">
      <div
        ref={bandRef}
        className="tx-curve-band"
        style={{ height: `${(geo.bandH * geo.k).toFixed(0)}px` }}
        onPointerDown={onPointerDown}
        onPointerMove={onPointerMove}
        onPointerUp={endDrag}
        onPointerCancel={endDrag}
        onPointerEnter={(e) => e.pointerType === "mouse" && setHovered(true)}
        onPointerLeave={() => setHovered(false)}
      >
        <ul className="tx-curve-list" aria-label={label}>
          {items.map((card, i) => (
            <li
              key={card.key}
              ref={(el) => {
                cardRefs.current[i] = el;
              }}
              className="tx-curve-card"
              style={{ width: `${(BOX_W * geo.k).toFixed(2)}px`, height: `${(BOX_H * geo.k).toFixed(2)}px` }}
              aria-hidden={i >= cards.length ? true : undefined}
            >
              <img
                src={card.image}
                alt=""
                draggable={false}
                loading={i < 6 ? "eager" : "lazy"}
                decoding="async"
                style={{ ...imgBox, ...(card.position ? { objectPosition: card.position } : null) }}
              />
              <span className="tx-curve-label" style={{ width: `${(BASE_W * 0.8 * geo.k).toFixed(0)}px` }}>
                {card.title}
              </span>
            </li>
          ))}
        </ul>
      </div>
      {!reduced && (
        <button type="button" className="tx-curve-toggle" onClick={() => setUserPaused((v) => !v)} aria-pressed={userPaused}>
          {userPaused ? <Play size={16} aria-hidden /> : <Pause size={16} aria-hidden />}
          {userPaused ? "Play cards" : "Pause cards"}
        </button>
      )}
    </div>
  );
}
