/**
 * The player for a Learn with Tamixa story (கதையோடு விளையாடு), following the Android app, laid out like the
 * எதிர் புதிர் player: the picture across the whole box, the words as a one-line subtitle and a see-through player
 * over its foot; the task opens in a panel under the picture.
 * 0. The Tamixa opening (TamixaIntro, as in எதிர் புதிர்) with the story's pictures; it moves on by itself, or with "Skip";
 * 1. a scene is narrated, its pictures changing as it goes;
 * 2. Tamixa's doubt and the narrator's answer, when the scene has them;
 * 3. Tamixa hands over the scene's task (LearnActivity); a wrong try plays her hint and the task stays open;
 * 4. done: confetti and a star (Celebration) with her praise, then the next scene;
 * at the end, the story's reward message ({count} of {total} tasks right the first time) and "Play again".
 * It plays on by itself from line to line (no "Next") and stops only for a task. Closes with the close button,
 * Escape or a click outside.
 */
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { RotateCcw, Sparkles, X } from "lucide-react";
import { resolveCoverUrl } from "../../lib/api";
import { Player, TamixaIntro } from "../rashomon/StoryPopup";
import { subtitleLines, useLineChars } from "../rashomon/storyText";
import { LearnActivity } from "./LearnActivity";
import { segmentAudio, type PlaySegment, type PlayStory } from "./playStories";
import { SpokenLine } from "./SpokenLine";
import { transitionFor, useStageTransition } from "../rashomon/stageTransition";
import { StoryLight } from "./StoryLight";
import { ConfettiBurst, StarAward } from "./Celebration";
import "../rashomon/rashomon.css";
import "./playStory.css";
import "./learnStory.css";

type Mode = "listen" | "task" | "praise" | "end";

/** The lines of one scene, in order: the scene, Tamixa's doubt, the answer, then the task's handover. */
function sceneSteps(sceneId: string, seg: PlaySegment | undefined): string[] {
  if (!seg) return [];
  return [
    sceneId,
    seg.doubtSegmentId,
    seg.explainSegmentId,
    seg.activitySegmentId,
  ].filter((id): id is string => Boolean(id));
}

export function LearnStoryPlayer({
  story,
  section,
  onClose,
}: {
  story: PlayStory;
  section: string;
  onClose: () => void;
}) {
  const { graph } = story;
  const segs = graph.segments;
  const [sceneId, setSceneId] = useState(graph.startSegmentId);
  const [step, setStep] = useState(0);
  const [mode, setMode] = useState<Mode>("listen");
  const [run, setRun] = useState(0);
  const [time, setTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [retryLine, setRetryLine] = useState<string | null>(null);
  const [missedThisTask, setMissedThisTask] = useState(false);
  const [firstTry, setFirstTry] = useState(0);
  const [introDone, setIntroDone] = useState(false);
  // The celebration for a solved task (a new number replays the confetti), and whether its star was earned.
  const [celebration, setCelebration] = useState(0);
  const [starEarned, setStarEarned] = useState(false);
  const closeRef = useRef<HTMLButtonElement>(null);
  const hintAudio = useRef<HTMLAudioElement | null>(null);

  const scene = segs[sceneId];
  const steps = sceneSteps(sceneId, scene);
  const lineId =
    mode === "praise"
      ? segs[steps[steps.length - 1]]?.activity?.doneSegmentId
      : steps[step];
  const line = lineId ? segs[lineId] : undefined;
  const task = mode === "task" ? segs[steps[step]]?.activity : undefined;
  // The opening's montage: the story's scene pictures, then its cover.
  const introPictures = useMemo(
    () =>
      [
        ...Object.values(segs).flatMap((s) =>
          (s.pictures ?? []).map((p) => p.imageUrl),
        ),
        story.cover,
      ]
        .map((u) => resolveCoverUrl(u || null))
        .filter((u): u is string => Boolean(u)),
    [segs, story.cover],
  );
  const totalTasks = useMemo(
    () => Object.values(segs).filter((s) => s.activity).length,
    [segs],
  );

  // Escape closes; the page behind stays still; focus starts on the close button; a hint stops on close.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    closeRef.current?.focus();
    return () => {
      window.removeEventListener("keydown", onKey);
      document.body.style.overflow = prevOverflow;
      hintAudio.current?.pause();
    };
  }, [onClose]);

  const restartLine = () => {
    setRun((r) => r + 1);
    setTime(0);
    setDuration(0);
    setRetryLine(null);
  };

  /** The scene's lines are over: the next scene, or the end. */
  const nextScene = useCallback(() => {
    const next = scene?.nextSegmentId;
    if (next && segs[next]) {
      setSceneId(next);
      setStep(0);
      setMode("listen");
    } else {
      setMode("end");
    }
    setRun((r) => r + 1);
    setTime(0);
    setDuration(0);
    setRetryLine(null);
  }, [scene, segs]);

  /** The line finished (or "Next"): the scene's next line, its task, or the next scene. */
  const lineOver = useCallback(() => {
    if (mode === "praise") return nextScene();
    if (mode !== "listen") return;
    const n = step + 1;
    if (n >= steps.length) return nextScene();
    setStep(n);
    setMode(segs[steps[n]]?.activity ? "task" : "listen");
    setMissedThisTask(false);
    setRun((r) => r + 1);
    setTime(0);
    setDuration(0);
  }, [mode, step, steps, segs, nextScene]);

  // The story moves on by itself (there is no "Next"): a line with no recording, or one that cannot be played, shows
  // its words for a reading time and then moves on, so the story never gets stuck.
  const [failedRun, setFailedRun] = useState<number | null>(null);
  const silent =
    introDone &&
    !task &&
    mode !== "end" &&
    (!segmentAudio(line) || failedRun === run);
  useEffect(() => {
    if (!silent) return;
    const words = (line?.text ?? "").split(/\s+/).filter(Boolean).length;
    const t = window.setTimeout(lineOver, Math.max(3000, words * 450));
    return () => window.clearTimeout(t);
  }, [silent, run, line, lineOver]);

  const taskDone = () => {
    hintAudio.current?.pause();
    if (!missedThisTask) setFirstTry((n) => n + 1);
    setStarEarned(!missedThisTask);
    setCelebration((n) => n + 1);
    const praise = segs[steps[step]]?.activity?.doneSegmentId;
    if (praise && segs[praise]) {
      setMode("praise");
      restartLine();
    } else {
      nextScene();
    }
  };

  const taskWrong = () => {
    setMissedThisTask(true);
    const retryId = segs[steps[step]]?.activity?.retrySegmentId;
    const retry = retryId ? segs[retryId] : undefined;
    if (!retry) return;
    setRetryLine(retry.text ?? null);
    const src = segmentAudio(retry);
    if (src) {
      hintAudio.current?.pause();
      const a = new Audio(src);
      hintAudio.current = a;
      a.play().catch(() => {});
    }
  };

  const playAgain = () => {
    setSceneId(graph.startSegmentId);
    setStep(0);
    setMode("listen");
    setFirstTry(0);
    restartLine();
  };

  // The picture: the scene's pictures follow its narration; a task shows its own picture; otherwise the scene's last.
  const pictures = scene?.pictures ?? [];
  const sceneFraction =
    mode === "listen" && step === 0 && duration > 0 ? time / duration : 1;
  const scenePicture =
    [...pictures].reverse().find((p) => (p.at ?? 0) <= sceneFraction + 0.001) ??
    pictures[0];
  const picture = resolveCoverUrl(
    (task?.imageUrl ?? scenePicture?.imageUrl) || story.cover || null,
  );

  // Who says the line: its first speaker (the narrator, with no name, on scenes).
  // The words being spoken, one line at a time: each sentence gets its share of the recording (by length),
  // split into lines that fit across the picture.
  const stageRef = useRef<HTMLDivElement>(null);
  const lineChars = useLineChars(stageRef);
  const lines = useMemo(() => {
    const text = (line?.text ?? "").replace(/\s+/g, " ").trim();
    if (!text || duration <= 0) return [];
    const sentences = text.split(/(?<=[.!?])\s+/).filter(Boolean);
    const total = sentences.reduce((n, t) => n + t.length, 0) || 1;
    let at = 0;
    const parts = sentences.map((t) => {
      const start = at;
      at += (duration * t.length) / total;
      return { start, end: at, text: t };
    });
    return subtitleLines(parts, lineChars);
  }, [line, duration, lineChars]);
  const subtitle = [...lines].reverse().find((l) => l.start <= time + 0.05);
  const speaker = graph.characters?.find((c) => c.id === line?.speakers?.[0]);
  const speakerPic = speaker?.imageUrl
    ? resolveCoverUrl(speaker.imageUrl)
    : null;
  const reward = (graph.reward?.message ?? "")
    .replace("{count}", String(firstTry))
    .replace("{total}", String(totalTasks));

  // How the picture changes (stageTransition.ts): the story's one transition, from the next side each time; the
  // picture before stays underneath meanwhile.
  const { classFor: pictureClass, before: pictureBefore } = useStageTransition(
    picture,
    transitionFor(story.id),
  );

  return createPortal(
    <div className="dh rs-popup-backdrop" onClick={onClose}>
      <div
        className={
          introDone
            ? "rs-popup ps-popup lp-popup rs-popup--telling"
            : "rs-popup"
        }
        role="dialog"
        aria-modal="true"
        aria-labelledby="lp-title"
        onClick={(e) => e.stopPropagation()}
      >
        <button
          ref={closeRef}
          type="button"
          className="rs-popup-close"
          onClick={onClose}
          aria-label="Close"
        >
          <X size={22} aria-hidden />
        </button>
        {!introDone ? (
          <TamixaIntro
            title={story.title}
            lang={story.lang}
            pictures={introPictures}
            titleId="lp-title"
            onDone={() => setIntroDone(true)}
          />
        ) : mode === "end" ? (
          <>
            <header className="ps-head">
              <p className="ps-kicker" lang="ta">
                {section}
              </p>
              <h2 id="lp-title" className="ps-title" lang={story.lang}>
                {story.title}
              </h2>
            </header>
            <section className="ps-ending" aria-label="The end">
              <Sparkles size={34} className="ps-ending-icon" aria-hidden />
              <p className="ps-ending-kicker">Story complete!</p>
              {reward ? (
                <h3 className="ps-ending-title lp-reward" lang={story.lang}>
                  {reward}
                </h3>
              ) : null}
              <div className="ps-ending-actions">
                <button type="button" className="rs-start" onClick={playAgain}>
                  <RotateCcw size={18} aria-hidden /> Play again
                </button>
                <button
                  type="button"
                  className="ps-secondary"
                  onClick={onClose}
                >
                  Close
                </button>
              </div>
            </section>
          </>
        ) : (
          <div className="rs-telling">
            {/* The picture across the whole box; the title and speaker on top, the words and the player over its foot. */}
            <div
              ref={stageRef}
              className={`rs-stage is-playing${task ? " lp-stage--task" : ""}`}
            >
              {pictureBefore ? (
                <img
                  key={pictureBefore}
                  src={pictureBefore}
                  alt=""
                  aria-hidden
                  className={pictureClass(pictureBefore)}
                />
              ) : null}
              {picture ? (
                <img
                  key={picture}
                  src={picture}
                  alt=""
                  aria-hidden
                  className={pictureClass(picture)}
                />
              ) : null}
              <StoryLight />
              {mode === "praise" && celebration > 0 ? (
                <>
                  <ConfettiBurst key={`confetti-${celebration}`} />
                  <StarAward key={`star-${celebration}`} earned={starEarned} />
                </>
              ) : null}
              <div className="rs-stage-top">
                <p className="ps-kicker" lang="ta">
                  {section}
                </p>
                <h2
                  id="lp-title"
                  className="rs-popup-title rs-telling-title"
                  lang={story.lang}
                >
                  {story.title}
                </h2>
                {speaker ? (
                  <p className="lp-speaker">
                    {speakerPic ? <img src={speakerPic} alt="" /> : null}
                    <span lang={story.lang}>{speaker.name}</span>
                  </p>
                ) : null}
              </div>
              <div className="rs-stage-bottom">
                {silent ? (
                  <p className="lp-silent-line" lang={story.lang}>
                    {line?.text}
                  </p>
                ) : subtitle ? (
                  <SpokenLine
                    line={subtitle}
                    time={time}
                    lang={story.lang}
                    lineKey={`line-${run}-${subtitle.start}`}
                  />
                ) : null}
                {silent ? null : (
                  <Player
                    key={`player-${run}`}
                    src={segmentAudio(line) ?? undefined}
                    autoPlay
                    onEnded={lineOver}
                    onTime={setTime}
                    onDuration={setDuration}
                    onFailed={() => setFailedRun(run)}
                  />
                )}
              </div>
            </div>
            {task ? (
              <div className="lp-task">
                {retryLine ? (
                  <p className="lp-retry" role="status" lang={story.lang}>
                    {retryLine}
                  </p>
                ) : null}
                <LearnActivity
                  key={`${sceneId}-${run}`}
                  activity={task}
                  lang={story.lang}
                  onDone={taskDone}
                  onWrong={taskWrong}
                />
              </div>
            ) : null}
          </div>
        )}
      </div>
    </div>,
    document.body,
  );
}
