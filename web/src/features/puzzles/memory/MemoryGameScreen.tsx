/**
 * One Memory Match level — web port of mobile `MemoryGameScreen.kt`: preview, play, hints, pause menu, restart
 * confirmation and the celebration when every pair is found. Rules live in ./engine; this screen only drives timers,
 * sounds and messages.
 */
import { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState, type RefObject } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { KidPaths } from "../../../kid/paths";
import { reportCompletion, TamixaGames, type RewardOutcome } from "../../../kid/rewards";
import { useStore } from "../../../kid/storage";
import { Modal, PrimaryButton, ProgressBar, ScreenHeader } from "../../../kid/ui";
import { Icons } from "../../../kid/icons";
import { useGoBack } from "../shared/hooks";
import { AnimatedStars, ControlButton, Mascot, Pill, PuzzleOverlay, PzStarRow, RewardPanel, StatChip } from "../shared/PuzzleUi";
import { PzIcons } from "../shared/pzIcons";
import { playTone, type Tone } from "../shared/tones";
import { faceTint } from "./colors";
import {
  calculateStars,
  clockRunning,
  endHint,
  endPreview,
  flipCard,
  generateLevel,
  HINT_SHOW_MS,
  isCompleted,
  isHinted,
  isMismatched,
  isShowingFace,
  MISMATCH_SHOW_MS,
  pauseGame,
  resolveMismatch,
  restartLevel,
  resumeGame,
  showHint,
  tick,
  totalPairs,
  type MemoryGameState,
} from "./engine";
import { fitMemoryBoard } from "./boardLayout";
import { MemoryLevels, type MemoryLevel } from "./levels";
import { MemoryCardView } from "./MemoryCardView";
import { decodeMemoryProgress, memoryProgressStore, recordMemoryCompletion, setMemorySoundOn } from "./progress";
import { MemoryMatchStrings as S } from "./strings";
import "./memory.css";

const CARD_GAP = 8;
/** Smallest comfortable touch target for small fingers. */
const MIN_CARD = 58;
const MAX_CARD = 150;
const CLOCK_TICK_MS = 1_000;
const PREVIEW_TICK_MS = 100;

const levelPath = (n: number): string => `${KidPaths.memoryMatch}/play/${n}`;

/** A short message under the stats; [id] makes repeated texts restart their timer. */
interface Banner {
  text: string;
  id: number;
  durationMs: number;
}

function formatClock(ms: number): string {
  const total = Math.max(0, Math.floor(ms / 1000));
  const m = Math.floor(total / 60);
  const s = total % 60;
  return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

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

export default function MemoryGameScreen() {
  const { level: param } = useParams();
  const level = MemoryLevels.byNumber(Number(param)) ?? MemoryLevels.all[0];
  // Keyed by level so "Continue" to the next level starts with fresh state.
  return <MemoryGame key={level.number} level={level} />;
}

function MemoryGame({ level }: { level: MemoryLevel }) {
  const navigate = useNavigate();
  const goBack = useGoBack(KidPaths.memoryMatch);
  const showLevels = useCallback(() => navigate(KidPaths.memoryMatch, { replace: true }), [navigate]);
  const openLevel = useCallback((n: number) => navigate(levelPath(n), { replace: true }), [navigate]);

  const [game, setGame] = useState<MemoryGameState>(() => generateLevel(level));
  const soundOn = decodeMemoryProgress(useStore(memoryProgressStore)).soundOn;
  const soundRef = useRef(soundOn);
  soundRef.current = soundOn;
  const play = useCallback((tone: Tone) => {
    if (soundRef.current) playTone(tone);
  }, []);

  const [showCompletion, setShowCompletion] = useState(false);
  const [earnedStars, setEarnedStars] = useState(1);
  const [rewardOutcome, setRewardOutcome] = useState<RewardOutcome | null>(null);
  const [showRestartConfirm, setShowRestartConfirm] = useState(false);
  const [banner, setBanner] = useState<Banner | null>(null);
  const bannerSerial = useRef(0);
  const showBanner = useCallback((text: string, durationMs = 1_600) => {
    bannerSerial.current += 1;
    setBanner({ text, id: bannerSerial.current, durationMs });
  }, []);

  // ---- preview countdown (pauses with the game; a restart starts a fresh one) ----
  const [preview, setPreview] = useState({ round: game.round, left: level.previewMs });
  const previewLeft = preview.round === game.round ? preview.left : level.previewMs;
  const inPreview = game.phase.kind === "preview";
  useEffect(() => {
    if (!inPreview || game.paused) return;
    const round = game.round;
    const id = setInterval(() => {
      setPreview((p) => ({ round, left: Math.max(0, (p.round === round ? p.left : level.previewMs) - PREVIEW_TICK_MS) }));
    }, PREVIEW_TICK_MS);
    return () => clearInterval(id);
  }, [inPreview, game.paused, game.round, level.previewMs]);
  useEffect(() => {
    if (!inPreview || game.paused || preview.round !== game.round || preview.left > 0) return;
    setGame((g) => endPreview(g, g.token));
    showBanner(S.letsPlay(), 1_200);
  }, [inPreview, game.paused, game.round, preview, showBanner]);

  // ---- two different pictures turn back after a short look; pausing holds them ----
  const mismatchShowing = game.phase.kind === "mismatch";
  useEffect(() => {
    if (!mismatchShowing || game.paused) return;
    const token = game.token;
    const t = setTimeout(() => setGame((g) => resolveMismatch(g, token)), MISMATCH_SHOW_MS);
    return () => clearTimeout(t);
  }, [game.token, mismatchShowing, game.paused]);

  const hintShowing = game.phase.kind === "hinting";
  useEffect(() => {
    if (!hintShowing || game.paused) return;
    const token = game.token;
    const t = setTimeout(() => setGame((g) => endHint(g, token)), HINT_SHOW_MS);
    return () => clearTimeout(t);
  }, [game.token, hintShowing, game.paused]);

  const running = clockRunning(game);
  useEffect(() => {
    if (!running) return;
    const id = setInterval(() => setGame((g) => tick(g, CLOCK_TICK_MS)), CLOCK_TICK_MS);
    return () => clearInterval(id);
  }, [running, game.round]);

  // ---- sounds and friendly messages; a mismatch never plays a "wrong" sound ----
  const lastSerial = useRef(game.eventSerial);
  useEffect(() => {
    if (game.eventSerial === lastSerial.current) return;
    lastSerial.current = game.eventSerial;
    const e = game.lastEvent;
    if (!e) return;
    switch (e.kind) {
      case "flipped":
        play("flip");
        break;
      case "matched":
        play("match");
        showBanner(S.praise(game.matchedPairs));
        break;
      case "mismatched":
        play("flip");
        showBanner(S.encouragement(game.moves));
        break;
      case "hintShown":
        showBanner(S.hintLook(), HINT_SHOW_MS);
        break;
      case "completed":
        play("complete");
        break;
    }
  }, [game.eventSerial, game.lastEvent, game.matchedPairs, game.moves, play, showBanner]);

  useEffect(() => {
    if (!banner) return;
    const t = setTimeout(() => setBanner((b) => (b?.id === banner.id ? null : b)), banner.durationMs);
    return () => clearTimeout(t);
  }, [banner]);

  // ---- completion: record locally, report to the shared reward service, then celebrate ----
  const completed = isCompleted(game);
  const reportedRound = useRef<number | null>(null);
  const gameRef = useRef(game);
  gameRef.current = game;
  useEffect(() => {
    if (!completed) return;
    const g = gameRef.current;
    if (reportedRound.current !== g.round) {
      reportedRound.current = g.round;
      const stars = recordMemoryCompletion(level, g.moves, g.elapsedMs);
      setEarnedStars(stars);
      setRewardOutcome(null);
      // The shared reward service decides what this completion earns (first time / new best only).
      void reportCompletion(TamixaGames.MEMORY_MATCH, `level-${level.number}`, stars).then(setRewardOutcome);
    }
    const t = setTimeout(() => setShowCompletion(true), 900);
    return () => clearTimeout(t);
  }, [completed, game.round, level]);

  // ---- actions ----
  const onRestart = useCallback(() => {
    setShowRestartConfirm(false);
    setShowCompletion(false);
    setBanner(null);
    setGame((g) => restartLevel(g));
  }, []);
  const requestRestart = useCallback(() => {
    play("tap");
    // Nothing to lose yet → restart straight away; otherwise ask first.
    if (game.moves === 0 || isCompleted(game)) onRestart();
    else setShowRestartConfirm(true);
  }, [game, onRestart, play]);
  const onHint = useCallback(() => {
    play("tap");
    if (game.hintsLeft <= 0) showBanner(S.noHintsLeft());
    else setGame((g) => showHint(g));
  }, [game.hintsLeft, play, showBanner]);
  const toggleSound = useCallback(() => {
    const turnOn = !soundRef.current;
    if (turnOn) playTone("tap");
    setMemorySoundOn(turnOn);
  }, []);
  const onPause = useCallback(() => {
    play("tap");
    setGame((g) => pauseGame(g));
  }, [play]);
  const onResume = useCallback(() => {
    play("tap");
    setGame((g) => resumeGame(g));
  }, [play]);

  // Escape works like the mobile system back: opens the pause menu (no accidental exits); from the menu it resumes.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== "Escape") return;
      e.preventDefault();
      if (showCompletion) showLevels();
      else if (showRestartConfirm) setShowRestartConfirm(false);
      else if (game.paused) onResume();
      else if (completed) showLevels();
      else onPause();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [showCompletion, showRestartConfirm, game.paused, completed, showLevels, onResume, onPause]);

  const bannerText = inPreview ? (previewLeft <= 1_000 ? S.ready() : `${S.rememberPictures()}  ${Math.ceil(previewLeft / 1000)}`) : (banner?.text ?? null);
  const hasNext = level.number < MemoryLevels.count;

  return (
    <div className="pz-screen mm-game">
      <ScreenHeader
        title={S.level(level.number)}
        onBack={goBack}
        trailing={
          <button type="button" className="k-iconbtn" aria-label={S.pause()} onClick={onPause} disabled={game.paused || completed}>
            <Icons.Pause />
          </button>
        }
      />
      <p className="pz-subtitle" style={{ whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis", display: "block" }}>
        {S.findPairs(level.pairs)} · {S.theme(level.theme)}
      </p>
      <StatsRow game={game} />
      <div className="mm-banner" aria-live="polite">
        {bannerText ? <span key={inPreview ? "preview" : banner?.id}>{bannerText}</span> : null}
      </div>
      <Board game={game} onCardTap={(id) => setGame((g) => flipCard(g, id))} />
      <div className="pz-controls">
        <ControlButton icon={<Icons.Refresh />} label={S.restart()} onClick={requestRestart} disabled={game.paused || inPreview} />
        {/* Off while comparing, during preview / hint, when paused and once every pair is found. */}
        <ControlButton icon={<Icons.Lightbulb />} label={S.hint()} onClick={onHint} primary disabled={game.paused || game.phase.kind !== "playing"} badge={String(game.hintsLeft)} />
        <ControlButton icon={soundOn ? <Icons.Volume /> : <PzIcons.VolumeOff />} label={soundOn ? S.soundOn() : S.soundOff()} onClick={toggleSound} active={soundOn} />
      </div>

      {game.paused ? (
        <PuzzleOverlay label={S.paused()}>
          <Mascot size={72} />
          <h2>{S.paused()}</h2>
          <ControlButton className="pz-block" icon={<Icons.Play />} label={S.resume()} onClick={onResume} primary />
          <ControlButton className="pz-block" icon={<Icons.Refresh />} label={S.restartLevel()} onClick={requestRestart} />
          <ControlButton
            className="pz-block"
            icon={<PzIcons.GridView />}
            label={S.returnToLevels()}
            onClick={() => {
              play("tap");
              showLevels();
            }}
          />
          <ControlButton className="pz-block" icon={soundOn ? <Icons.Volume /> : <PzIcons.VolumeOff />} label={S.soundSetting(soundOn)} onClick={toggleSound} active={soundOn} />
        </PuzzleOverlay>
      ) : null}

      {showCompletion ? (
        <PuzzleOverlay label={S.amazing()} confetti>
          <Mascot size={84} emoji="🥳" className="mm-bounce" />
          <h2>{S.amazing()}</h2>
          <p className="k-muted" style={{ fontSize: 16 }}>
            {hasNext ? S.matchedAll() : S.champion()}
          </p>
          <Pill strong>{S.level(level.number)}</Pill>
          <AnimatedStars earned={earnedStars} />
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap", justifyContent: "center" }}>
            <StatChip icon={<PzIcons.TouchApp />} text={`${S.moves()}: ${game.moves}`} />
            <StatChip icon={<PzIcons.Timer />} text={`${S.time()}: ${formatClock(game.elapsedMs)}`} />
          </div>
          <RewardPanel outcome={rewardOutcome} />
          <ControlButton
            className="pz-block"
            icon={<Icons.Play />}
            label={hasNext ? S.continueNext() : S.allLevels()}
            primary
            onClick={() => {
              play("tap");
              if (hasNext) openLevel(level.number + 1);
              else showLevels();
            }}
          />
          <div className="pz-row">
            <ControlButton
              icon={<PzIcons.Replay />}
              label={S.replay()}
              onClick={() => {
                play("tap");
                onRestart();
              }}
            />
            {hasNext ? (
              <ControlButton
                icon={<PzIcons.GridView />}
                label={S.allLevels()}
                onClick={() => {
                  play("tap");
                  showLevels();
                }}
              />
            ) : null}
          </div>
        </PuzzleOverlay>
      ) : null}

      <Modal open={showRestartConfirm} onClose={() => setShowRestartConfirm(false)} label={S.restartConfirmTitle()}>
        <h2 style={{ fontSize: 20, fontWeight: 800, margin: 0 }}>{S.restartConfirmTitle()}</h2>
        <p className="k-muted" style={{ marginTop: 8 }}>
          {S.restartConfirmBody()}
        </p>
        <div className="mm-confirm-actions">
          <PrimaryButton variant="secondary" small onClick={() => setShowRestartConfirm(false)}>
            {S.keepPlaying()}
          </PrimaryButton>
          <PrimaryButton small onClick={onRestart}>
            {S.yesRestart()}
          </PrimaryButton>
        </div>
      </Modal>
    </div>
  );
}

function StatsRow({ game }: { game: MemoryGameState }) {
  const pairs = totalPairs(game);
  return (
    <div style={{ paddingTop: 8 }}>
      <ProgressBar value={pairs === 0 ? 0 : game.matchedPairs / pairs} label={S.pairsStat(game.matchedPairs, pairs)} />
      <div className="mm-stats">
        <StatChip icon={<PzIcons.Cards />} text={S.pairsStat(game.matchedPairs, pairs)} />
        <StatChip icon={<PzIcons.TouchApp />} text={S.movesStat(game.moves)} />
        <StatChip icon={<PzIcons.Timer />} text={formatClock(game.elapsedMs)} />
        {/* Star outlook for the current number of moves (never below one). */}
        <PzStarRow earned={calculateStars(game.level, game.moves)} />
      </div>
    </div>
  );
}

/** The card grid, sized by fitMemoryBoard; large levels scroll instead of shrinking cards. */
function Board({ game, onCardTap }: { game: MemoryGameState; onCardTap: (id: number) => void }) {
  const [ref, size] = useElementSize<HTMLDivElement>();
  const tint = useMemo(() => faceTint(game.level.theme), [game.level.theme]);
  const fit = useMemo(
    () => (size.width > 0 && size.height > 0 ? fitMemoryBoard(game.level.cardCount, game.level.rows, game.level.columns, size.width, size.height - 8, CARD_GAP, MIN_CARD, MAX_CARD) : null),
    [game.level, size.width, size.height],
  );
  return (
    <div ref={ref} className={`mm-board ${fit?.scrolls ? "mm-board--scroll" : ""}`}>
      {fit ? (
        <div className="mm-grid" style={{ gridTemplateColumns: `repeat(${fit.columns}, ${fit.cardSize}px)` }}>
          {game.cards.map((card) => {
            const face = isShowingFace(game, card);
            return (
              <MemoryCardView
                // Keyed by round so a restart resets every card's animation state.
                key={`${game.round}-${card.id}`}
                glyph={card.picture.glyph}
                tint={tint}
                size={fit.cardSize}
                showFace={face}
                matched={card.isMatched}
                hinted={isHinted(game, card.id)}
                mismatched={isMismatched(game, card.id)}
                label={S.cardDescription(card.id + 1, face ? card.picture.glyph : null, card.isMatched)}
                onClick={() => onCardTap(card.id)}
              />
            );
          })}
        </div>
      ) : null}
    </div>
  );
}
