/**
 * One Word Detective puzzle in one language — port of mobile `WordDetectiveGameScreen.kt`: find the words, see each
 * picture, hear it, learn about it. Route params: /word-detective/play/:lang/:mode/:category/:level.
 */
import { useCallback, useEffect, useMemo, useRef, useState, type KeyboardEvent as ReactKeyboardEvent, type PointerEvent as ReactPointerEvent } from "react";
import { useNavigate, useParams } from "react-router-dom";
import "../shared/puzzles.css";
import "./wordDetective.css";
import { KidPaths } from "../../../kid/paths";
import { TamixaGames, refreshRewardSummary, reportCompletion, type RewardOutcome } from "../../../kid/rewards";
import { ScreenHeader } from "../../../kid/ui";
import { Icons } from "../../../kid/icons";
import { useReducedMotion } from "../../../kid/useReducedMotion";
import { useGoBack } from "../shared/hooks";
import { AnimatedStars, BalanceChip, GlowProgressBar, HUB_GOLD, HubPanel, Play3DButton, PuzzleOverlay, RewardPanel, StarShape } from "../shared/PuzzleUi";
import { CONFETTI_COLORS, CatcherHeroStyle, DetectiveStyle, EnglishCardStyle, TamilCardStyle } from "../shared/palette";
import { playTone } from "../shared/tones";
import { DetectiveEngine, DetectiveLevels, currentMystery, detectiveLevelKey, findCategory, isCompleted } from "./engine";
import { selectionLine } from "./generator";
import { categoryName, cellKey, clueIn, languageFromCode, modeFromName, sameCell, tileAt, wordIn, type Cell, type DetectiveLanguage, type DetectiveMode, type DetectiveSession, type PlacedWord } from "./model";
import { detectiveGameUrl, detectiveHomeUrl } from "./paths";
import { usePronunciation } from "./pronunciation";
import { detectiveProgressStore, withDiscovered, withLevelCompleted } from "./progress";
import { detectiveStrings, type DetectiveStrings } from "./strings";
import { DetectiveMascot, Silhouette, type MascotState } from "./WordDetectiveArt";

export default function WordDetectiveGameScreen() {
  const params = useParams();
  const language: DetectiveLanguage = languageFromCode(params.lang) ?? "en";
  const mode: DetectiveMode = modeFromName(params.mode) ?? "WordHunter";
  const categoryId = params.category ?? "";
  const parsedLevel = Number.parseInt(params.level ?? "1", 10);
  const level = Math.min(Math.max(Number.isFinite(parsedLevel) ? parsedLevel : 1, 1), DetectiveLevels.COUNT);
  // A new level (Next level) starts a fresh game.
  return <DetectiveGame key={`${language}/${mode}/${categoryId}/${level}`} language={language} mode={mode} categoryId={categoryId} level={level} />;
}

function DetectiveGame({ language, mode, categoryId, level }: { language: DetectiveLanguage; mode: DetectiveMode; categoryId: string; level: number }) {
  const s = useMemo(() => detectiveStrings(language), [language]);
  const navigate = useNavigate();
  const category = useMemo(() => findCategory(categoryId), [categoryId]);
  const onBack = useGoBack(detectiveHomeUrl({ step: "levels", lang: language, mode, category: categoryId }));

  const [round, setRound] = useState(0);
  const [session, setSession] = useState<DetectiveSession | null>(() => (category ? DetectiveEngine.start(language, mode, category, level, 0) : null));
  const [selection, setSelection] = useState<Cell[]>([]);
  const [message, setMessage] = useState<{ text: string; serial: number } | null>(null);
  const [mascot, setMascot] = useState<MascotState>("IDLE");
  const [reveal, setReveal] = useState<PlacedWord | null>(null);
  const [paused, setPaused] = useState(false);
  const [showCompletion, setShowCompletion] = useState(false);
  const [rewardOutcome, setRewardOutcome] = useState<RewardOutcome | null>(null);
  const [earnedStars, setEarnedStars] = useState(1);
  const { speak, soundUnavailable } = usePronunciation(language);
  const serial = useRef(0);
  const revealRef = useRef(reveal);
  revealRef.current = reveal;
  const roundRef = useRef(round);
  roundRef.current = round;

  const restart = useCallback(
    (nextRound: number) => {
      setRound(nextRound);
      setSession(category ? DetectiveEngine.start(language, mode, category, level, nextRound) : null);
      setSelection([]);
      setReveal(null);
      setShowCompletion(false);
      setRewardOutcome(null);
      setEarnedStars(1);
      setMascot("IDLE");
    },
    [category, language, mode, level],
  );

  const say = useCallback((text: string) => {
    serial.current += 1;
    setMessage({ text, serial: serial.current });
  }, []);
  useEffect(() => {
    if (!message) return;
    const mine = message.serial;
    const t = setTimeout(() => {
      if (mine !== serial.current) return;
      setMessage(null);
      if (revealRef.current === null) setMascot("IDLE");
    }, 2_200);
    return () => clearTimeout(t);
  }, [message]);

  useEffect(() => {
    void refreshRewardSummary();
  }, []);

  // AI Detective: the mascot reads each new riddle aloud.
  const current = session ? currentMystery(session) : null;
  const currentId = current?.word.id ?? null;
  useEffect(() => {
    if (mode === "AiDetective" && current && reveal === null) {
      setMascot("TALKING");
      speak(clueIn(language, current.word));
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- re-read only when the riddle changes or the reveal closes
  }, [currentId, reveal === null]);

  const release = (cells: Cell[]) => {
    const st = session;
    if (!st || cells.length < 2) return;
    const [next, result] = DetectiveEngine.select(st, cells);
    setSession(next);
    switch (result.kind) {
      case "Found":
        playTone("match");
        setMascot("DISCOVERING");
        say(s.praise(next.foundIds.length));
        setReveal(result.placed);
        detectiveProgressStore.set((p) => withDiscovered(p, language, categoryId, result.placed.word.id, Date.now()));
        speak(wordIn(language, result.placed.word));
        break;
      case "AlreadyFound":
        say(s.alreadyFound());
        break;
      case "NoMatch":
        setMascot("THINKING");
        say(s.gentleMiss(next.misses));
        break;
    }
  };

  const closeReveal = () => {
    setReveal(null);
    const st = session;
    if (!st) return;
    if (isCompleted(st) && !showCompletion) {
      setMascot("CELEBRATING");
      playTone("complete");
      const stars = DetectiveEngine.stars(st);
      setEarnedStars(stars);
      setShowCompletion(true);
      setRewardOutcome(null);
      detectiveProgressStore.set((p) => withLevelCompleted(p, language, categoryId, level, stars));
      const forRound = round;
      // The shared Tamixa reward service decides what this level earns.
      void reportCompletion(TamixaGames.WORD_DETECTIVE, detectiveLevelKey(language, categoryId, level), stars).then((outcome) => {
        if (roundRef.current === forRound) setRewardOutcome(outcome);
      });
    } else {
      setMascot("IDLE");
    }
  };

  // Escape = the system back of mobile (overlays handle their own Escape).
  useEffect(() => {
    if (reveal || paused || showCompletion) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setPaused(true);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [reveal, paused, showCompletion]);

  const st = session;
  const title = `${category ? categoryName(category, language) : s.title()} · ${s.level(level)}`;
  return (
    <div className="pz-screen wd-screen wd-game" lang={language}>
      <ScreenHeader
        title={title}
        onBack={onBack}
        trailing={
          <span className="wd-header-trailing">
            <BalanceChip />
            {st ? (
              <button type="button" className="k-iconbtn" aria-label={s.pause()} onClick={() => setPaused(true)}>
                <Icons.Pause />
              </button>
            ) : null}
          </span>
        }
      />
      {!st ? (
        <HubPanel className="wd-failed">
          <p>{s.loadFailed()}</p>
          <Play3DButton label={s.retry()} style={DetectiveStyle} onClick={() => restart(round + 1)} showIcon={false} />
        </HubPanel>
      ) : (
        <>
          <CluePanel st={st} s={s} language={language} mode={mode} mascot={mascot} onListen={speak} />
          <div className="wd-found-row">
            <span className="wd-found-text">{s.wordsFound(st.foundIds.length, st.puzzle.placed.length)}</span>
            <span className="wd-found-bar">
              <GlowProgressBar value={st.foundIds.length / Math.max(1, st.puzzle.placed.length)} style={DetectiveStyle} />
            </span>
          </div>
          <div className="wd-message-slot" aria-live="polite">
            {message ? (
              <span key={message.serial} className="wd-message">
                {message.text}
              </span>
            ) : null}
          </div>
          <PuzzleGrid
            session={st}
            selection={selection}
            tamil={language === "ta"}
            enabled={!paused && reveal === null && !showCompletion}
            s={s}
            onSelection={setSelection}
            onRelease={(cells) => {
              setSelection([]);
              release(cells);
            }}
          />
          <div className="wd-actions">
            <Play3DButton
              label={`💡 ${s.hint()} (${st.hintsLeft})`}
              style={EnglishCardStyle}
              showIcon={false}
              onClick={() => {
                if (st.hintsLeft <= 0) say(s.noHints());
                else {
                  setSession(DetectiveEngine.hint(st));
                  setMascot("GIVING_HINT");
                  say(s.hintGiven());
                }
              }}
            />
          </div>
        </>
      )}

      {reveal ? <DiscoveryCard placed={reveal} language={language} s={s} soundUnavailable={soundUnavailable} onHear={() => speak(wordIn(language, reveal.word))} onContinue={closeReveal} /> : null}

      {paused ? (
        <PuzzleOverlay label={s.paused()} onEscape={() => setPaused(false)}>
          <DetectiveMascot size={72} state="IDLE" />
          <h2>{s.paused()}</h2>
          <Play3DButton label={s.resume()} style={DetectiveStyle} onClick={() => setPaused(false)} showIcon={false} />
          <Play3DButton
            label={s.restart()}
            style={TamilCardStyle}
            showIcon={false}
            onClick={() => {
              setPaused(false);
              restart(round + 1);
            }}
          />
          <Play3DButton
            label={s.backToLevels()}
            style={EnglishCardStyle}
            showIcon={false}
            onClick={() => {
              setPaused(false);
              onBack();
            }}
          />
        </PuzzleOverlay>
      ) : null}

      {showCompletion && !reveal ? (
        <PuzzleOverlay label={s.caseSolved()} confetti onEscape={onBack}>
          <DetectiveMascot size={96} state="CELEBRATING" />
          <h2>{s.caseSolved()}</h2>
          <p className="wd-soft">
            {category?.emoji ?? ""}&nbsp; {s.allFound(st?.puzzle.placed.length ?? 0)}
          </p>
          <AnimatedStars earned={earnedStars} />
          <RewardPanel outcome={rewardOutcome} lang={language} />
          <Play3DButton label={s.playAgain()} style={DetectiveStyle} onClick={() => restart(round + 1)} showIcon={false} />
          {level < DetectiveLevels.COUNT ? (
            <Play3DButton label={s.nextLevel()} style={TamilCardStyle} onClick={() => navigate(detectiveGameUrl(language, mode, categoryId, level + 1), { replace: true })} showIcon={false} />
          ) : null}
          <Play3DButton
            label={s.chooseCategory()}
            style={EnglishCardStyle}
            showIcon={false}
            onClick={() => navigate(detectiveHomeUrl({ step: "world", lang: language, mode }), { replace: true })}
          />
          <Play3DButton label={s.backToGames()} style={CatcherHeroStyle} onClick={() => navigate(KidPaths.allGames)} showIcon={false} />
        </PuzzleOverlay>
      ) : null}
    </div>
  );
}

/** What to look for, by mode: word list, pictures, a silhouette riddle, or a spoken riddle. */
function CluePanel({ st, s, language, mode, mascot, onListen }: { st: DetectiveSession; s: DetectiveStrings; language: DetectiveLanguage; mode: DetectiveMode; mascot: MascotState; onListen: (clue: string) => void }) {
  if (mode === "WordHunter" || mode === "PictureQuest") {
    return (
      <HubPanel glow={DetectiveStyle.glow} corner={20} className="wd-clue">
        <p className="wd-clue-title">{mode === "WordHunter" ? s.findWords() : s.findPictures()}</p>
        <ul className="wd-targets">
          {st.puzzle.placed.map((p, i) => {
            const found = st.foundIds.includes(p.word.id);
            const color = CONFETTI_COLORS[i % CONFETTI_COLORS.length];
            const name = wordIn(language, p.word);
            const picture = mode === "PictureQuest";
            const label = picture && !found ? p.word.emoji : picture ? `${p.word.emoji} ${name}` : found ? `✓ ${name}` : name;
            return (
              <li
                key={p.word.id}
                className={`wd-target ${picture && !found ? "wd-target--picture" : ""}`}
                style={found ? { background: `${color}8c`, borderColor: color } : undefined}
                aria-label={picture && !found ? undefined : found ? `✓ ${name}` : name}
              >
                {label}
              </li>
            );
          })}
        </ul>
      </HubPanel>
    );
  }
  const target = currentMystery(st);
  const clue = target ? clueIn(language, target.word) : null;
  return (
    <HubPanel glow={DetectiveStyle.glow} corner={20} className="wd-clue">
      <div className="wd-row">
        {mode === "MysteryPicture" && target ? <Silhouette emoji={target.word.emoji} size={64} /> : <DetectiveMascot size={64} state={mascot} />}
        <div className="wd-row-text">
          <span className="wd-clue-prompt" style={{ color: DetectiveStyle.buttonDepth }}>
            {mode === "MysteryPicture" ? s.mysteryPrompt() : s.listenClue()}
          </span>
          {clue ? <span className="wd-clue-text">{clue}</span> : null}
        </div>
        {clue ? (
          <button type="button" className="k-iconbtn" aria-label={s.listenClue()} onClick={() => onListen(clue)}>
            <Icons.Volume />
          </button>
        ) : null}
      </div>
    </HubPanel>
  );
}

/**
 * The letter grid. Drag from the first tile across to the last; the selection snaps to a straight line. Found words
 * stay highlighted, a hint makes its tile glow. Touch, mouse and pen all work; the page never scrolls while selecting.
 * Keyboard: arrow keys move a cursor, Enter / Space marks the first then the last tile.
 */
function PuzzleGrid({
  session,
  selection,
  tamil,
  enabled,
  s,
  onSelection,
  onRelease,
}: {
  session: DetectiveSession;
  selection: Cell[];
  tamil: boolean;
  enabled: boolean;
  s: DetectiveStrings;
  onSelection: (cells: Cell[]) => void;
  onRelease: (cells: Cell[]) => void;
}) {
  const puzzle = session.puzzle;
  const n = puzzle.size;
  const reduced = useReducedMotion();
  const wrap = useRef<HTMLDivElement>(null);
  const board = useRef<HTMLDivElement>(null);
  const [side, setSide] = useState(0);
  const drag = useRef<{ start: Cell; current: Cell[]; pointerId: number } | null>(null);
  const [cursor, setCursor] = useState<Cell>({ row: 0, col: 0 });
  const [keyStart, setKeyStart] = useState<Cell | null>(null);
  const [focused, setFocused] = useState(false);

  useEffect(() => {
    const el = wrap.current;
    if (!el) return;
    const measure = () => setSide(Math.max(0, Math.floor(Math.min(el.clientWidth, el.clientHeight))));
    measure();
    const ro = new ResizeObserver(measure);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  // A new puzzle (restart) or a disabled board clears any half-made selection.
  useEffect(() => {
    drag.current = null;
    setKeyStart(null);
  }, [puzzle, enabled]);

  const cellAt = (e: ReactPointerEvent): Cell | null => {
    const rect = board.current?.getBoundingClientRect();
    if (!rect || rect.width === 0) return null;
    const cellPx = rect.width / n;
    const c = Math.floor((e.clientX - rect.left) / cellPx);
    const r = Math.floor((e.clientY - rect.top) / cellPx);
    return r >= 0 && r < n && c >= 0 && c < n ? { row: r, col: c } : null;
  };

  const onPointerDown = (e: ReactPointerEvent<HTMLDivElement>) => {
    if (!enabled || drag.current || (e.pointerType === "mouse" && e.button !== 0)) return;
    const start = cellAt(e);
    if (!start) return;
    e.preventDefault();
    e.currentTarget.setPointerCapture(e.pointerId);
    drag.current = { start, current: [start], pointerId: e.pointerId };
    setKeyStart(null);
    onSelection([start]);
  };
  const onPointerMove = (e: ReactPointerEvent<HTMLDivElement>) => {
    const d = drag.current;
    if (!d || d.pointerId !== e.pointerId) return;
    const c = cellAt(e);
    if (!c) return;
    const line = selectionLine(d.start, c, n);
    if (line.length !== d.current.length || !line.every((x, i) => sameCell(x, d.current[i]))) {
      d.current = line;
      onSelection(line);
    }
  };
  const onPointerUp = (e: ReactPointerEvent<HTMLDivElement>) => {
    const d = drag.current;
    if (!d || d.pointerId !== e.pointerId) return;
    drag.current = null;
    onRelease(d.current);
  };
  const onPointerCancel = (e: ReactPointerEvent<HTMLDivElement>) => {
    if (drag.current?.pointerId !== e.pointerId) return;
    drag.current = null;
    onSelection([]);
  };

  const onKeyDown = (e: ReactKeyboardEvent<HTMLDivElement>) => {
    if (!enabled) return;
    const moves: Record<string, [number, number]> = { ArrowUp: [-1, 0], ArrowDown: [1, 0], ArrowLeft: [0, -1], ArrowRight: [0, 1] };
    const m = moves[e.key];
    if (m) {
      e.preventDefault();
      const next = { row: Math.min(n - 1, Math.max(0, cursor.row + m[0])), col: Math.min(n - 1, Math.max(0, cursor.col + m[1])) };
      setCursor(next);
      if (keyStart) onSelection(selectionLine(keyStart, next, n));
    } else if (e.key === "Enter" || e.key === " ") {
      e.preventDefault();
      if (!keyStart) {
        setKeyStart(cursor);
        onSelection([cursor]);
      } else {
        const line = selectionLine(keyStart, cursor, n);
        setKeyStart(null);
        onRelease(line);
      }
    } else if (e.key === "Escape" && keyStart) {
      e.preventDefault();
      e.stopPropagation();
      e.nativeEvent.stopImmediatePropagation();
      setKeyStart(null);
      onSelection([]);
    }
  };

  const cellPx = side / n;
  const center = (c: Cell) => ({ x: (c.col + 0.5) * cellPx, y: (c.row + 0.5) * cellPx });
  const selKeys = new Set(selection.map(cellKey));
  const fontPx = cellPx * (tamil ? 0.36 : 0.46);

  return (
    <div ref={wrap} className="wd-board-wrap">
      {side > 0 ? (
        <div
          ref={board}
          className={`wd-board ${enabled ? "" : "wd-board--disabled"}`}
          style={{ width: side, height: side }}
          role="application"
          aria-roledescription="word search"
          aria-label={`${s.findWords()} ${s.keyboardHelp()}`}
          aria-disabled={!enabled}
          tabIndex={enabled ? 0 : -1}
          onPointerDown={onPointerDown}
          onPointerMove={onPointerMove}
          onPointerUp={onPointerUp}
          onPointerCancel={onPointerCancel}
          onKeyDown={onKeyDown}
          onFocus={() => setFocused(true)}
          onBlur={() => setFocused(false)}
        >
          {/* Found words, the live selection and the hint glow are drawn under the tiles. */}
          <svg className="wd-board-under" width={side} height={side} aria-hidden>
            {puzzle.placed.map((p, i) => {
              if (!session.foundIds.includes(p.word.id)) return null;
              const a = center(p.cells[0]);
              const b = center(p.cells[p.cells.length - 1]);
              return <line key={p.word.id} x1={a.x} y1={a.y} x2={b.x} y2={b.y} stroke={CONFETTI_COLORS[i % CONFETTI_COLORS.length]} strokeOpacity={0.55} strokeWidth={cellPx * 0.78} strokeLinecap="round" />;
            })}
            {selection.length >= 1 ? (
              <>
                <line x1={center(selection[0]).x} y1={center(selection[0]).y} x2={center(selection[selection.length - 1]).x} y2={center(selection[selection.length - 1]).y} stroke={HUB_GOLD} strokeOpacity={0.35} strokeWidth={cellPx * 0.95} strokeLinecap="round" />
                <line x1={center(selection[0]).x} y1={center(selection[0]).y} x2={center(selection[selection.length - 1]).x} y2={center(selection[selection.length - 1]).y} stroke={HUB_GOLD} strokeOpacity={0.75} strokeWidth={cellPx * 0.7} strokeLinecap="round" />
              </>
            ) : null}
            {session.hintCell ? <circle className={reduced ? "" : "wd-hint-pulse"} cx={center(session.hintCell).x} cy={center(session.hintCell).y} r={cellPx * 0.48} fill="#8BE04E" fillOpacity={0.6} /> : null}
          </svg>
          <div className="wd-tiles" style={{ gridTemplateColumns: `repeat(${n}, 1fr)` }} aria-hidden>
            {puzzle.grid.map((row, r) =>
              row.map((_, c) => {
                const cell = { row: r, col: c };
                const isCursor = enabled && focused && sameCell(cell, cursor);
                return (
                  <span
                    key={`${r},${c}`}
                    className={`wd-tile ${selKeys.has(cellKey(cell)) ? "wd-tile--sel" : ""} ${isCursor ? "wd-tile--cursor" : ""}`}
                    style={{ fontSize: fontPx, borderRadius: cellPx * 0.22 }}
                  >
                    {tileAt(puzzle, cell)}
                  </span>
                );
              }),
            )}
          </div>
          <span className="k-sr-only wd-sr" aria-live="polite">
            {keyStart ? `${tileAt(puzzle, keyStart)} → ${tileAt(puzzle, cursor)}` : tileAt(puzzle, cursor)}
          </span>
        </div>
      ) : null}
    </div>
  );
}

/** Magical reveal: sparkles, the picture grows in, its name, pronunciation, a short description and a fun fact. */
function DiscoveryCard({ placed, language, s, soundUnavailable, onHear, onContinue }: { placed: PlacedWord; language: DetectiveLanguage; s: DetectiveStrings; soundUnavailable: boolean; onHear: () => void; onContinue: () => void }) {
  const reduced = useReducedMotion();
  const w = placed.word;
  return (
    <PuzzleOverlay label={wordIn(language, w)} onEscape={onContinue}>
      <div className="wd-reveal-art">
        {!reduced
          ? Array.from({ length: 10 }, (_, i) => (
              <span key={i} className="wd-sparkle" style={{ transform: `rotate(${i * 36}deg)` }} aria-hidden>
                <StarShape size={16} />
              </span>
            ))
          : null}
        <span className={`wd-reveal-emoji ${reduced ? "" : "wd-reveal-emoji--grow"}`} role="img" aria-label={wordIn(language, w)}>
          {w.emoji}
        </span>
      </div>
      <h2 className="wd-reveal-word">{wordIn(language, w)}</h2>
      <Play3DButton label={`🔊 ${s.hear()}`} style={EnglishCardStyle} onClick={onHear} showIcon={false} />
      {soundUnavailable ? <p className="wd-soft">{s.soundUnavailable()}</p> : null}
      <p className="wd-reveal-desc">{language === "ta" ? w.descTa : w.descEn}</p>
      <HubPanel glow={HUB_GOLD} corner={16} className="wd-fact">
        <p className="wd-fact-title">{s.didYouKnow()}</p>
        <p>{language === "ta" ? w.factTa : w.factEn}</p>
      </HubPanel>
      <Play3DButton label={s.continueButton()} style={DetectiveStyle} onClick={onContinue} showIcon={false} />
    </PuzzleOverlay>
  );
}
