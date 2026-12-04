/**
 * Rhymes Catcher for one existing rhyme — port of mobile `RhymeCatcherSessionScreen`.
 *
 * 1. Teaching: the whole rhyme with its own narration ("Listen and learn!").
 * 2. Sing along: 2–3 lines / phrases are hidden (fresh per session, fixed within it and saved so an interrupted
 *    session resumes with the same blanks). With real word timings the narration pauses exactly at each blank;
 *    without them the game says so and the child sings each blank without the audio stopping.
 * 3. At a blank: "Your turn!", a short countdown, the microphone records, the server transcribes and scores the
 *    answer; ≥ 75 % continues, otherwise a clue or the line, a replay and another try — finishing together after a few.
 *    Without a microphone (or permission) the child taps the missing words instead.
 * 4. Completion: score, personal best and rewards confirmed by the shared Tamixa reward service.
 *
 * Privacy: a recording lives only in memory, is uploaded once for scoring and is never stored or logged.
 */
import { useEffect, useMemo, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { resolveLibraryAudioUrl } from "../../lib/api";
import { logger } from "../../lib/logger";
import { useLanguage } from "../../kid/i18n";
import { KidPaths } from "../../kid/paths";
import { refreshRewardSummary, reportCompletion, TamixaGames, type RewardOutcome } from "../../kid/rewards";
import { Chip, Page, Skeleton } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { httpStatusOf, RhymeApi, type RhymeDetail, type RhymeNarration } from "./api";
import { BalanceChip, GlowBar, MascotSays, Play3DButton, RhymeArt } from "./art";
import { buildCatcherRhyme, challengeSynced, inRange, rangeIndices, rhymeSynced, type CatcherChallenge, type CatcherRhyme } from "./catcher/adapter";
import * as Engine from "./catcher/engine";
import type { CatcherSessionState } from "./catcher/engine";
import { catcherProgressStore, recordCompletion, saveActive, type ActiveCatcherSession, type CatcherResult } from "./catcher/progress";
import { newSeed, shuffled } from "./catcher/random";
import { MicRecorder, micPermissionState, micSupported, recordingFileName } from "./catcher/recorder";
import { Confetti, MessagePanel, RewardPanel } from "./parts";
import { parseRhymeId } from "./paths";
import { RhymeCatcherStrings } from "./strings";
import { useRhymeAudio } from "./useRhymeAudio";
import { CatcherCardStyles, CatcherHeroStyle, SecondaryStyle, styleVars } from "./styles";
import "./rhymes.css";

const MAX_RECORDING_MS = 10_000;
const MIN_RECORDING_MS = 600;
const SILENCE_AFTER_SPEECH_MS = 1_500;
const SPEECH_LEVEL = 0.08;
/** Extra audio after the hidden words in the "listen with me" clip. */
const CLIP_TAIL_MS = 250;
const CLIP_MAX_WAIT_MS = 20_000;
const TIMING_POLLS = 6;
const TIMING_POLL_MS = 5_000;
/** A correct answer is celebrated for this long, then the rhyme continues by itself. */
const CELEBRATE_MS = 2_200;
/** When resuming a synced blank, play from a little before its line for context. */
const RESUME_CONTEXT_MS = 3_000;
const COUNTDOWN_STEP_MS = 800;

const sleep = (ms: number) => new Promise<void>((r) => setTimeout(r, ms));
const isSinging = (s: CatcherSessionState) => ["approaching", "challenge", "finale"].includes(s.phase.kind);

export default function RhymeCatcherSessionRoute() {
  const { id } = useParams();
  const rhymeId = parseRhymeId(id);
  const navigate = useNavigate();
  if (rhymeId == null) {
    return (
      <Page className="rh-screen">
        <div className="rh-session rh-narrow">
          <MessagePanel emoji="🎵" text={RhymeCatcherStrings.emptySearch()} action={RhymeCatcherStrings.back()} onAction={() => navigate(KidPaths.rhymeCatcher, { replace: true })} />
        </div>
      </Page>
    );
  }
  return <RhymeCatcherSession key={rhymeId} rhymeId={rhymeId} />;
}

function RhymeCatcherSession({ rhymeId }: { rhymeId: number }) {
  useLanguage();
  const navigate = useNavigate();
  const reduced = useReducedMotion();
  const animate = !reduced;

  const [reloadKey, setReloadKey] = useState(0);
  const [detail, setDetail] = useState<RhymeDetail | null>(null);
  const [narration, setNarration] = useState<RhymeNarration | null>(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [session, setSession] = useState<CatcherSessionState | null>(null);
  /** The blank lines of this session once chosen (stable for the whole session). */
  const blankLinesRef = useRef<number[] | null>(null);
  const [seed, setSeed] = useState(() => newSeed());
  const [resumable, setResumable] = useState<ActiveCatcherSession | null>(null);
  const [result, setResult] = useState<CatcherResult | null>(null);
  const resultRef = useRef<CatcherResult | null>(null);
  const [rewardOutcome, setRewardOutcome] = useState<RewardOutcome | undefined>(undefined);

  const sessionRef = useRef<CatcherSessionState | null>(null);
  sessionRef.current = session;
  const alive = useRef(true);
  useEffect(() => {
    alive.current = true;
    return () => {
      alive.current = false;
    };
  }, []);

  const update = (f: (s: CatcherSessionState) => CatcherSessionState) => setSession((s) => (s ? f(s) : s));

  // ------------------------------------------------------------------------------------------ load
  useEffect(() => {
    let cancelled = false;
    setLoadFailed(false);
    setDetail(null);
    setSession(null);
    void refreshRewardSummary();
    (async () => {
      let d: RhymeDetail;
      try {
        d = await RhymeApi.get(rhymeId);
      } catch (err) {
        logger.warn("rhyme-catcher", "rhyme load failed", { rhymeId, status: httpStatusOf(err) });
        if (!cancelled) setLoadFailed(true);
        return;
      }
      // The rhyme's own narration (stock narrator). If it can't be narrated, the game runs in guided mode.
      let n: RhymeNarration | null = null;
      try {
        n = await RhymeApi.narration(rhymeId, null);
      } catch (err) {
        logger.warn("rhyme-catcher", "narration unavailable, guided mode", { rhymeId, status: httpStatusOf(err) });
      }
      if (cancelled) return;
      const active = catcherProgressStore.get().active;
      setResumable(active && active.rhymeId === rhymeId && active.lyricsVersion === d.lyricsVersion && active.blankLines.length > 0 ? active : null);
      setNarration(n);
      setDetail(d);
    })();
    return () => {
      cancelled = true;
    };
  }, [rhymeId, reloadKey]);

  // Build (or rebuild with fresh word timings) the gameplay view. Once chosen, the blank lines never change.
  useEffect(() => {
    if (!detail) return;
    const avoid = new Set(catcherProgressStore.get().lastBlankLines[String(rhymeId)] ?? []);
    const rhyme = buildCatcherRhyme(detail, narration, { seed, avoidLines: avoid, fixedBlankLines: blankLinesRef.current });
    if (blankLinesRef.current == null) blankLinesRef.current = rhyme.challenges.map((c) => c.line);
    setSession((current) => {
      if (current == null || current.rhyme.rhymeId !== rhyme.rhymeId || current.phase.kind === "completed") return Engine.start(rhyme);
      if (Engine.isBeforeSinging(current)) return { ...Engine.start(rhyme), phase: current.phase };
      return { ...current, rhyme };
    });
  }, [detail, narration, seed, rhymeId]);

  // Word timings are prepared once in the background on the server; ask again a few times while still learning.
  useEffect(() => {
    if (narration?.timingStatus !== "PENDING" || !detail) return;
    let cancelled = false;
    (async () => {
      for (let i = 0; i < TIMING_POLLS; i++) {
        await sleep(TIMING_POLL_MS);
        if (cancelled) return;
        const st = sessionRef.current;
        if (st && !Engine.isBeforeSinging(st)) return;
        try {
          const n = await RhymeApi.narration(rhymeId, null);
          if (cancelled) return;
          if (n.timingStatus !== "PENDING") {
            setNarration(n);
            return;
          }
        } catch (err) {
          logger.debug("rhyme-catcher", "timing poll failed", { status: httpStatusOf(err) });
        }
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [narration?.timingStatus, detail, rhymeId]);

  // ------------------------------------------------------------------------------------------ audio
  const audioUrl = session?.rhyme.audioUrl ? resolveLibraryAudioUrl(session.rhyme.audioUrl) : null;
  const player = useRhymeAudio(audioUrl);
  const hasAudio = audioUrl != null && !player.error;
  const playerRef = useRef(player);
  playerRef.current = player;
  const hasAudioRef = useRef(hasAudio);
  hasAudioRef.current = hasAudio;

  const phaseKey = session ? Engine.phaseKey(session.phase) : "none";

  // Save the running session after every step so it can be resumed with the same blanks.
  useEffect(() => {
    const st = sessionRef.current;
    const lines = blankLinesRef.current;
    if (!st || !lines) return;
    const index = Engine.challengeIndex(st);
    if (index == null) return;
    saveActive({ rhymeId, lyricsVersion: st.rhyme.lyricsVersion, seed, blankLines: lines, challengeIndex: index, outcomes: st.outcomes });
  }, [phaseKey, session?.outcomes, rhymeId, seed]);

  // Narration choreography per phase.
  useEffect(() => {
    const st = sessionRef.current;
    if (!st) return;
    const p = playerRef.current;
    const p0 = st.phase;
    let timer: number | undefined;
    if (p0.kind === "learning") {
      if (hasAudioRef.current) {
        p.seekTo(0);
        p.play();
      }
    } else if (p0.kind === "approaching") {
      const pauseAt = st.rhyme.challenges[p0.index]?.pauseAtMs;
      if (pauseAt == null) return;
      if (!p.playingNow()) p.play();
      // Stop exactly at the start of the missing words (real word timings, checked every 40 ms).
      timer = window.setInterval(() => {
        const now = sessionRef.current;
        const pl = playerRef.current;
        if (!now || Engine.phaseKey(now.phase) !== Engine.phaseKey(p0)) {
          window.clearInterval(timer);
          return;
        }
        if (pl.positionNow() >= pauseAt || pl.endedNow() || pl.errorNow()) {
          window.clearInterval(timer);
          pl.pause();
          setSession((s) => (s ? Engine.reachedPause(s) : s));
        }
      }, 40);
    } else if (p0.kind === "finale") {
      if (!p.playingNow()) p.play();
      timer = window.setInterval(() => {
        const pl = playerRef.current;
        if (sessionRef.current?.phase.kind !== "finale") {
          window.clearInterval(timer);
          return;
        }
        if (pl.endedNow() || pl.errorNow()) {
          window.clearInterval(timer);
          setSession((s) => (s ? Engine.finishFinale(s) : s));
        }
      }, 120);
    } else if (p0.kind === "challenge") {
      if (p.playingNow()) p.pause();
    }
    return () => {
      if (timer !== undefined) window.clearInterval(timer);
    };
  }, [phaseKey]);

  useEffect(() => {
    if (player.ended && sessionRef.current?.phase.kind === "learning") update(Engine.finishLearning);
  }, [player.ended, phaseKey]);

  // "Listen with me": play the line up to the end of the hidden words, then stop.
  const [clipEndMs, setClipEndMs] = useState<number | null>(null);
  useEffect(() => {
    if (clipEndMs == null) return;
    let waited = 0;
    const timer = window.setInterval(() => {
      const pl = playerRef.current;
      waited += 40;
      if (pl.positionNow() >= clipEndMs || waited >= CLIP_MAX_WAIT_MS || (waited > 1_500 && !pl.playingNow())) {
        window.clearInterval(timer);
        pl.pause();
        setClipEndMs(null);
      }
    }, 40);
    return () => window.clearInterval(timer);
  }, [clipEndMs]);

  // ------------------------------------------------------------------------------------------ microphone
  const recorderRef = useRef<MicRecorder | null>(null);
  const stopRequestedRef = useRef(false);
  const loopRef = useRef<number | undefined>(undefined);
  const [level, setLevel] = useState(0);
  const [recordedMs, setRecordedMs] = useState(0);
  const [countdown, setCountdown] = useState<number | null>(null);
  const [choicesMode, setChoicesMode] = useState(false);
  /** Microphone already allowed (no prompt needed) — the countdown then opens it by itself. */
  const [micAllowed, setMicAllowed] = useState(false);

  useEffect(() => {
    let cancelled = false;
    void micPermissionState().then((state) => {
      if (!cancelled && state === "granted") setMicAllowed(true);
    });
    return () => {
      cancelled = true;
      window.clearInterval(loopRef.current);
      recorderRef.current?.cancel();
      recorderRef.current = null;
    };
  }, []);

  async function listen(challenge: CatcherChallenge) {
    setCountdown(null);
    if (recorderRef.current) return;
    if (!micSupported()) {
      update((s) => Engine.micError(s, "MicUnavailable"));
      return;
    }
    if (playerRef.current.playingNow()) playerRef.current.pause();
    update(Engine.micRequesting);
    const rec = new MicRecorder();
    recorderRef.current = rec;
    const startError = await rec.start();
    if (!alive.current) {
      rec.cancel();
      return;
    }
    if (startError) {
      recorderRef.current = null;
      if (startError === "denied") setMicAllowed(false);
      update((s) => Engine.micError(s, startError === "denied" ? "MicDenied" : startError === "unavailable" ? "MicUnavailable" : "RecordingFailed"));
      return;
    }
    setMicAllowed(true);
    stopRequestedRef.current = false;
    update(Engine.micListening);
    const started = performance.now();
    let lastLoudMs = -1;
    loopRef.current = window.setInterval(() => {
      const now = performance.now() - started;
      const lvl = rec.level();
      setRecordedMs(now);
      setLevel(lvl);
      if (lvl > SPEECH_LEVEL) lastLoudMs = now;
      const silentAfterSinging = lastLoudMs >= 0 && now - lastLoudMs > SILENCE_AFTER_SPEECH_MS;
      if (stopRequestedRef.current || silentAfterSinging || now >= MAX_RECORDING_MS) {
        window.clearInterval(loopRef.current);
        loopRef.current = undefined;
        void finishRecording(rec, challenge, performance.now() - started, lastLoudMs);
      }
    }, 100);
  }

  async function finishRecording(rec: MicRecorder, challenge: CatcherChallenge, totalMs: number, lastLoudMs: number) {
    setLevel(0);
    // Stop right away; the recording only exists in memory and is dropped after this attempt.
    const audio = await rec.stop();
    recorderRef.current = null;
    if (!alive.current) return;
    if (!audio) {
      update((s) => Engine.micError(s, "RecordingFailed"));
      return;
    }
    // Without a working level meter silence can't be told from singing — the server then decides (UNCLEAR).
    if (totalMs < MIN_RECORDING_MS || (rec.metered && lastLoudMs < 0)) {
      update((s) => Engine.micError(s, "Unclear"));
      return;
    }
    update(Engine.micProcessing);
    try {
      const res = await RhymeApi.singAttempt(rhymeId, challenge.expectedText, audio, recordingFileName(audio.type || rec.mime));
      if (alive.current) update((s) => Engine.onResult(s, res));
    } catch (err) {
      const status = httpStatusOf(err);
      logger.warn("rhyme-catcher", "sing attempt failed", { rhymeId, status });
      if (!alive.current) return;
      update((s) => Engine.micError(s, status === 409 ? "RhymeChanged" : status != null ? "ListeningUnavailable" : "NetworkError"));
    }
  }

  function onMic(challenge: CatcherChallenge) {
    const st = sessionRef.current;
    if (!st) return;
    setCountdown(null);
    if (st.mic === "LISTENING") stopRequestedRef.current = true;
    else if (st.mic === "PROCESSING" || st.mic === "REQUESTING_PERMISSION") return;
    else void listen(challenge);
  }
  const listenRef = useRef(listen);
  listenRef.current = listen;

  // "Your turn!": once the microphone is allowed, it opens by itself after a short countdown.
  useEffect(() => {
    const st = sessionRef.current;
    const ch = st ? Engine.currentChallenge(st) : null;
    if (!st || !ch || st.phase.kind !== "challenge" || st.mic !== "READY" || st.lastResult != null || choicesMode) {
      setCountdown(null);
      return;
    }
    if (!micAllowed) return;
    let cancelled = false;
    (async () => {
      for (let n = 3; n >= 1; n--) {
        if (cancelled) return;
        setCountdown(n);
        await sleep(COUNTDOWN_STEP_MS);
      }
      if (cancelled) return;
      setCountdown(null);
      const now = sessionRef.current;
      if (now && Engine.phaseKey(now.phase) === Engine.phaseKey(st.phase) && now.mic === "READY") void listenRef.current(ch);
    })();
    return () => {
      cancelled = true;
    };
  }, [phaseKey, session?.mic, session?.lastResult, choicesMode, micAllowed]);

  function playClip(ch: CatcherChallenge) {
    if (ch.lineStartMs == null || ch.gapEndMs == null) return;
    player.seekTo(ch.lineStartMs);
    player.play();
    setClipEndMs(ch.gapEndMs + CLIP_TAIL_MS);
  }

  function goNext() {
    const st = sessionRef.current;
    if (!st) return;
    const ch = Engine.currentChallenge(st);
    // Resume the narration from the hidden words, so the child hears them right after catching them.
    if (ch && challengeSynced(ch) && hasAudioRef.current && ch.gapStartMs != null) playerRef.current.seekTo(ch.gapStartMs);
    setChoicesMode(false);
    update(Engine.next);
  }
  const goNextRef = useRef(goNext);
  goNextRef.current = goNext;

  // Correct answers are celebrated, then the rhyme continues by itself.
  useEffect(() => {
    const st = sessionRef.current;
    if (!st || !Engine.bandPassed(st.lastBand) || st.phase.kind !== "challenge") return;
    const last = st.lastResult;
    const t = window.setTimeout(() => {
      if (sessionRef.current?.lastResult === last) goNextRef.current();
    }, CELEBRATE_MS);
    return () => window.clearTimeout(t);
  }, [session?.lastResult]);

  // Completion: record locally, then let the shared reward service decide (against the original rhyme id).
  useEffect(() => {
    const st = sessionRef.current;
    if (!st || st.phase.kind !== "completed" || resultRef.current != null) return;
    const r = recordCompletion(st.rhyme.rhymeId, Engine.summary(st));
    resultRef.current = r;
    setResult(r);
    setRewardOutcome(undefined);
    reportCompletion(TamixaGames.RHYME_CATCHER, Engine.catcherLevelKey(st.rhyme.rhymeId), r.stars)
      .then((o) => {
        if (alive.current) setRewardOutcome(o);
      })
      .catch((err: unknown) => {
        logger.warn("rhyme-catcher", "reward report failed", { err: String(err) });
        if (alive.current) setRewardOutcome({ kind: "rejected" });
      });
  }, [phaseKey]);

  function startSession(resume: ActiveCatcherSession | null) {
    setResumable(null);
    if (resume == null) {
      update(Engine.startLearning);
      return;
    }
    if (!detail) return;
    blankLinesRef.current = resume.blankLines;
    const rhyme = buildCatcherRhyme(detail, narration, { fixedBlankLines: resume.blankLines });
    // A synced blank is reached by playing the narration from a little before its line.
    const start = rhyme.challenges[resume.challengeIndex]?.lineStartMs;
    if (start != null && hasAudio) player.seekTo(Math.max(0, start - RESUME_CONTEXT_MS));
    setSession(Engine.resume(rhyme, resume.challengeIndex, resume.outcomes));
    setSeed(resume.seed);
  }

  function singAgain() {
    resultRef.current = null;
    setResult(null);
    setRewardOutcome(undefined);
    if (hasAudio) {
      player.pause();
      player.seekTo(0);
    }
    // A fresh session: new random blanks (avoiding this session's lines).
    blankLinesRef.current = null;
    setSeed(newSeed());
  }

  function onBack() {
    const st = sessionRef.current;
    if (st && isSinging(st) && player.isPlaying) player.pause();
    navigate(-1);
  }

  // ------------------------------------------------------------------------------------------ UI
  const s = session;
  const phase = s?.phase;
  return (
    <Page className="rh-screen">
      <div className="rh-session rh-narrow">
        <SessionTopBar title={s?.rhyme.title ?? RhymeCatcherStrings.title()} session={s} onBack={onBack} />
        <div className="rh-session__body">
          {loadFailed ? (
            <MessagePanel text={RhymeCatcherStrings.loadFailed()} action={RhymeCatcherStrings.retry()} onAction={() => setReloadKey((k) => k + 1)} />
          ) : s == null || phase == null ? (
            <LoadingPanel animate={animate} />
          ) : phase.kind === "intro" ? (
            <IntroPanel rhyme={s.rhyme} hasAudio={hasAudio} animate={animate} resumable={resumable} onStart={() => startSession(null)} onResume={() => startSession(resumable)} />
          ) : phase.kind === "learning" || phase.kind === "learned" ? (
            <>
              <p className="rh-banner" aria-live="polite">
                {RhymeCatcherStrings.listenAndLearn()}
              </p>
              {phase.kind === "learned" ? <MascotSays text={RhymeCatcherStrings.inviteToSing()} animate={animate} size={70} /> : null}
              <InteractiveLyrics s={s} positionMs={hasAudio ? player.positionMs : -1} teaching />
              <Play3DButton
                onClick={() => {
                  if (hasAudio) {
                    player.pause();
                    player.seekTo(0);
                  }
                  update((st) => Engine.startSinging(Engine.finishLearning(st)));
                }}
              >
                {RhymeCatcherStrings.letsSing()}
              </Play3DButton>
            </>
          ) : phase.kind === "completed" ? (
            <CompletionPanel
              s={s}
              result={result}
              rewardOutcome={rewardOutcome}
              animate={animate}
              onSingAgain={singAgain}
              onChooseAnother={() => navigate(KidPaths.rhymeCatcher, { replace: true })}
              onBackToRhymes={() => navigate(KidPaths.rhymes, { replace: true })}
            />
          ) : (
            <>
              <p className={`rh-banner ${phase.kind === "challenge" ? "rh-banner--hi" : ""}`} aria-live="polite">
                {phase.kind === "challenge" ? RhymeCatcherStrings.yourTurn() : RhymeCatcherStrings.singAlong()}
              </p>
              {!rhymeSynced(s.rhyme) || !hasAudio ? <p className="rh-note rh-center">{RhymeCatcherStrings.guidedReason()}</p> : null}
              <InteractiveLyrics s={s} positionMs={player.positionMs} />
              {phase.kind === "challenge" ? (
                <ChallengeArea
                  s={s}
                  challenge={s.rhyme.challenges[phase.index]}
                  level={level}
                  recordedMs={recordedMs}
                  countdown={countdown}
                  choicesMode={choicesMode}
                  canPlayClip={hasAudio && challengeSynced(s.rhyme.challenges[phase.index])}
                  onMic={() => onMic(s.rhyme.challenges[phase.index])}
                  onRetry={() => {
                    setChoicesMode(false);
                    update(Engine.retry);
                  }}
                  onListenWithMe={() => playClip(s.rhyme.challenges[phase.index])}
                  onNext={goNext}
                  onFinishTogether={() => {
                    const ch = s.rhyme.challenges[phase.index];
                    if (challengeSynced(ch) && hasAudio && ch.gapStartMs != null) player.seekTo(ch.gapStartMs);
                    setChoicesMode(false);
                    update(Engine.finishTogether);
                  }}
                  onPickInstead={() => {
                    setCountdown(null);
                    setChoicesMode(true);
                    update(Engine.retry);
                  }}
                  onChoice={(picked) => update((st) => Engine.onResult(st, Engine.choiceResult(st, picked)))}
                  onReload={() => setReloadKey((k) => k + 1)}
                />
              ) : null}
            </>
          )}
        </div>
        {s && hasAudio && phase && phase.kind !== "intro" && phase.kind !== "completed" ? (
          <AudioFooter
            positionMs={player.positionMs}
            durationMs={player.durationMs}
            isPlaying={player.isPlaying}
            canToggle={phase.kind !== "challenge"}
            onToggle={() => (player.isPlaying ? player.pause() : player.play())}
            onReplay={() => {
              if (phase.kind === "challenge") {
                const ch = s.rhyme.challenges[phase.index];
                if (challengeSynced(ch)) playClip(ch);
              } else if (phase.kind === "learning" || phase.kind === "learned") {
                player.seekTo(0);
                player.play();
                update((st) => (st.phase.kind === "learned" ? Engine.startLearning(st) : st));
              } else {
                const start = Engine.currentChallenge(s)?.lineStartMs;
                if (start != null) {
                  player.seekTo(Math.max(0, start - RESUME_CONTEXT_MS));
                  player.play();
                }
              }
            }}
          />
        ) : null}
      </div>
      {phase?.kind === "completed" ? <Confetti /> : null}
    </Page>
  );
}

// ================================================================================================ panels

function SessionTopBar({ title, session, onBack }: { title: string; session: CatcherSessionState | null; onBack: () => void }) {
  const idx = session ? Engine.challengeIndex(session) : null;
  const total = session?.rhyme.challenges.length ?? 0;
  return (
    <div className="rh-topbar">
      <button type="button" className="k-iconbtn" aria-label={RhymeCatcherStrings.back()} onClick={onBack}>
        <Icons.Back />
      </button>
      <div style={{ flex: 1, minWidth: 0 }}>
        <h1>{title}</h1>
        {idx != null && total > 0 ? <p>{RhymeCatcherStrings.challengeOf(idx + 1, total)}</p> : null}
      </div>
      <BalanceChip />
    </div>
  );
}

function LoadingPanel({ animate }: { animate: boolean }) {
  return (
    <>
      <MascotSays text={RhymeCatcherStrings.loading()} animate={animate} />
      {[0, 1, 2, 3].map((i) => (
        <Skeleton key={i} height={26} style={{ borderRadius: 13 }} />
      ))}
    </>
  );
}

function IntroPanel({ rhyme, hasAudio, animate, resumable, onStart, onResume }: { rhyme: CatcherRhyme; hasAudio: boolean; animate: boolean; resumable: ActiveCatcherSession | null; onStart: () => void; onResume: () => void }) {
  return (
    <>
      <MascotSays text={RhymeCatcherStrings.hello()} animate={animate} />
      <RhymeArt category={rhyme.category} coverUrl={rhyme.coverImageUrl} className="rh-intro-art" iconSize={60} animate={animate} />
      <span className="k-chip rh-chip-static">{rhymeSynced(rhyme) && hasAudio ? RhymeCatcherStrings.synced() : RhymeCatcherStrings.guided()}</span>
      {!hasAudio ? <p className="rh-note rh-center">{RhymeCatcherStrings.noAudio()}</p> : null}
      {resumable ? (
        <>
          <Play3DButton onClick={onResume}>{RhymeCatcherStrings.continueSession()}</Play3DButton>
          <Play3DButton style={SecondaryStyle} onClick={onStart}>
            {RhymeCatcherStrings.startOver()}
          </Play3DButton>
        </>
      ) : (
        <Play3DButton onClick={onStart}>{hasAudio ? RhymeCatcherStrings.listen() : RhymeCatcherStrings.listenAndLearn()}</Play3DButton>
      )}
    </>
  );
}

/**
 * The lyric card. While teaching, all lines. While singing, each chosen line is replaced by a blank card: the current
 * one glows "🎤 YOUR TURN", later ones wait, caught ones show the line with a tick.
 */
function InteractiveLyrics({ s, positionMs, teaching = false }: { s: CatcherSessionState; positionMs: number; teaching?: boolean }) {
  const rhyme = s.rhyme;
  let currentWord = -1;
  if (rhymeSynced(rhyme) && positionMs >= 0) {
    for (let i = rhyme.words.length - 1; i >= 0; i--) {
      const st = rhyme.words[i].startMs;
      if (st != null && st <= positionMs) {
        currentWord = i;
        break;
      }
    }
  }
  const currentIndex = Engine.challengeIndex(s);
  return (
    <div className="rh-panel rh-lyricsbox">
      {rhyme.lines.map((line, li) => {
        const verse = li > 0 && rhyme.lines[li - 1].verse !== line.verse;
        const ch = teaching ? null : (rhyme.challenges.find((c) => c.line === li) ?? null);
        const outcome = ch ? s.outcomes[ch.index] : undefined;
        const done = outcome != null && (outcome.passed || outcome.assisted);
        const isCurrent = ch != null && ch.index === currentIndex && s.phase.kind === "challenge";
        const band = s.lastBand;
        const revealCurrent = isCurrent && band != null && (Engine.bandPassed(band) || band === "PatientTeaching" || Engine.offerGuidedFinish(s));
        if (ch == null || done || revealCurrent) {
          const idx = rangeIndices({ first: line.firstWord, last: line.lastWord });
          return (
            <p key={li} className={`rh-line ${verse ? "rh-line--verse" : ""}`}>
              {idx.map((wi, k) => {
                const w = rhyme.words[wi];
                const cls = ch != null && inRange(ch.words, wi) ? "rh-word--gap" : wi === currentWord ? "rh-word--now" : undefined;
                return (
                  <span key={wi}>
                    {k > 0 ? " " : ""}
                    <span className={cls}>{w.text}</span>
                  </span>
                );
              })}
              {done && outcome && !outcome.assisted ? <span className="rh-tick">{`  ✓ ${outcome.bestAccuracy}%`}</span> : null}
            </p>
          );
        }
        return <BlankCard key={li} rhyme={rhyme} ch={ch} isCurrent={isCurrent} verse={verse} />;
      })}
    </div>
  );
}

function BlankCard({ rhyme, ch, isCurrent, verse }: { rhyme: CatcherRhyme; ch: CatcherChallenge; isCurrent: boolean; verse: boolean }) {
  const line = rhyme.lines[ch.line];
  const before = rangeIndices({ first: line.firstWord, last: line.lastWord })
    .filter((i) => i < ch.words.first)
    .map((i) => rhyme.words[i].text)
    .join(" ");
  const reduced = useReducedMotion();
  return (
    <div
      className={`rh-blank ${isCurrent ? "rh-blank--now" : ""} ${verse ? "rh-line--verse" : ""}`}
      style={isCurrent && reduced ? { animation: "none" } : undefined}
      role="img"
      aria-label={isCurrent ? RhymeCatcherStrings.yourTurn() : RhymeCatcherStrings.somethingMissing()}
    >
      {before ? <span aria-hidden>{before} </span> : null}
      <span className="rh-blank__mark" aria-hidden>
        {isCurrent ? RhymeCatcherStrings.yourTurnBadge() : "♪ ______"}
      </span>
      {isCurrent ? (
        <span className="rh-blank__mark" aria-hidden>
          {"  " + "_".repeat(8)}
        </span>
      ) : null}
    </div>
  );
}

function MicIcon({ size = 40 }: { size?: number }) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} fill="none" stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" aria-hidden>
      <rect x="9" y="3" width="6" height="11" rx="3" fill="currentColor" />
      <path d="M5 11a7 7 0 0 0 14 0M12 18v3M8.5 21h7" />
    </svg>
  );
}

function MicButton({ listening, processing, enabled, level, onClick }: { listening: boolean; processing: boolean; enabled: boolean; level: number; onClick: () => void }) {
  const ring = listening ? 1 + Math.min(0.35, level * 1.2) : 1;
  return (
    <div className={`rh-mic ${listening ? "rh-mic--live" : ""}`}>
      {listening ? <span className="rh-mic__ring" style={{ transform: `scale(${ring})` }} aria-hidden /> : null}
      <button type="button" onClick={onClick} disabled={!enabled} aria-label={RhymeCatcherStrings.micButton()} aria-pressed={listening}>
        {processing ? <span className="rh-spinner" aria-hidden /> : listening ? <Icons.Pause size={40} /> : <MicIcon />}
      </button>
    </div>
  );
}

function LevelBars({ level }: { level: number }) {
  const weights = [0.5, 0.8, 1, 0.8, 0.5, 0.7, 0.9];
  return (
    <div className="rh-levels" aria-hidden>
      {weights.map((w, i) => (
        <span key={i} style={{ height: `${Math.max(4, Math.min(30, 4 + level * 60 * w))}px` }} />
      ))}
    </div>
  );
}

function ChallengeArea(props: {
  s: CatcherSessionState;
  challenge: CatcherChallenge;
  level: number;
  recordedMs: number;
  countdown: number | null;
  choicesMode: boolean;
  canPlayClip: boolean;
  onMic: () => void;
  onRetry: () => void;
  onListenWithMe: () => void;
  onNext: () => void;
  onFinishTogether: () => void;
  onPickInstead: () => void;
  onChoice: (picked: string[]) => void;
  onReload: () => void;
}) {
  const { s, challenge } = props;
  const result = s.lastResult;
  const band = s.lastBand;
  const passed = Engine.bandPassed(band) && result != null;
  return (
    <>
      <p className="rh-ctype">{RhymeCatcherStrings.challengeType(challenge.type)}</p>
      {props.choicesMode && result == null ? (
        <ChoicePanel s={s} challenge={challenge} onCheck={props.onChoice} />
      ) : result == null ? (
        <div className="rh-micarea">
          <MicButton
            listening={s.mic === "LISTENING"}
            processing={s.mic === "PROCESSING"}
            enabled={s.mic !== "PROCESSING" && s.mic !== "REQUESTING_PERMISSION"}
            level={props.level}
            onClick={props.onMic}
          />
          <div role="status" aria-live="polite" style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 6 }}>
            {props.countdown != null ? (
              <span className="rh-countdown">{RhymeCatcherStrings.countdown(props.countdown)}</span>
            ) : s.mic === "LISTENING" ? (
              <>
                <span style={{ fontWeight: 700, fontSize: 14 }}>
                  <span className="rh-recdot" aria-hidden />
                  {`${RhymeCatcherStrings.recording()} ${Math.floor(props.recordedMs / 1000)}s · ${RhymeCatcherStrings.tapToStop()}`}
                </span>
                <LevelBars level={props.level} />
              </>
            ) : s.mic === "PROCESSING" ? (
              <span>{RhymeCatcherStrings.processing()}</span>
            ) : s.mic === "ERROR" && s.notice ? (
              <>
                <span>{RhymeCatcherStrings.notice(s.notice)}</span>
                {s.notice === "MicDenied" ? <span className="rh-note">{RhymeCatcherStrings.micHelp()}</span> : null}
              </>
            ) : (
              <span className="rh-note">{RhymeCatcherStrings.tapToSing()}</span>
            )}
          </div>
          {s.mic === "ERROR" && s.notice === "RhymeChanged" ? (
            <Play3DButton style={SecondaryStyle} onClick={props.onReload} icon={false}>
              {RhymeCatcherStrings.reload()}
            </Play3DButton>
          ) : null}
          {/* Accessible fallback (no microphone / can't listen right now): tap the words instead. */}
          {s.mic !== "LISTENING" && s.mic !== "PROCESSING" ? (
            <Play3DButton style={SecondaryStyle} onClick={props.onPickInstead} icon={false}>
              {RhymeCatcherStrings.pickInstead()}
            </Play3DButton>
          ) : null}
        </div>
      ) : null}
      {result != null && band != null ? (
        <ResultPanel
          accuracy={result.accuracy}
          band={band}
          heard={result.heardText}
          words={result.words.map((w) => [w.expected, w.matched] as const)}
          expected={challenge.expectedText}
          passed={passed}
          canPlayClip={props.canPlayClip}
          offerGuidedFinish={Engine.offerGuidedFinish(s)}
          onNext={props.onNext}
          onRetry={props.onRetry}
          onListenWithMe={props.onListenWithMe}
          onFinishTogether={props.onFinishTogether}
        />
      ) : null}
    </>
  );
}

const cleanWord = (t: string) => t.replace(/^[,.!?;:"]+|[,.!?;:"]+$/g, "");

/** Fallback without the microphone: tap the missing words in order (plus a couple of words from other lines). */
function ChoicePanel({ s, challenge, onCheck }: { s: CatcherSessionState; challenge: CatcherChallenge; onCheck: (picked: string[]) => void }) {
  const rhyme = s.rhyme;
  const options = useMemo(() => {
    const idx = rangeIndices(challenge.words);
    const answer = idx.map((i) => cleanWord(rhyme.words[i].text));
    const answerKeys = new Set(idx.map((i) => rhyme.words[i].key));
    const seen = new Set<string>();
    const pool = rhyme.words
      .filter((w) => !answerKeys.has(w.key) && w.key.length > 2)
      .map((w) => cleanWord(w.text))
      .filter((t) => {
        const k = t.toLowerCase();
        if (seen.has(k)) return false;
        seen.add(k);
        return true;
      });
    return shuffled([...answer, ...shuffled(pool).slice(0, 2)]);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [challenge.index, rhyme.rhymeId]);
  const [picked, setPicked] = useState<number[]>([]);
  useEffect(() => setPicked([]), [challenge.index]);
  return (
    <div className="rh-panel rh-choice" style={styleVars(CatcherHeroStyle)}>
      <p style={{ margin: 0, fontSize: 15, fontWeight: 700 }}>{RhymeCatcherStrings.pickWords()}</p>
      <p className="rh-choice__picked" aria-live="polite">
        {picked.length ? picked.map((i) => options[i]).join(" ") : "…"}
      </p>
      <div className="rh-choice__options" role="group" aria-label={RhymeCatcherStrings.pickWords()}>
        {options.map((w, i) => (
          <Chip key={i} selected={picked.includes(i)} onClick={() => !picked.includes(i) && setPicked((p) => [...p, i])}>
            {w}
          </Chip>
        ))}
      </div>
      <div className="rh-row">
        <Play3DButton style={SecondaryStyle} onClick={() => setPicked([])} icon={false}>
          {RhymeCatcherStrings.clear()}
        </Play3DButton>
        <Play3DButton onClick={() => picked.length > 0 && onCheck(picked.map((i) => options[i]))} disabled={picked.length === 0} icon={false}>
          {RhymeCatcherStrings.check()}
        </Play3DButton>
      </div>
    </div>
  );
}

function ResultPanel(props: {
  accuracy: number;
  band: Engine.CatcherBand;
  heard: string;
  words: (readonly [string, boolean])[];
  expected: string;
  passed: boolean;
  canPlayClip: boolean;
  offerGuidedFinish: boolean;
  onNext: () => void;
  onRetry: () => void;
  onListenWithMe: () => void;
  onFinishTogether: () => void;
}) {
  const good = Engine.bandPassed(props.band);
  const style = good ? CatcherCardStyles[2] : CatcherCardStyles[1];
  const clue = props.expected.split(/\s+/).slice(0, 2).join(" ");
  return (
    <div className="rh-panel rh-result" style={styleVars(style)} role="status" aria-live="polite">
      <span className="rh-result__pct" style={{ color: good ? "var(--k-success)" : "var(--k-text-highlight)" }}>
        {props.accuracy}%
      </span>
      <span className="rh-result__band">{RhymeCatcherStrings.band(props.band)}</span>
      <GlowBar value={props.accuracy / 100} style={style} label={`${props.accuracy}%`} />
      {/* Each expected word: caught or still to learn (no red crosses). */}
      <p className="rh-result__words" style={{ margin: 0 }}>
        {props.words.map(([w, ok], i) => (
          <span key={i} className={ok ? "rh-ok" : "rh-learn"}>
            {i > 0 ? "  " : ""}
            {ok ? `✓ ${w}` : `♪ ${w}`}
          </span>
        ))}
      </p>
      {props.heard.trim() ? <span className="rh-small">{RhymeCatcherStrings.heard(props.heard)}</span> : null}
      {props.passed ? (
        <Play3DButton onClick={props.onNext}>{RhymeCatcherStrings.next()}</Play3DButton>
      ) : (
        <>
          {/* 50–74 %: a clue. Below 50 %: the line itself, to learn from. */}
          <span className="rh-learn" style={{ fontWeight: 700 }}>
            {props.band === "GuidedRetry" ? RhymeCatcherStrings.hintStartsWith(clue) : RhymeCatcherStrings.expectedIs(props.expected)}
          </span>
          {props.canPlayClip ? (
            <Play3DButton style={SecondaryStyle} onClick={props.onListenWithMe}>
              {RhymeCatcherStrings.singWithMe()}
            </Play3DButton>
          ) : null}
          <Play3DButton onClick={props.onRetry}>{RhymeCatcherStrings.singAgainTry()}</Play3DButton>
          {props.offerGuidedFinish ? (
            <>
              <span className="rh-small">{RhymeCatcherStrings.revealed()}</span>
              <Play3DButton style={CatcherCardStyles[0]} onClick={props.onFinishTogether}>
                {RhymeCatcherStrings.finishTogether()}
              </Play3DButton>
            </>
          ) : null}
        </>
      )}
    </div>
  );
}

/** Audio progress with pause / resume and replay. */
function AudioFooter({ positionMs, durationMs, isPlaying, canToggle, onToggle, onReplay }: { positionMs: number; durationMs: number; isPlaying: boolean; canToggle: boolean; onToggle: () => void; onReplay: () => void }) {
  const sec = (ms: number) => RhymeCatcherStrings.duration(Math.floor(ms / 1000));
  return (
    <div className="rh-footer">
      <button type="button" className="rh-plainbtn" onClick={onToggle} disabled={!canToggle} aria-label={isPlaying ? RhymeCatcherStrings.pause() : RhymeCatcherStrings.resume()}>
        {isPlaying ? <Icons.Pause size={22} /> : <Icons.Play size={22} />}
      </button>
      <GlowBar value={durationMs > 0 ? positionMs / durationMs : 0} />
      <span className="rh-footer__time">{`${sec(positionMs)}/${sec(durationMs)}`}</span>
      <button type="button" className="rh-plainbtn" onClick={onReplay} aria-label={RhymeCatcherStrings.replay()}>
        <Icons.Refresh size={22} />
      </button>
    </div>
  );
}

function CompletionPanel({
  s,
  result,
  rewardOutcome,
  animate,
  onSingAgain,
  onChooseAnother,
  onBackToRhymes,
}: {
  s: CatcherSessionState;
  result: CatcherResult | null;
  rewardOutcome: RewardOutcome | undefined;
  animate: boolean;
  onSingAgain: () => void;
  onChooseAnother: () => void;
  onBackToRhymes: () => void;
}) {
  const summary = Engine.summary(s);
  const stars = result?.stars ?? 0;
  return (
    <>
      <MascotSays text={RhymeCatcherStrings.allDone()} animate={animate} size={96} />
      <div className="rh-panel rh-done" style={styleVars(CatcherHeroStyle)}>
        <span className="rh-small" style={{ fontWeight: 700 }}>
          {RhymeCatcherStrings.totalScore()}
        </span>
        <span className="rh-done__score">{summary.score}%</span>
        <div className="rh-bigstars" role="img" aria-label={`${stars}/3 ★`}>
          {[0, 1, 2].map((i) => (
            <span key={i} className={i < stars ? "rh-star rh-star--on" : "rh-star"} style={{ animationDelay: `${i * 0.25}s` }} aria-hidden>
              ★
            </span>
          ))}
        </div>
        <div className="rh-stat">
          <span className="rh-small">{RhymeCatcherStrings.wordsCaughtLabel()}</span>
          <b>{RhymeCatcherStrings.wordsCaught(summary.correctWords, summary.totalWords)}</b>
        </div>
        <div className="rh-stat">
          <span className="rh-small">{RhymeCatcherStrings.challengesLabel()}</span>
          <b>{`${summary.challengesPassed} / ${summary.challengeCount}`}</b>
        </div>
        {result ? (
          <>
            <span className="rh-best">{result.beatPersonalBest ? RhymeCatcherStrings.newBest() : RhymeCatcherStrings.personalBest(result.personalBest)}</span>
            <RewardPanel outcome={rewardOutcome} />
          </>
        ) : null}
      </div>
      <Play3DButton onClick={onSingAgain}>{RhymeCatcherStrings.singAgain()}</Play3DButton>
      <Play3DButton style={CatcherCardStyles[0]} onClick={onChooseAnother}>
        {RhymeCatcherStrings.chooseAnother()}
      </Play3DButton>
      <Play3DButton style={SecondaryStyle} onClick={onBackToRhymes}>
        {RhymeCatcherStrings.backToRhymes()}
      </Play3DButton>
    </>
  );
}
