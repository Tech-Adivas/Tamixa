/**
 * Playing a level or a mode — port of mobile `AbacusPlayScreen` (Ready → Playing → Results).
 * Route: /abacus/play/:mode/:arg (see `parseSetup`). The clock only runs while playing and not paused; a level in
 * progress is saved every few seconds, on pause, when the tab is hidden and when the screen closes, so it can be
 * continued later. A finished level with stars is reported to the shared Tamixa rewards.
 */
import { useCallback, useEffect, useMemo, useRef, useState, type KeyboardEvent as ReactKeyboardEvent } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Icons } from "../../../kid/icons";
import { reportCompletion, TamixaGames, type RewardOutcome } from "../../../kid/rewards";
import { logger } from "../../../lib/logger";
import { AbacusStrings as S } from "../strings";
import { AbacusMethod, Sorobans, type Soroban } from "../logic/engine";
import { AbacusLevels, AccuracyInfo, OpInfo, questionExplanation, questionText } from "../logic/questions";
import { SaveView, abacusToday, type AbacusOutcome, type AbacusSave, type AbacusSettings } from "../logic/progress";
import { AbacusRuns, AbacusScoring, RunStats, isDone, isFirstTry, type AbacusAnswer, type AbacusFeedback, type AbacusRun } from "../logic/run";
import { abacusStore, useAbacusSave } from "../logic/store";
import { formatClock, parseSetup, type AbacusSetup } from "../format";
import { AbacusPaths, playPath, useBack, useOpenLevel } from "../nav";
import { SorobanBoard } from "../components/Soroban";
import { Pip } from "../components/Pip";
import { DemoPage } from "../components/DemoPage";
import { AbacusButton, AbacusCard, AbacusPage, AbacusStarRow, AbacusTopBar, BodyText, CircleIconButton, GhostButton, Readout, RewardEarnedPanel, SectionTitle, StatGrid, type Stat } from "../components/AbacusUi";
import { AbacusColors, TURQUOISE_BUTTON, abacusSfx, opColor, useAbacusAnimate, useAbacusCelebrate } from "../components/theme";

type Phase = "ready" | "playing" | "results";
type Anim = { kind: "shake" | "pop"; n: number } | null;

const pad2 = (n: number) => String(n).padStart(2, "0");

function VolumeOffIcon() {
  return (
    <svg viewBox="0 0 24 24" width={24} height={24} fill="none" stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" aria-hidden>
      <path d="M4 9v6h4l5 4V5L8 9z" />
      <path d="M17 9l5 6M22 9l-5 6" />
    </svg>
  );
}

export default function AbacusPlayScreen() {
  const params = useParams();
  const setup = useMemo(() => parseSetup(params.mode ?? "", params.arg ?? ""), [params.mode, params.arg]);
  const navigate = useNavigate();
  const exit = useBack(AbacusPaths.home);
  const openLevel = useOpenLevel();

  const save = useAbacusSave();
  const settings = save.settings;
  const animate = useAbacusAnimate(settings);
  const celebrate = useAbacusCelebrate(settings);
  const [today] = useState(abacusToday);

  const [phase, setPhaseState] = useState<Phase>("ready");
  const [run, setRunState] = useState<AbacusRun | null>(null);
  const [runId, setRunId] = useState(0);
  const [resumable] = useState<AbacusRun | null>(() => {
    const s = abacusStore.get().suspended;
    return setup.kind === "level" && s != null && s.level === setup.level ? s : null;
  });
  const [board, setBoard] = useState<Soroban>(() => Sorobans.empty());
  const [paused, setPausedState] = useState(false);
  const [feedback, setFeedback] = useState<AbacusFeedback | null>(null);
  const [advancing, setAdvancing] = useState(false);
  const [showHow, setShowHow] = useState(false);
  const [showHint, setShowHint] = useState(false);
  const [outcome, setOutcome] = useState<AbacusOutcome | null>(null);
  const [reward, setReward] = useState<RewardOutcome | null>(null);
  const [anim, setAnim] = useState<Anim>(null);

  // Refs mirror the state the clock, timers and unmount handlers read (they outlive a render).
  const runRef = useRef<AbacusRun | null>(null);
  const phaseRef = useRef<Phase>("ready");
  const pausedRef = useRef(false);
  const finishingRef = useRef(false);
  const mounted = useRef(true);
  const timers = useRef(new Set<number>());
  const settingsRef = useRef(settings);
  settingsRef.current = settings;

  const setRun = (r: AbacusRun | null) => {
    runRef.current = r;
    setRunState(r);
  };
  const setPhase = (p: Phase) => {
    phaseRef.current = p;
    setPhaseState(p);
  };
  const setPaused = (p: boolean) => {
    pausedRef.current = p;
    setPausedState(p);
  };
  const later = (fn: () => void, ms: number) => {
    const id = window.setTimeout(() => {
      timers.current.delete(id);
      if (mounted.current) fn();
    }, ms);
    timers.current.add(id);
  };
  const clearTimers = () => {
    timers.current.forEach((id) => window.clearTimeout(id));
    timers.current.clear();
  };

  const freshRun = (): AbacusRun => {
    switch (setup.kind) {
      case "level":
        return AbacusRuns.level(setup.level);
      case "time-attack":
        return AbacusRuns.timeAttack();
      case "accuracy":
        return AbacusRuns.accuracy(setup.difficulty, setup.timed);
      case "endless":
        return AbacusRuns.endless();
      case "daily": {
        const s = abacusStore.get();
        const practice = setup.practice || SaveView.dailyRecord(s, today) != null;
        return AbacusRuns.daily(today, s.playerId, abacusStore.dailyStage(today), practice);
      }
    }
  };

  const begin = (r: AbacusRun) => {
    clearTimers();
    finishingRef.current = false;
    setRun(r);
    setBoard(Sorobans.empty());
    setFeedback(null);
    setShowHow(false);
    setShowHint(false);
    setOutcome(null);
    setReward(null);
    setPaused(false);
    setAdvancing(false);
    setAnim(null);
    setPhase("playing");
    setRunId((n) => n + 1);
    abacusSfx(settingsRef.current, "tap");
  };

  const finish = (r: AbacusRun) => {
    if (finishingRef.current) return;
    finishingRef.current = true;
    setRun(r);
    abacusSfx(settingsRef.current, r.end === "complete" || r.end === "stopped" ? "complete" : "tryAgain");
    const result = abacusStore.record(r, today);
    setOutcome(result);
    setPhase("results");
    if (r.kind === "level" && result.stars > 0) {
      reportCompletion(TamixaGames.ABACUS_SPEED_MATHS, `level-${r.level}`, result.stars)
        .then((o) => {
          if (mounted.current) setReward(o);
        })
        .catch((err: unknown) => {
          logger.warn("abacus", "reward report failed", { level: r.level, err: String(err) });
          if (mounted.current) setReward({ kind: "pending" });
        });
    }
  };

  /** Keeps a level in progress on the device (pause, leaving, hidden tab). */
  const saveForLater = useCallback(() => {
    const r = runRef.current;
    if (r && phaseRef.current === "playing" && r.kind === "level" && r.end === "none" && !finishingRef.current) abacusStore.suspendRun(r);
  }, []);

  const pause = useCallback(() => {
    if (phaseRef.current !== "playing" || pausedRef.current || finishingRef.current) return;
    setPaused(true);
    saveForLater();
  }, [saveForLater]);

  // The clock: monotonic time, counted only while playing and not paused.
  useEffect(() => {
    if (phase !== "playing" || paused) return;
    const start = runRef.current;
    if (!start) return;
    const base = start.elapsedMs;
    const mark = performance.now();
    let lastSave = base;
    let lastTickSecond = -1;
    const id = window.setInterval(() => {
      const current = runRef.current;
      if (!current || RunStats.ended(current) || finishingRef.current) {
        window.clearInterval(id);
        return;
      }
      const now = base + Math.round(performance.now() - mark);
      const ticked = AbacusRuns.tick(current, now);
      setRun(ticked);
      const left = RunStats.remainingMs(ticked);
      if (left != null) {
        const second = Math.floor(left / 1000);
        if (left >= 1 && left <= 10_000 && second !== lastTickSecond) {
          lastTickSecond = second;
          abacusSfx(settingsRef.current, "timerTick");
        }
      }
      if (RunStats.ended(ticked)) {
        window.clearInterval(id);
        finish(ticked);
        return;
      }
      if (ticked.kind === "level" && now - lastSave >= 3_000) {
        lastSave = now;
        abacusStore.suspendRun(ticked);
      }
    }, 100);
    return () => window.clearInterval(id);
    // finish/setRun only touch refs and setters; runId restarts the clock for a new run.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [phase, paused, runId]);

  // Leaving the tab pauses (mobile: app to background); closing the screen keeps a level for later.
  useEffect(() => {
    mounted.current = true;
    const onVisibility = () => {
      if (document.visibilityState === "hidden") pause();
    };
    const onPageHide = () => saveForLater();
    document.addEventListener("visibilitychange", onVisibility);
    window.addEventListener("pagehide", onPageHide);
    const pending = timers.current;
    return () => {
      document.removeEventListener("visibilitychange", onVisibility);
      window.removeEventListener("pagehide", onPageHide);
      saveForLater();
      mounted.current = false;
      pending.forEach((id) => window.clearTimeout(id));
      pending.clear();
    };
  }, [pause, saveForLater]);

  const quit = () => {
    saveForLater();
    exit();
  };

  // Escape works like the mobile back button: close "Show me how", then pause, then leave.
  const escapeRef = useRef<() => void>(() => {});
  escapeRef.current = () => {
    if (phaseRef.current !== "playing") exit();
    else if (showHow) setShowHow(false);
    else if (!pausedRef.current) pause();
    else quit();
  };
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape" && !e.defaultPrevented) escapeRef.current();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  const submit = () => {
    const r = runRef.current;
    if (!r || advancing || pausedRef.current || RunStats.ended(r)) return;
    const [updated, fb] = AbacusRuns.submit(r, Sorobans.value(board));
    setRun(updated);
    setFeedback(fb);
    setShowHint(false);
    if (fb.kind === "correct") {
      abacusSfx(settings, "match");
      setAdvancing(true);
      if (celebrate) setAnim((a) => ({ kind: "pop", n: (a?.n ?? 0) + 1 }));
      later(() => {
        const moved = AbacusRuns.next(runRef.current ?? updated);
        setRun(moved);
        setBoard(Sorobans.empty());
        setFeedback(null);
        setAdvancing(false);
        if (RunStats.ended(moved)) finish(moved);
        else if (moved.kind === "level") abacusStore.suspendRun(moved);
      }, 750);
    } else if (fb.kind === "wrong") {
      abacusSfx(settings, "tryAgain");
      if (animate) setAnim((a) => ({ kind: "shake", n: (a?.n ?? 0) + 1 }));
      if (RunStats.ended(updated)) later(() => finish(updated), 2_200);
    }
  };

  const skip = () => {
    const r = runRef.current;
    if (!r) return;
    const moved = AbacusRuns.skip(r);
    if (moved === r) return;
    setRun(moved);
    setBoard(Sorobans.empty());
    setFeedback(null);
    setShowHow(false);
    setShowHint(false);
    if (RunStats.ended(moved)) finish(moved);
  };

  if (phase === "ready") {
    return (
      <div className="ab-root">
        <ReadyScreen
          setup={setup}
          save={save}
          today={today}
          resumable={resumable}
          animate={animate}
          onBack={exit}
          onStart={() => {
            if (setup.kind === "level") abacusStore.clearSuspended();
            begin(freshRun());
          }}
          onResume={() => resumable && begin(resumable)}
        />
      </div>
    );
  }

  if (phase === "results" && run && outcome) {
    return (
      <div className="ab-root">
        <ResultsScreen
          r={run}
          o={outcome}
          reward={reward}
          save={save}
          today={today}
          celebrate={celebrate}
          animate={animate}
          onNext={() => openLevel(run.level + 1, true)}
          onReplay={() => navigate(playPath(setup), { replace: true })}
          onHome={exit}
        />
      </div>
    );
  }

  const r = run;
  if (!r) return null;
  const current = RunStats.current(r);
  const ended = RunStats.ended(r);

  return (
    <div className="ab-root">
      <AbacusPage>
        <PlayHeader
          r={r}
          sound={settings.soundEffects}
          animate={animate}
          onPause={pause}
          onSound={() => abacusStore.setSettings({ ...settings, soundEffects: !settings.soundEffects })}
        />
        {paused ? (
          <PausePanel
            r={r}
            animate={animate}
            onResume={() => setPaused(false)}
            onRestart={() => {
              if (r.kind === "level") abacusStore.clearSuspended();
              begin(freshRun());
            }}
            onQuit={quit}
          />
        ) : current ? (
          <>
            <div key={anim ? `${anim.kind}-${anim.n}` : "still"} className={anim ? `ab-${anim.kind}` : undefined}>
              <QuestionCard r={r} current={current} feedback={feedback} />
            </div>
            {showHint && feedback == null ? <HintLine current={current} /> : null}
            {showHow ? (
              <>
                <p className="ab-soft ab-tiny ab-bold">{S.clockKeepsRunning()}</p>
                <HowToSolve key={current.question.id} current={current} settings={settings} animate={animate} />
                <GhostButton className="ab-block" onClick={() => setShowHow(false)}>
                  {S.backToMyAbacus()}
                </GhostButton>
              </>
            ) : (
              <>
                <div
                  onKeyDown={(e: ReactKeyboardEvent<HTMLDivElement>) => {
                    if (e.key === "Enter" && !e.repeat) {
                      e.preventDefault();
                      submit();
                    }
                  }}
                >
                  <SorobanBoard
                    state={board}
                    onChange={(next) => {
                      setBoard(next);
                      abacusSfx(settings, "bead");
                      if (feedback?.kind === "wrong") setFeedback(null);
                    }}
                    animate={animate}
                    height={236}
                    enabled={!advancing && !ended}
                  />
                </div>
                <div className="ab-row ab-row--tight">
                  {settings.showReadout ? <Readout value={Sorobans.value(board)} compact className="ab-grow" /> : <span className="ab-grow" />}
                  {current.wrongAttempts > 0 && r.kind !== "endless" ? (
                    <GhostButton onClick={() => setShowHow(true)}>{S.showMeHow()}</GhostButton>
                  ) : !showHint ? (
                    <GhostButton onClick={() => setShowHint(true)}>{S.hint()}</GhostButton>
                  ) : null}
                </div>
                <div className="ab-row">
                  <GhostButton
                    className="ab-grow"
                    color={AbacusColors.sky}
                    disabled={advancing}
                    onClick={() => {
                      setBoard(Sorobans.cleared(board));
                      if (feedback?.kind === "wrong") setFeedback(null);
                    }}
                  >
                    {S.reset()}
                  </GhostButton>
                  <span style={{ flex: "1.6 1 0", display: "flex" }}>
                    <AbacusButton className="ab-block" disabled={advancing || ended} onClick={submit}>
                      {S.submitAnswer()}
                    </AbacusButton>
                  </span>
                </div>
                {current.wrongAttempts > 0 && !isDone(current) && r.kind !== "endless" ? (
                  <GhostButton className="ab-block" color={null} onClick={skip}>
                    {RunStats.fixedLength(r) && r.index === r.answers.length - 1 ? S.finishWithoutIt() : S.nextQuestion()}
                  </GhostButton>
                ) : null}
                {r.kind === "endless" ? (
                  <GhostButton className="ab-block" disabled={advancing} onClick={() => finish(AbacusRuns.stop(r))}>
                    {S.stopAndKeepScore()}
                  </GhostButton>
                ) : null}
              </>
            )}
          </>
        ) : null}
      </AbacusPage>
    </div>
  );
}

// ---------------------------------------------------------------- Ready

function ReadyScreen({
  setup,
  save,
  today,
  resumable,
  animate,
  onBack,
  onStart,
  onResume,
}: {
  setup: AbacusSetup;
  save: AbacusSave;
  today: string;
  resumable: AbacusRun | null;
  animate: boolean;
  onBack: () => void;
  onStart: () => void;
  onResume: () => void;
}) {
  let title: string;
  let lines: string[];
  switch (setup.kind) {
    case "level": {
      const spec = AbacusLevels.level(setup.level);
      const best = SaveView.best(save, setup.level);
      title = S.levelWithOp(setup.level, OpInfo.title(spec.op));
      lines = [
        S.introLevelRange(AbacusLevels.difficultyName(spec.stage), AbacusLevels.rangeName(spec.number), spec.example),
        S.introLevelQuestions(formatClock(spec.timeLimitSeconds * 1000)),
        S.introLevelSolve(),
        ...(best.plays > 0 ? [S.introLevelBest(best.stars, best.score)] : []),
      ];
      break;
    }
    case "time-attack":
      title = S.timeAttack();
      lines = [S.introTimeAttack1(), S.introTimeAttack2(), S.introBestSoFar(SaveView.mode(save, "time-attack").bestScore)];
      break;
    case "accuracy":
      title = S.accuracyWithDifficulty(AccuracyInfo.title(setup.difficulty));
      lines = [S.introAccuracy1(), setup.timed ? S.introAccuracyTimerOn() : S.introAccuracyNoTimer(), S.introBestAccuracySoFar(SaveView.mode(save, "accuracy").bestAccuracy)];
      break;
    case "endless":
      title = S.endlessChallenge();
      lines = [S.introEndless1(), S.introEndless2(), S.introMostSolvedSoFar(SaveView.mode(save, "endless").mostCorrect)];
      break;
    case "daily": {
      const official = !setup.practice && SaveView.dailyRecord(save, today) == null;
      title = official ? S.dailyAbacusChallenge() : S.dailyPractice();
      lines = [S.introDaily1(), official ? S.introDailyOfficial() : S.introDailyPractice()];
      break;
    }
  }
  return (
    <AbacusPage>
      <AbacusTopBar title={title} onBack={onBack} />
      <AbacusCard accent={AbacusColors.orange}>
        <div className="ab-col ab-col--center" style={{ gap: 4 }}>
          <Pip mood="excited" size={96} animate={animate} />
          {lines.map((line, i) => (
            <BodyText key={i} ink className="ab-center">
              {line}
            </BodyText>
          ))}
        </div>
      </AbacusCard>
      {resumable ? (
        <>
          <AbacusButton colors={TURQUOISE_BUTTON} onClick={onResume}>
            {S.continueRun(resumable.index + 1, formatClock(RunStats.remainingMs(resumable) ?? 0))}
          </AbacusButton>
          <GhostButton className="ab-block" onClick={onStart}>
            {S.startAgainNewQuestions()}
          </GhostButton>
        </>
      ) : (
        <AbacusButton onClick={onStart}>{S.start()}</AbacusButton>
      )}
      <BodyText size={13}>{S.clockStartsNote()}</BodyText>
    </AbacusPage>
  );
}

// ---------------------------------------------------------------- Playing

function PlayHeader({ r, sound, animate, onPause, onSound }: { r: AbacusRun; sound: boolean; animate: boolean; onPause: () => void; onSound: () => void }) {
  const title = r.kind === "level" ? S.levelWithOp(r.level, OpInfo.title(AbacusLevels.opOf(r.level))) : r.label;
  const fixed = RunStats.fixedLength(r);
  return (
    <>
      <header className="ab-play-header">
        <CircleIconButton label={S.pause()} onClick={onPause}>
          <Icons.Pause />
        </CircleIconButton>
        <div className="ab-grow">
          <h1 className="ab-play-title ab-ink">{title}</h1>
          <p className="ab-play-sub ab-soft">{fixed ? S.correctSoFar(RunStats.correct(r)) : S.scoreLine(RunStats.points(r), RunStats.correct(r), r.streak)}</p>
        </div>
        <TimerChip r={r} animate={animate} />
        <CircleIconButton label={sound ? S.soundOn() : S.soundOff()} onClick={onSound}>
          {sound ? <Icons.Volume /> : <VolumeOffIcon />}
        </CircleIconButton>
      </header>
      {fixed ? (
        <div className="ab-segments" aria-hidden>
          {r.answers.map((a, i) => {
            const color = isFirstTry(a) ? AbacusColors.green : a.solved ? AbacusColors.yellow : a.skipped ? AbacusColors.red : i === r.index ? AbacusColors.orange : "color-mix(in srgb, #B7C0D1 50%, transparent)";
            return <span key={i} style={{ background: color }} />;
          })}
        </div>
      ) : null}
    </>
  );
}

function TimerChip({ r, animate }: { r: AbacusRun; animate: boolean }) {
  const left = RunStats.remainingMs(r);
  const low = left != null && r.limitMs != null && (left <= 15_000 || left <= r.limitMs / 7);
  const text = left != null ? formatClock(left) : formatClock(r.elapsedMs);
  return (
    <span className={`ab-timer ${low ? "ab-timer--low" : ""} ${low && animate ? "ab-timer--pulse" : ""}`} role="timer" aria-label={left != null ? S.timeLeft(text) : S.timeElapsed(text)}>
      <span aria-hidden>⏱ {text}</span>
    </span>
  );
}

function QuestionCard({ r, current, feedback }: { r: AbacusRun; current: AbacusAnswer; feedback: AbacusFeedback | null }) {
  const q = current.question;
  let text: string;
  let cls: string;
  if (feedback?.kind === "correct") {
    text = feedback.firstTry ? S.correctPoints(feedback.points) : S.correctNowPoints(feedback.points);
    cls = "ab-good ab-feedback--strong";
  } else if (feedback?.kind === "wrong") {
    text = r.kind === "endless" ? S.wrongEndsRun(feedback.shown, questionExplanation(q)) : S.wrongSetFor(feedback.shown, questionExplanation(q), feedback.expected, AbacusScoring.AFTER_CORRECTION);
    cls = "ab-bad ab-feedback--strong";
  } else {
    text = S.moveBeadsThenSubmit();
    cls = "ab-soft";
  }
  return (
    <AbacusCard accent={opColor(q.op)} className="ab-card--compact">
      <div className="ab-row">
        <span className="ab-grow ab-soft ab-black ab-small">{RunStats.fixedLength(r) ? S.questionOfCaps(pad2(r.index + 1), r.answers.length) : S.questionCaps(r.index + 1)}</span>
        <span className="ab-black ab-small" style={{ color: opColor(q.op) }}>
          {OpInfo.title(q.op)}
        </span>
      </div>
      <p className="ab-question ab-ink">{questionText(q)} = ?</p>
      {/* Fixed room for the message, so the abacus below never jumps under the player's finger. */}
      <p className={`ab-feedback ${cls}`} aria-live="polite">
        {text}
      </p>
    </AbacusCard>
  );
}

/** A first nudge: the method's first bead move, never the answer. */
function HintLine({ current }: { current: AbacusAnswer }) {
  const q = current.question;
  const hint = useMemo(() => {
    const steps = AbacusMethod.steps(q.op, q.a, q.b);
    return (steps.find((s) => s.rod >= 0) ?? steps[0]).caption;
  }, [q.op, q.a, q.b]);
  return (
    <p className="ab-hint" aria-live="polite">
      {S.hintLine(hint)}
    </p>
  );
}

function HowToSolve({ current, settings, animate }: { current: AbacusAnswer; settings: AbacusSettings; animate: boolean }) {
  const q = current.question;
  const steps = useMemo(() => AbacusMethod.steps(q.op, q.a, q.b), [q.op, q.a, q.b]);
  return <DemoPage title={S.howToSolve(questionText(q))} steps={steps} settings={settings} autoPlay={animate} height={200} />;
}

function PausePanel({ r, animate, onResume, onRestart, onQuit }: { r: AbacusRun; animate: boolean; onResume: () => void; onRestart: () => void; onQuit: () => void }) {
  const left = RunStats.remainingMs(r);
  const text = [S.pausedClockStopped(), left != null ? S.pausedTimeLeft(formatClock(left)) : null, RunStats.fixedLength(r) ? S.pausedQuestionOf(r.index + 1, r.answers.length) : null]
    .filter((t): t is string => t != null)
    .join(" ");
  return (
    <>
      <AbacusCard accent={AbacusColors.purple}>
        <div className="ab-col ab-col--center" style={{ gap: 4 }} role="status">
          <Pip mood="sleeping" size={96} animate={animate} />
          <h2 className="ab-ink ab-black" style={{ fontSize: 28, margin: 0 }}>
            {S.paused()}
          </h2>
          <BodyText ink>{text}</BodyText>
        </div>
      </AbacusCard>
      <AbacusButton colors={TURQUOISE_BUTTON} onClick={onResume}>
        {S.resume()}
      </AbacusButton>
      <GhostButton className="ab-block" onClick={onRestart}>
        {S.restartNewQuestions()}
      </GhostButton>
      <GhostButton className="ab-block" color={AbacusColors.red} onClick={onQuit}>
        {r.kind === "level" ? S.saveAndQuit() : S.quitNotSaved()}
      </GhostButton>
    </>
  );
}

// ---------------------------------------------------------------- Results

function resultTitle(r: AbacusRun, o: AbacusOutcome): string {
  switch (r.kind) {
    case "level":
      return r.end === "complete" ? S.levelCompletedCaps(pad2(r.level)) : S.timesUp();
    case "time-attack":
      return S.timeAttackFinished();
    case "accuracy":
      return r.end === "complete" ? S.accuracyComplete() : S.timesUp();
    case "endless":
      return r.end === "mistake" ? S.runOver() : S.greatRun();
    case "daily":
      return o.officialDaily ? S.todaysChallengeDone() : S.practiceComplete();
  }
}

function resultMessage(r: AbacusRun, o: AbacusOutcome): string {
  switch (r.kind) {
    case "level":
      if (r.end !== "complete") return S.levelTimeUpMessage(RunStats.answered(r));
      return o.stars === 3 ? S.levelThreeStars() : o.stars === 2 ? S.levelTwoStars() : o.stars === 1 ? S.levelOneStar() : S.levelNoStars();
    case "time-attack":
      return S.timeAttackMessage(RunStats.correct(r));
    case "accuracy":
      return r.end === "complete" ? S.accuracyMessage(RunStats.firstTryCorrect(r)) : S.accuracyTimeUpMessage(RunStats.answered(r));
    case "endless":
      return r.end === "mistake" ? S.endlessMistakeMessage(RunStats.correct(r)) : S.endlessMessage(RunStats.correct(r));
    case "daily":
      return o.officialDaily ? S.dailyOfficialMessage(o.score) : S.dailyPracticeMessage();
  }
}

function ResultsScreen({
  r,
  o,
  reward,
  save,
  today,
  celebrate,
  animate,
  onNext,
  onReplay,
  onHome,
}: {
  r: AbacusRun;
  o: AbacusOutcome;
  reward: RewardOutcome | null;
  save: AbacusSave;
  today: string;
  celebrate: boolean;
  animate: boolean;
  onNext: () => void;
  onReplay: () => void;
  onHome: () => void;
}) {
  const good = r.kind !== "level" || o.stars > 0;
  const fixed = RunStats.fixedLength(r);
  const items: Stat[] = [
    fixed ? { value: `${RunStats.correct(r)} / ${r.answers.length}`, label: S.correct(), accent: AbacusColors.green } : { value: `${RunStats.correct(r)}`, label: S.correctAnswers(), accent: AbacusColors.green },
    { value: `${RunStats.accuracy(r)}%`, label: S.firstTryAccuracy(), accent: AbacusColors.purple },
    { value: `${RunStats.wrongAttempts(r)}`, label: S.wrongAttempts(), accent: AbacusColors.red },
    { value: `${o.score}`, label: S.score(), accent: AbacusColors.orange },
    { value: formatClock(r.elapsedMs), label: S.timeTaken(), accent: AbacusColors.sky },
    r.kind === "level"
      ? { value: o.previous ? `${o.previous.stars}★ · ${o.previous.score}` : S.firstTryCaps(), label: S.previousBest(), accent: AbacusColors.yellow }
      : r.kind === "daily"
        ? { value: S.daysCount(SaveView.dailyStreak(save, today)), label: S.dailyStreak(), accent: AbacusColors.yellow }
        : { value: `${r.bestStreak}`, label: S.bestStreak(), accent: AbacusColors.yellow },
  ];
  const completion = AbacusScoring.completionBonus(r);
  const speed = AbacusScoring.speedBonus(r);
  const best = o.previousModeBest;
  const canNext = r.kind === "level" && r.level < AbacusLevels.COUNT && SaveView.isUnlocked(save, r.level + 1);

  return (
    <AbacusPage>
      <div style={{ height: 10 }} />
      <AbacusCard accent={AbacusColors.yellow}>
        <div className="ab-col ab-col--center" style={{ gap: 4 }}>
          <Pip mood={good ? "celebrating" : "disappointed"} size={104} animate={animate} />
          <h1 className="ab-ink ab-black ab-center" style={{ fontSize: 26, margin: 0 }}>
            {resultTitle(r, o)}
          </h1>
          {r.kind === "level" ? <AbacusStarRow stars={o.stars} size={40} celebrate={celebrate} /> : null}
          <BodyText ink className="ab-center">
            {resultMessage(r, o)}
          </BodyText>
        </div>
      </AbacusCard>
      <StatGrid items={items} />
      {r.kind === "level" ? (
        <>
          {completion + speed > 0 ? <BodyText size={13}>{S.bonusLine(completion, speed)}</BodyText> : null}
          {/* Mobile shows the panel for every level result; only levels with stars are reported, so only those wait for one. */}
          {o.stars > 0 ? <RewardEarnedPanel outcome={reward} /> : null}
        </>
      ) : null}
      {r.kind !== "level" && r.kind !== "daily" && best != null && best.plays > 0 ? (
        <p className="ab-body ab-accent-text">{o.newBest ? S.newPersonalBest(best.bestScore) : S.personalBestValue(Math.max(best.bestScore, o.score))}</p>
      ) : null}
      {r.kind === "level" ? (
        <>
          {canNext ? <AbacusButton onClick={onNext}>{S.nextLevel()}</AbacusButton> : null}
          <div className="ab-row">
            <GhostButton className="ab-grow" onClick={onReplay}>
              {S.replay()}
            </GhostButton>
            <GhostButton className="ab-grow" color={AbacusColors.sky} onClick={onHome}>
              {S.levels()}
            </GhostButton>
          </div>
        </>
      ) : (
        <div className="ab-row">
          <AbacusButton className="ab-grow" onClick={onReplay}>
            {r.kind === "daily" ? S.practiseAgain() : S.playAgain()}
          </AbacusButton>
          <GhostButton className="ab-grow" color={AbacusColors.sky} onClick={onHome}>
            {S.done()}
          </GhostButton>
        </div>
      )}
      <SectionTitle>{S.yourAnswers()}</SectionTitle>
      <AnswerReview r={r} />
    </AbacusPage>
  );
}

function AnswerReview({ r }: { r: AbacusRun }) {
  return (
    <AbacusCard className="ab-card--compact">
      <ol style={{ listStyle: "none", margin: 0, padding: 0 }} className="ab-col" aria-label={S.yourAnswers()}>
        {r.answers.map((a, i) => {
          let mark: string;
          let color: string;
          let note: string;
          if (isFirstTry(a)) [mark, color, note] = ["✓", AbacusColors.green, S.reviewFirstTry()];
          else if (a.solved) [mark, color, note] = ["✓", AbacusColors.orangeDeep, S.reviewAfterFixing()];
          else if (a.skipped || a.wrongAttempts > 0) [mark, color, note] = ["✗", AbacusColors.red, S.reviewAnswer(a.question.answer)];
          else [mark, color, note] = ["–", "var(--k-text-soft)", S.reviewNotReached()];
          return (
            <li key={a.question.id + i} className="ab-review-row">
              <span className="ab-review-mark" aria-hidden style={{ color, background: `color-mix(in srgb, ${color} 15%, transparent)` }}>
                {mark}
              </span>
              <span className="ab-grow ab-ink ab-bold">
                {i + 1}. {questionText(a.question)}
                {isDone(a) ? ` = ${a.question.answer}` : ""}
              </span>
              <span className="ab-small" style={{ color, fontWeight: 600 }}>
                {note}
              </span>
            </li>
          );
        })}
      </ol>
    </AbacusCard>
  );
}
