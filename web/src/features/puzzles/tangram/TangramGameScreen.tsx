/**
 * One Tangram level — web port of mobile `TangramGameScreen.kt`: drag the seven pieces from the tray into the
 * silhouette, tap to select, double-tap / Rotate to turn, Flip to mirror, a four-step hint ladder, and the celebration.
 * Rules live in ./engine and the board maths in ./boardLayout; this screen draws (SVG) and handles input.
 *
 * Input: pointer events (mouse, touch, pen) with pointer capture; keyboard per `TangramStrings.keyboardHelp`
 * (1–7 pick a piece, arrows move it, Enter drops it, Delete sends it back, R rotate, F flip, H hint, Esc cancels).
 */
import { useCallback, useEffect, useId, useLayoutEffect, useMemo, useRef, useState, type CSSProperties, type PointerEvent as ReactPointerEvent, type RefObject } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { KidPaths } from "../../../kid/paths";
import { reportCompletion, TamixaGames, type RewardOutcome } from "../../../kid/rewards";
import { useStore } from "../../../kid/storage";
import { ScreenHeader, ProgressBar } from "../../../kid/ui";
import { Icons } from "../../../kid/icons";
import { useReducedMotion } from "../../../kid/useReducedMotion";
import { useGoBack } from "../shared/hooks";
import { AnimatedStars, ControlButton, Mascot, MascotBubble, PuzzleOverlay, RewardPanel, StarShape, STAR_GOLD } from "../shared/PuzzleUi";
import { PzIcons } from "../shared/pzIcons";
import { playTone } from "../shared/tones";
import { computeDisplays, createBoardLayout, hitTest, LIFT_SCALE, toModel, toScreen, type BoardLayout, type PieceDisplay } from "./boardLayout";
import { DIFFICULTY_GRADIENT, pointsAttr, shade, TANGRAM_PIECE_COLORS } from "./colors";
import { drop, flip, hint as nextHint, hintStepsLeft, newGame, placedCount, reset, rotate, select, type TangramGameState } from "./engine";
import type { Vec2 } from "./geometry";
import { PieceTypes, TangramLevels, type TangramLevel } from "./model";
import { decodeTangramProgress, recordTangramCompletion, tangramProgressStore, totalStars } from "./progress";
import { TangramStrings as S } from "./strings";
import { TangramThumbnail } from "./TangramThumbnail";
import "./tangram.css";

const BOARD_PADDING = 22;
const MAX_UNIT = 70;
/** Movement before a press becomes a drag (≈ Compose touch slop). */
const TOUCH_SLOP = 8;
const DOUBLE_TAP_MS = 320;

function useElementSize<T extends HTMLElement>(): [RefObject<T>, { width: number; height: number }] {
  const ref = useRef<T>(null);
  const [size, setSize] = useState({ width: 0, height: 0 });
  useLayoutEffect(() => {
    const el = ref.current;
    if (!el) return;
    const update = () => setSize((old) => (old.width === el.clientWidth && old.height === el.clientHeight ? old : { width: el.clientWidth, height: el.clientHeight }));
    update();
    const ro = new ResizeObserver(update);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);
  return [ref, size];
}

export default function TangramGameScreen() {
  const { level: param } = useParams();
  const level = TangramLevels.byNumber(Number(param)) ?? TangramLevels.all[0];
  // Keyed by level so "Next level" starts with fresh state.
  return <TangramGame key={level.number} level={level} />;
}

function TangramGame({ level }: { level: TangramLevel }) {
  const navigate = useNavigate();
  const goBack = useGoBack(KidPaths.tangram);
  const showLevels = useCallback(() => navigate(KidPaths.tangram, { replace: true }), [navigate]);

  const [game, setGame] = useState<TangramGameState>(() => newGame(level));
  const [round, setRound] = useState(0);
  const [showCompletion, setShowCompletion] = useState(false);
  const [earnedStars, setEarnedStars] = useState(0);
  const [rewardOutcome, setRewardOutcome] = useState<RewardOutcome | null>(null);
  const [message, setMessage] = useState<{ text: string; id: number } | null>(null);
  const messageSerial = useRef(0);
  const say = useCallback((text: string) => {
    messageSerial.current += 1;
    setMessage({ text, id: messageSerial.current });
  }, []);
  useEffect(() => {
    if (!message) return;
    const t = setTimeout(() => setMessage((m) => (m?.id === message.id ? null : m)), 1_600);
    return () => clearTimeout(t);
  }, [message]);

  const progress = decodeTangramProgress(useStore(tangramProgressStore));

  // ---- completion: record locally, report to the shared reward service, then celebrate ----
  const gameRef = useRef(game);
  gameRef.current = game;
  const reportedRound = useRef<number | null>(null);
  useEffect(() => {
    if (!game.solved) return;
    if (reportedRound.current !== round) {
      reportedRound.current = round;
      const g = gameRef.current;
      const stars = recordTangramCompletion(level.number, g.moves, g.hintStepsUsed);
      setEarnedStars(stars);
      setRewardOutcome(null);
      // The shared reward service decides what this completion earns (first time / new best only).
      void reportCompletion(TamixaGames.TANGRAM, `level-${level.number}`, Math.max(1, stars)).then(setRewardOutcome);
    }
    const t = setTimeout(() => setShowCompletion(true), 550);
    return () => clearTimeout(t);
  }, [game.solved, round, level.number]);

  // "Try another spot" when a drop bounces.
  const lastSerial = useRef(game.eventSerial);
  useEffect(() => {
    if (game.eventSerial === lastSerial.current) return;
    lastSerial.current = game.eventSerial;
    if (game.lastEvent?.kind === "bounced") say(S.tryAnotherSpot());
  }, [game.eventSerial, game.lastEvent, say]);

  const h = game.hint;
  const hintText = !h ? null : h.slotIndex === null ? S.hintBlocker() : h.step === 1 ? S.hintPiece() : h.step === 2 ? S.hintSpot() : S.hintDirection();
  const banner = hintText ?? message?.text ?? null;

  const selected = game.selectedId !== null && !game.pieces[game.selectedId].locked ? game.pieces[game.selectedId] : null;
  const onRotate = useCallback(() => setGame((g) => (g.selectedId !== null ? rotate(g, g.selectedId) : g)), []);
  const onFlip = useCallback(() => setGame((g) => (g.selectedId !== null ? flip(g, g.selectedId) : g)), []);
  const onHint = useCallback(() => {
    if (hintStepsLeft(gameRef.current) <= 0) say(S.noHintsLeft());
    setGame((g) => nextHint(g));
  }, [say]);
  const onReset = useCallback(() => setGame((g) => reset(g)), []);

  const [screenRef, screenSize] = useElementSize<HTMLDivElement>();
  // Tablets / desktop: the mascot and progress sit beside the board; phones stack them compactly.
  const wide = screenSize.width >= 600;

  return (
    <div ref={screenRef} className="pz-screen tg-game">
      <ScreenHeader title={S.level(level.number)} onBack={goBack} />
      <p className="pz-subtitle">
        <span>{S.title()}</span>
        <span className="pz-diff-chip" style={{ background: `linear-gradient(90deg, ${DIFFICULTY_GRADIENT[level.difficulty][0]}, ${DIFFICULTY_GRADIENT[level.difficulty][1]})` }}>
          {S.difficulty(level.difficulty)}
        </span>
      </p>
      <div className="tg-body">
        {!wide ? (
          <>
            <MascotBubble title={S.thinkCreatively()} body={banner ?? S.gameInstruction()} highlightBody={banner !== null} mascotSize={56} live />
            <ProgressCard level={level} game={game} totalStars={totalStars(progress)} />
          </>
        ) : null}
        <div className="tg-main">
          <PlayArea level={level} game={game} setGame={setGame} onRotate={onRotate} onFlip={onFlip} onHint={onHint} disabled={showCompletion} />
          {wide ? (
            <div className="tg-side">
              <Mascot size={140} />
              <MascotBubble title={S.thinkCreatively()} body={banner ?? S.gameInstruction()} highlightBody={banner !== null} mascotSize={0} live />
              <ProgressCard level={level} game={game} totalStars={totalStars(progress)} />
            </div>
          ) : null}
        </div>
      </div>
      <div className="pz-controls">
        <ControlButton icon={<PzIcons.RotateRight />} label={S.rotate()} onClick={onRotate} disabled={selected === null || game.solved} />
        {/* Flipping only changes the parallelogram's shape, but every piece may be flipped. */}
        <ControlButton icon={<PzIcons.Flip />} label={S.flip()} onClick={onFlip} disabled={selected === null || game.solved} active={selected?.type === PieceTypes.Parallelogram} />
        <ControlButton icon={<Icons.Lightbulb />} label={S.hint()} onClick={onHint} primary disabled={game.solved} badge={String(hintStepsLeft(game))} />
        <ControlButton icon={<Icons.Refresh />} label={S.reset()} onClick={onReset} disabled={game.solved} />
      </div>

      {showCompletion ? (
        <PuzzleOverlay label={S.celebration(level.number)} confetti>
          <h2>{S.celebration(level.number)}</h2>
          <div className="tg-complete-art">
            <Mascot size={76} emoji="🥳" />
            <TangramThumbnail level={level} pieces size={130} />
          </div>
          <p className="k-muted" style={{ fontSize: 16 }}>
            {S.shapeName(level.shapeKey, level.number)}
          </p>
          <AnimatedStars earned={earnedStars} />
          <RewardPanel outcome={rewardOutcome} />
          {level.number < TangramLevels.count ? (
            <ControlButton className="pz-block" icon={<Icons.Play />} label={S.nextLevel()} primary onClick={() => navigate(`${KidPaths.tangram}/play/${level.number + 1}`, { replace: true })} />
          ) : null}
          <div className="pz-row">
            <ControlButton
              icon={<PzIcons.Replay />}
              label={S.replay()}
              onClick={() => {
                setShowCompletion(false);
                setRound((r) => r + 1);
                setGame(newGame(level));
              }}
            />
            <ControlButton icon={<PzIcons.GridView />} label={S.allLevels()} onClick={showLevels} />
          </div>
        </PuzzleOverlay>
      ) : null}
    </div>
  );
}

/** Shape name, placed-piece count with bar, and the child's total stars (mobile `ProgressCard`). */
function ProgressCard({ level, game, totalStars }: { level: TangramLevel; game: TangramGameState; totalStars: number }) {
  const placed = placedCount(game);
  return (
    <div className="k-card tg-progress">
      <div className="tg-progress-main">
        <div className="tg-progress-top">
          <span className="tg-progress-name">{S.shapeName(level.shapeKey, level.number)}</span>
          <span className="tg-progress-count">{S.piecesPlaced(placed, game.pieces.length)}</span>
        </div>
        <ProgressBar value={placed / game.pieces.length} label={S.piecesPlaced(placed, game.pieces.length)} />
      </div>
      <span className="tg-starchip" aria-label={`⭐ ${totalStars}`}>
        <StarShape size={20} />
        {totalStars}
      </span>
    </div>
  );
}

interface DragState {
  pointerId: number;
  pieceId: number;
  down: Vec2;
  grab: Vec2;
  dragging: boolean;
}

/** The board, tray and pieces (SVG) with pointer + keyboard input — mobile `PlayArea`. */
function PlayArea({
  level,
  game,
  setGame,
  onRotate,
  onFlip,
  onHint,
  disabled,
}: {
  level: TangramLevel;
  game: TangramGameState;
  setGame: (update: (g: TangramGameState) => TangramGameState) => void;
  onRotate: () => void;
  onFlip: () => void;
  onHint: () => void;
  disabled: boolean;
}) {
  const uid = useId().replace(/:/g, "");
  const reduced = useReducedMotion();
  const [wrapRef, size] = useElementSize<HTMLDivElement>();
  const svgRef = useRef<SVGSVGElement>(null);
  const layout: BoardLayout | null = useMemo(
    () => (size.width > 0 && size.height > 0 ? createBoardLayout(level, size.width, size.height, BOARD_PADDING, MAX_UNIT) : null),
    [level, size.width, size.height],
  );

  // Dragged (pointer) or keyboard-moved piece shown lifted at dragPos.
  const [dragId, setDragId] = useState<number | null>(null);
  const [dragPos, setDragPos] = useState<Vec2 | null>(null);
  const [kbMoving, setKbMoving] = useState(false);
  const drag = useRef<DragState | null>(null);
  const lastTap = useRef<{ id: number; at: number } | null>(null);

  const displays = useMemo(() => (layout ? computeDisplays(layout, game.pieces, dragId, dragPos) : []), [layout, game.pieces, dragId, dragPos]);
  const displaysRef = useRef(displays);
  displaysRef.current = displays;

  // Little "bling" when a piece lands on its correct spot.
  const [sparkle, setSparkle] = useState<{ at: Vec2; id: number } | null>(null);
  const lastSerial = useRef(game.eventSerial);
  useEffect(() => {
    if (game.eventSerial === lastSerial.current) return;
    lastSerial.current = game.eventSerial;
    const e = game.lastEvent;
    if (e?.kind !== "placed" || !e.exact || !layout) return;
    playTone("chime");
    const c = game.pieces[e.pieceId].center;
    if (c) setSparkle({ at: toScreen(layout, c), id: game.eventSerial });
  }, [game.eventSerial, game.lastEvent, game.pieces, layout]);
  useEffect(() => {
    if (!sparkle) return;
    const t = setTimeout(() => setSparkle((s) => (s?.id === sparkle.id ? null : s)), 650);
    return () => clearTimeout(t);
  }, [sparkle]);

  const cancelMove = useCallback(() => {
    drag.current = null;
    setDragId(null);
    setDragPos(null);
    setKbMoving(false);
  }, []);
  useEffect(() => {
    if (game.solved || disabled) cancelMove();
  }, [game.solved, disabled, cancelMove]);

  const dropAt = useCallback(
    (pieceId: number, at: Vec2) => {
      if (!layout) return;
      const target = at.y < layout.trayTop ? toModel(layout, at) : null;
      setGame((g) => drop(g, pieceId, target));
    },
    [layout, setGame],
  );

  // ---- pointer input ----
  const localPoint = (e: ReactPointerEvent): Vec2 => {
    const r = svgRef.current?.getBoundingClientRect();
    return { x: e.clientX - (r?.left ?? 0), y: e.clientY - (r?.top ?? 0) };
  };
  const onPointerDown = (e: ReactPointerEvent<SVGSVGElement>) => {
    if (!layout || game.solved || disabled || drag.current) return;
    if (e.pointerType === "mouse" && e.button !== 0) return;
    if (kbMoving) cancelMove();
    const p = localPoint(e);
    const hit = hitTest(displaysRef.current, p, layout.unit);
    if (hit === null) {
      setGame((g) => select(g, null));
      return;
    }
    const d = displaysRef.current[hit];
    // Keep the grabbed point under the finger as the piece grows to full size.
    const k = (layout.unit * LIFT_SCALE) / d.unitPx;
    drag.current = { pointerId: e.pointerId, pieceId: hit, down: p, grab: { x: (d.center.x - p.x) * k, y: (d.center.y - p.y) * k }, dragging: false };
    e.currentTarget.setPointerCapture(e.pointerId);
  };
  const onPointerMove = (e: ReactPointerEvent<SVGSVGElement>) => {
    const s = drag.current;
    if (!s || s.pointerId !== e.pointerId) return;
    const p = localPoint(e);
    if (!s.dragging && Math.hypot(p.x - s.down.x, p.y - s.down.y) > TOUCH_SLOP) {
      s.dragging = true;
      setDragId(s.pieceId);
      setGame((g) => select(g, s.pieceId));
    }
    if (s.dragging) setDragPos({ x: p.x + s.grab.x, y: p.y + s.grab.y });
  };
  const onPointerUp = (e: ReactPointerEvent<SVGSVGElement>) => {
    const s = drag.current;
    if (!s || s.pointerId !== e.pointerId) return;
    drag.current = null;
    const p = localPoint(e);
    if (s.dragging) {
      dropAt(s.pieceId, { x: p.x + s.grab.x, y: p.y + s.grab.y });
      setDragId(null);
      setDragPos(null);
    } else {
      const prev = lastTap.current;
      const now = e.timeStamp;
      const isDouble = prev !== null && prev.id === s.pieceId && now - prev.at < DOUBLE_TAP_MS;
      setGame((g) => (isDouble ? rotate(g, s.pieceId) : select(g, s.pieceId)));
      lastTap.current = isDouble ? null : { id: s.pieceId, at: now };
    }
  };
  const onPointerCancel = (e: ReactPointerEvent<SVGSVGElement>) => {
    if (drag.current?.pointerId !== e.pointerId) return;
    cancelMove();
  };

  // ---- keyboard input (whole screen, like mobile's onPreviewKeyEvent) ----
  const stateRef = useRef({ game, layout, dragId, dragPos, kbMoving, disabled });
  stateRef.current = { game, layout, dragId, dragPos, kbMoving, disabled };
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.ctrlKey || e.metaKey || e.altKey) return;
      const t = e.target as HTMLElement | null;
      if (t && (t.tagName === "INPUT" || t.tagName === "TEXTAREA" || t.isContentEditable)) return;
      const st = stateRef.current;
      if (st.disabled || st.game.solved || !st.layout) return;
      const l = st.layout;
      const key = e.key.toLowerCase();
      if (key === "r") {
        onRotate();
      } else if (key === "f") {
        onFlip();
      } else if (key === "h") {
        onHint();
      } else if (/^[1-7]$/.test(key)) {
        const id = Number(key) - 1;
        const piece = st.game.pieces[id];
        if (piece.locked) return;
        const d = displaysRef.current[id];
        setGame((g) => select(g, id));
        setDragId(id);
        setDragPos(d ? d.center : null);
        setKbMoving(true);
      } else if (st.kbMoving && st.dragId !== null && st.dragPos && e.key.startsWith("Arrow")) {
        const step = e.shiftKey ? l.unit / 8 : l.unit / 2;
        const dx = e.key === "ArrowLeft" ? -step : e.key === "ArrowRight" ? step : 0;
        const dy = e.key === "ArrowUp" ? -step : e.key === "ArrowDown" ? step : 0;
        const pos = st.dragPos;
        setDragPos({ x: Math.min(l.widthPx, Math.max(0, pos.x + dx)), y: Math.min(l.heightPx, Math.max(0, pos.y + dy)) });
      } else if (st.kbMoving && st.dragId !== null && st.dragPos && e.key === "Enter") {
        dropAt(st.dragId, st.dragPos);
        cancelMove();
      } else if (st.kbMoving && st.dragId !== null && (e.key === "Delete" || e.key === "Backspace")) {
        const id = st.dragId;
        setGame((g) => drop(g, id, null));
        cancelMove();
      } else if (st.kbMoving && e.key === "Escape") {
        cancelMove();
      } else {
        return;
      }
      e.preventDefault();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onRotate, onFlip, onHint, setGame, dropAt, cancelMove]);

  const helpId = `${uid}-help`;
  const boardLabel = `${S.title()}. ${S.piecesPlaced(placedCount(game), game.pieces.length)}`;

  return (
    <div ref={wrapRef} className="tg-boardwrap">
      {layout ? (
        <svg
          ref={svgRef}
          className="tg-board"
          width={layout.widthPx}
          height={layout.heightPx}
          role="application"
          aria-label={boardLabel}
          aria-describedby={helpId}
          tabIndex={0}
          onPointerDown={onPointerDown}
          onPointerMove={onPointerMove}
          onPointerUp={onPointerUp}
          onPointerCancel={onPointerCancel}
          onLostPointerCapture={onPointerCancel}
        >
          <Defs uid={uid} level={level} layout={layout} />
          <BoardBackground layout={layout} />
          <Silhouette uid={uid} level={level} layout={layout} />
          <HintSlot game={game} layout={layout} />
          {[...displays]
            .sort((a, b) => order(a, game.selectedId) - order(b, game.selectedId))
            .map((d) => (
              <Piece key={d.piece.id} uid={uid} d={d} selected={d.piece.id === game.selectedId} hinted={game.hint?.pieceId === d.piece.id} still={reduced || d.lifted} />
            ))}
          <HintArrow game={game} layout={layout} displays={displays} />
        </svg>
      ) : null}
      {sparkle && layout ? <Sparkle key={sparkle.id} at={sparkle.at} unit={layout.unit} /> : null}
      <p id={helpId} className="k-sr-only">
        {S.gameInstruction()}. {S.keyboardHelp()}
      </p>
    </div>
  );
}

/** Draw order: lifted on top, then tray pieces, then the selected board piece. */
function order(d: PieceDisplay, selectedId: number | null): number {
  if (d.lifted) return 3;
  if (!d.piece.center) return 2;
  if (d.piece.id === selectedId) return 1;
  return 0;
}

function Defs({ uid, level, layout }: { uid: string; level: TangramLevel; layout: BoardLayout }) {
  return (
    <defs>
      {TANGRAM_PIECE_COLORS.map((c, i) => (
        <linearGradient key={i} id={`${uid}-g${i}`} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor={shade(c, 0.28)} />
          <stop offset="0.5" stopColor={c} />
          <stop offset="1" stopColor={shade(c, -0.12)} />
        </linearGradient>
      ))}
      <radialGradient id={`${uid}-shine`} cx="0.3" cy="0.3" r="0.6">
        <stop offset="0" stopColor="#fff" stopOpacity="0.35" />
        <stop offset="1" stopColor="#fff" stopOpacity="0" />
      </radialGradient>
      {/* Outline only outside the silhouette, so inner edges never give the solution away. */}
      <mask id={`${uid}-outside`} maskUnits="userSpaceOnUse" x="0" y="0" width={layout.widthPx} height={layout.heightPx}>
        <rect x="0" y="0" width={layout.widthPx} height={layout.heightPx} fill="#fff" />
        {level.slots.map((s, i) => (
          <polygon key={i} points={pointsAttr(s.polygon.map((v) => toScreen(layout, v)))} fill="#000" />
        ))}
      </mask>
    </defs>
  );
}

function GoldStar({ x, y, r, className }: { x: number; y: number; r: number; className?: string }) {
  const pts: Vec2[] = [];
  for (let i = 0; i < 10; i++) {
    const rr = i % 2 === 0 ? r : r * 0.45;
    const a = -Math.PI / 2 + (i * Math.PI) / 5;
    pts.push({ x: x + Math.cos(a) * rr, y: y + Math.sin(a) * rr });
  }
  return <polygon className={className} points={pointsAttr(pts)} fill={STAR_GOLD} stroke="#C48A2C" strokeWidth={r * 0.12} strokeLinejoin="round" />;
}

/** Board in the theme's card colours with twinkling corner stars, and the tray with a dashed inner line. */
function BoardBackground({ layout }: { layout: BoardLayout }) {
  const w = layout.widthPx;
  const bh = Math.max(0, layout.trayTop - 4);
  const sr = Math.max(4, w * 0.018);
  const t = layout.trayRect;
  const th = Math.max(0, t.bottom - t.top);
  return (
    <g aria-hidden>
      <rect x="1.5" y="1.5" width={Math.max(0, w - 3)} height={Math.max(0, bh - 3)} rx="17" fill="var(--k-card)" stroke="var(--k-card-border)" strokeWidth="3" />
      <GoldStar x={18} y={18} r={sr} className="tg-twinkle" />
      <GoldStar x={w - 18} y={18} r={sr * 0.8} className="tg-twinkle tg-twinkle--b" />
      <GoldStar x={18} y={bh - 18} r={sr * 0.7} className="tg-twinkle tg-twinkle--b" />
      <GoldStar x={w - 18} y={bh - 18} r={sr} className="tg-twinkle" />
      <rect x="1.5" y={t.top + 1.5} width={Math.max(0, w - 3)} height={Math.max(0, th - 3)} rx="15" fill="var(--k-panel)" stroke="var(--k-card-border)" strokeWidth="3" />
      <rect x="7" y={t.top + 7} width={Math.max(0, w - 14)} height={Math.max(0, th - 14)} rx="11" fill="none" stroke="var(--k-text-soft)" strokeOpacity="0.35" strokeWidth="1.5" strokeDasharray="7 5" />
    </g>
  );
}

/** Target silhouette: a soft fill and an outer outline, without the inner edges of the solution. */
function Silhouette({ uid, level, layout }: { uid: string; level: TangramLevel; layout: BoardLayout }) {
  const polys = level.slots.map((s) => pointsAttr(s.polygon.map((v) => toScreen(layout, v))));
  return (
    <g aria-hidden>
      <g mask={`url(#${uid}-outside)`} opacity="0.6">
        {polys.map((p, i) => (
          <polygon key={i} points={p} fill="none" stroke="var(--k-text)" strokeWidth="6" strokeLinejoin="round" />
        ))}
      </g>
      <g opacity="0.14">
        {polys.map((p, i) => (
          <polygon key={i} points={p} fill="var(--k-text)" stroke="var(--k-text)" strokeWidth="1.5" strokeLinejoin="round" />
        ))}
      </g>
    </g>
  );
}

function HintSlot({ game, layout }: { game: TangramGameState; layout: BoardLayout }) {
  const h = game.hint;
  if (!h || h.step < 2 || h.slotIndex === null) return null;
  const pts = pointsAttr(game.level.slots[h.slotIndex].polygon.map((v) => toScreen(layout, v)));
  return (
    <g className="tg-pulse" aria-hidden>
      <polygon points={pts} fill={STAR_GOLD} fillOpacity="0.3" />
      <polygon points={pts} fill="none" stroke={STAR_GOLD} strokeWidth="4" strokeLinejoin="round" strokeDasharray="8 5" />
    </g>
  );
}

function HintArrow({ game, layout, displays }: { game: TangramGameState; layout: BoardLayout; displays: readonly PieceDisplay[] }) {
  const h = game.hint;
  if (!h || h.step < 3 || h.slotIndex === null || !displays[h.pieceId]) return null;
  const from = displays[h.pieceId].center;
  const to = toScreen(layout, game.level.slots[h.slotIndex].pose.center);
  const dx = to.x - from.x;
  const dy = to.y - from.y;
  const len = Math.hypot(dx, dy);
  if (len < 20) return null;
  const ux = dx / len;
  const uy = dy / len;
  const start = { x: from.x + ux * 28, y: from.y + uy * 28 };
  const end = { x: to.x - ux * 18, y: to.y - uy * 18 };
  const nx = -uy;
  const ny = ux;
  const head = [
    { x: end.x + ux * 14, y: end.y + uy * 14 },
    { x: end.x - ux * 10 + nx * 14, y: end.y - uy * 10 + ny * 14 },
    { x: end.x - ux * 10 - nx * 14, y: end.y - uy * 10 - ny * 14 },
  ];
  return (
    <g className="tg-pulse" aria-hidden>
      <line x1={start.x} y1={start.y} x2={end.x} y2={end.y} stroke={STAR_GOLD} strokeWidth="6" strokeLinecap="round" strokeDasharray="9 6" />
      <polygon points={pointsAttr(head)} fill={STAR_GOLD} />
    </g>
  );
}

/**
 * One piece. The local polygon (puzzle units, centred) is placed with a CSS transform so moves, turns, flips and the
 * tray ↔ board size change animate like the mobile springs; strokes stay in screen pixels.
 */
function Piece({ uid, d, selected, hinted, still }: { uid: string; d: PieceDisplay; selected: boolean; hinted: boolean; still: boolean }) {
  const local = pointsAttr(d.piece.type.centeredVertices);
  const tf = (dx: number, dy: number) => `translate(${d.center.x + dx}px, ${d.center.y + dy}px) scale(${d.unitPx}, ${-d.unitPx}) rotate(${d.angleDeg}deg) scale(${d.flipX}, 1)`;
  const cls = `tg-piece ${still ? "tg-piece--still" : ""}`;
  const color = TANGRAM_PIECE_COLORS[d.piece.id % TANGRAM_PIECE_COLORS.length];
  const shadow = d.lifted ? { x: 7, y: 12 } : { x: 3, y: 5 };
  return (
    <g aria-hidden>
      <g className={cls} style={{ transform: tf(shadow.x, shadow.y) } as CSSProperties}>
        <polygon points={local} fill="#000" fillOpacity={d.lifted ? 0.4 : 0.25} />
      </g>
      <g className={cls} style={{ transform: tf(0, 0) } as CSSProperties}>
        <polygon points={local} fill={`url(#${uid}-g${d.piece.id % TANGRAM_PIECE_COLORS.length})`} />
        <polygon points={local} fill={`url(#${uid}-shine)`} />
        <polygon points={local} fill="none" stroke={shade(color, -0.3)} strokeOpacity="0.55" strokeWidth="2.5" strokeLinejoin="round" vectorEffect="non-scaling-stroke" />
        {selected || d.lifted ? (
          <>
            <polygon points={local} fill="none" stroke="#fff" strokeWidth="6" strokeLinejoin="round" vectorEffect="non-scaling-stroke" />
            <polygon points={local} fill="none" stroke={STAR_GOLD} strokeWidth="2.5" strokeLinejoin="round" vectorEffect="non-scaling-stroke" />
          </>
        ) : null}
        {hinted ? <polygon className="tg-pulse" points={local} fill="none" stroke={STAR_GOLD} strokeWidth="9" strokeLinejoin="round" vectorEffect="non-scaling-stroke" /> : null}
      </g>
    </g>
  );
}

/** Gold stars and white dots bursting outward (mobile `drawSparkle`). */
function Sparkle({ at, unit }: { at: Vec2; unit: number }) {
  return (
    <div className="tg-sparkle" style={{ left: at.x, top: at.y }} aria-hidden>
      {Array.from({ length: 8 }, (_, i) => (
        <span
          key={i}
          className={i % 2 === 0 ? undefined : "tg-dot"}
          style={{ "--a": `${(i / 8) * 360}deg`, "--r0": `${unit * 0.4}px`, "--r1": `${unit * 1.3}px`, "--s": `${unit * 0.29}px` } as CSSProperties}
        >
          {i % 2 === 0 ? <StarShape size={unit * 0.29} /> : null}
        </span>
      ))}
    </div>
  );
}
