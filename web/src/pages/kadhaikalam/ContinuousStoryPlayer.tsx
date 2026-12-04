/**
 * The player for a கதை கேளு (Kathai Kelu) story: the whole tale as ONE continuous recording, as in the Android app's
 * continuous scene narration. The story's scenes are separate recordings in the library; here they play back to
 * back with no parts and no "Next": one progress bar and one running time for the whole story, ±10 seconds and
 * seeking anywhere across scenes.
 * Laid out like the எதிர் புதிர் player: the Tamixa opening first (TamixaIntro), then the cover across the whole box
 * with the title, the words being spoken as a one-line subtitle, and the player over its foot; at the end, "Play
 * again". Closes with the close button, Escape or a click outside.
 * Also plays the library's எதிர் புதிர் stories (`summaryStep`), like the site's own ones (StoryPopup): after the
 * opening, the story's title and summary over its picture with "Play the story", then the telling.
 */
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { createPortal } from "react-dom";
import {
  ArrowLeft,
  Pause,
  Play,
  RotateCcw,
  RotateCw,
  Sparkles,
  X,
} from "lucide-react";
import { TamixaIntro } from "../rashomon/StoryPopup";
import { subtitleLines, useLineChars } from "../rashomon/storyText";
import { segmentAudio, type PlaySegment, type PlayStory } from "./playStories";
import kathaiKeluPictures from "./kathaiKeluPictures.json";
import { SpokenLine } from "./SpokenLine";
import { StoryLight } from "./StoryLight";
import {
  STAGE_TRANSITIONS,
  transitionFor,
  useStageTransition,
  type StageTransition,
} from "../rashomon/stageTransition";
import "../rashomon/rashomon.css";
import "./playStory.css";
import "./learnStory.css";

type Scene = { id: string; text: string; src: string };

/** The story's one transition: the கதை கேளு stories (by title, in order) take the three in turn. */
function storyTransition(story: PlayStory): StageTransition {
  const titles = Object.keys(kathaiKeluPictures).sort();
  const at = titles.indexOf(story.title);
  return at >= 0
    ? STAGE_TRANSITIONS[at % STAGE_TRANSITIONS.length]
    : transitionFor(story.id);
}

function formatTime(seconds: number) {
  if (!Number.isFinite(seconds) || seconds < 0) return "0:00";
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${String(s).padStart(2, "0")}`;
}

/** The scenes in telling order: from the start, following each scene's next scene (no repeats). */
function storyScenes(story: PlayStory): Scene[] {
  const segs = story.graph.segments;
  const out: Scene[] = [];
  const seen = new Set<string>();
  let id: string | undefined = story.graph.startSegmentId;
  while (id && segs[id] && !seen.has(id)) {
    seen.add(id);
    const seg: PlaySegment = segs[id];
    const src = segmentAudio(seg);
    if (src) out.push({ id, text: (seg.text ?? "").trim(), src });
    id = seg.nextSegmentId ?? undefined;
  }
  return out;
}

/** Each scene's length (seconds), read from the recordings' headers; null until known. */
function useSceneLengths(scenes: Scene[]) {
  const [lengths, setLengths] = useState<(number | null)[]>(() =>
    scenes.map(() => null),
  );
  useEffect(() => {
    let alive = true;
    const probes = scenes.map((sc, i) => {
      const a = new Audio();
      a.preload = "metadata";
      a.onloadedmetadata = () => {
        if (!alive) return;
        setLengths((prev) => {
          const next = [...prev];
          next[i] = a.duration;
          return next;
        });
      };
      a.src = sc.src;
      return a;
    });
    return () => {
      alive = false;
      for (const a of probes) a.src = "";
    };
  }, [scenes]);
  return lengths;
}

export function ContinuousStoryPlayer({
  story,
  section,
  onClose,
  summaryStep = false,
}: {
  story: PlayStory;
  section: string;
  onClose: () => void;
  /** After the opening, show the title and summary with "Play the story" (as எதிர் புதிர் stories do). */
  summaryStep?: boolean;
}) {
  const scenes = useMemo(() => storyScenes(story), [story]);
  const lengths = useSceneLengths(scenes);
  const starts = useMemo(() => {
    const out: number[] = [];
    let t = 0;
    for (const len of lengths) {
      out.push(t);
      t += len ?? 0;
    }
    return out;
  }, [lengths]);
  const known = lengths.every((l) => l != null);
  const total = lengths.reduce<number>((n, l) => n + (l ?? 0), 0);

  const [step, setStep] = useState<"intro" | "summary" | "telling">("intro");
  const introDone = step === "telling";
  const [index, setIndex] = useState(0);
  const [local, setLocal] = useState(0); // seconds into the current scene
  const [playing, setPlaying] = useState(false);
  const [ended, setEnded] = useState(false);
  const [failed, setFailed] = useState(false);
  const audioRef = useRef<HTMLAudioElement>(null);
  const pendingSeek = useRef<number | null>(null);
  const wantPlay = useRef(true);
  const closeRef = useRef<HTMLButtonElement>(null);
  const stageRef = useRef<HTMLDivElement>(null);
  const lineChars = useLineChars(stageRef);

  const scene = scenes[index];
  const time = (starts[index] ?? 0) + local;

  // Escape closes; the page behind stays still; focus starts on the close button.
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
    };
  }, [onClose]);

  /** Go to a point in the whole story (seconds), across scenes. */
  const seekTo = useCallback(
    (to: number) => {
      const t = Math.min(Math.max(to, 0), Math.max(total - 0.05, 0));
      let i = 0;
      while (
        i + 1 < scenes.length &&
        starts[i + 1] <= t &&
        lengths[i + 1] != null
      )
        i++;
      const into = t - (starts[i] ?? 0);
      setEnded(false);
      if (i === index) {
        if (audioRef.current) audioRef.current.currentTime = into;
        setLocal(into);
      } else {
        wantPlay.current = playing || wantPlay.current;
        pendingSeek.current = into;
        setLocal(into);
        setIndex(i);
      }
    },
    [index, lengths, playing, scenes.length, starts, total],
  );

  const toggle = () => {
    const a = audioRef.current;
    if (!a) return;
    if (ended) {
      playAgain();
      return;
    }
    if (a.paused) a.play().catch(() => setFailed(true));
    else a.pause();
  };

  const playAgain = () => {
    setEnded(false);
    wantPlay.current = true;
    pendingSeek.current = 0;
    setLocal(0);
    if (index === 0 && audioRef.current) {
      audioRef.current.currentTime = 0;
      audioRef.current.play().catch(() => {});
    } else setIndex(0);
  };

  // The words being spoken, one line at a time: each sentence of the scene gets its share of the scene's length.
  const lines = useMemo(() => {
    const len = lengths[index];
    const text = (scene?.text ?? "").replace(/\s+/g, " ").trim();
    if (!text || !len) return [];
    const sentences = text.split(/(?<=[.!?])\s+/).filter(Boolean);
    const letters = sentences.reduce((n, t) => n + t.length, 0) || 1;
    let at = 0;
    const parts = sentences.map((t) => {
      const start = at;
      at += (len * t.length) / letters;
      return { start, end: at, text: t };
    });
    return subtitleLines(parts, lineChars);
  }, [scene, lengths, index, lineChars]);
  const subtitle = ended
    ? undefined
    : [...lines].reverse().find((l) => l.start <= local + 0.05);

  const cover = story.cover;
  // Each scene's own picture (made for the story, by story title); the cover where a scene has none.
  const pictures: Record<string, string> =
    (kathaiKeluPictures as Record<string, Record<string, string>>)[
      story.title
    ] ?? {};
  const stagePictures = [
    ...new Set([
      ...(cover ? [cover] : []),
      ...scenes.map((s) => pictures[s.id]).filter(Boolean),
    ]),
  ];
  const shown = (scene && pictures[scene.id]) || cover;
  // How the picture changes (stageTransition.ts): the story's one transition, from the next side each time.
  const { classFor: pictureClass } = useStageTransition(
    shown,
    storyTransition(story),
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
        aria-labelledby="cp-title"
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
        {step === "summary" ? (
          <div className="rs-select rs-select--solo">
            <header
              className="rs-select-head"
              style={cover ? { backgroundImage: `url(${cover})` } : undefined}
            >
              <div className="rs-select-head-text">
                <p className="rs-popup-kicker" lang="ta">
                  {section}
                </p>
                <h2 id="cp-title" className="rs-popup-title" lang={story.lang}>
                  {story.title}
                </h2>
                {story.summary ? (
                  <p className="rs-popup-summary" lang={story.lang}>
                    {story.summary}
                  </p>
                ) : null}
              </div>
            </header>
            <div className="rs-select-foot">
              <p className="rs-select-intro">
                Everyone tells the story their own way. Listen to every side,
                then decide what really happened.
              </p>
              <button
                type="button"
                className="rs-start"
                onClick={() => {
                  wantPlay.current = true;
                  setStep("telling");
                }}
              >
                <Play size={20} fill="currentColor" aria-hidden /> Play the
                story
              </button>
            </div>
          </div>
        ) : !introDone ? (
          <TamixaIntro
            title={story.title}
            lang={story.lang}
            pictures={[
              ...scenes.map((s) => pictures[s.id]).filter(Boolean),
              ...(cover ? [cover] : []),
            ]}
            titleId="cp-title"
            onDone={() => setStep(summaryStep ? "summary" : "telling")}
          />
        ) : (
          <div className="rs-telling">
            <div
              ref={stageRef}
              className={`rs-stage${playing ? " is-playing" : ""}`}
            >
              {stagePictures.map((src) => (
                <img
                  key={src}
                  src={src}
                  alt=""
                  aria-hidden
                  className={pictureClass(src)}
                />
              ))}
              <StoryLight />
              <div className="rs-stage-top">
                {summaryStep ? (
                  <button
                    type="button"
                    className="rs-popup-back"
                    onClick={() => {
                      audioRef.current?.pause();
                      setStep("summary");
                    }}
                  >
                    <ArrowLeft size={18} aria-hidden /> Back
                  </button>
                ) : null}
                <p className="ps-kicker" lang="ta">
                  {section}
                </p>
                <h2
                  id="cp-title"
                  className="rs-popup-title rs-telling-title"
                  lang={story.lang}
                >
                  {story.title}
                </h2>
              </div>
              {ended ? (
                <section className="ps-ending cp-ending" aria-label="The end">
                  <Sparkles size={34} className="ps-ending-icon" aria-hidden />
                  <p className="ps-ending-kicker">The end</p>
                  <div className="ps-ending-actions">
                    <button
                      type="button"
                      className="rs-start"
                      onClick={playAgain}
                    >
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
              ) : null}
              <div className="rs-stage-bottom">
                {subtitle ? (
                  <SpokenLine
                    line={subtitle}
                    time={local}
                    lang={story.lang}
                    lineKey={`line-${index}-${subtitle.start}`}
                  />
                ) : null}
                {!scene || failed ? (
                  <p className="rs-popup-soon" role="status">
                    {failed
                      ? "We couldn't play this recording. Please try again later."
                      : "The recording is coming soon."}
                  </p>
                ) : (
                  <div className="rs-player">
                    <audio
                      ref={audioRef}
                      key={scene.id}
                      src={scene.src}
                      preload="auto"
                      onLoadedMetadata={(e) => {
                        const a = e.currentTarget;
                        if (pendingSeek.current != null) {
                          a.currentTime = pendingSeek.current;
                          pendingSeek.current = null;
                        }
                        if (wantPlay.current) a.play().catch(() => {});
                      }}
                      onTimeUpdate={(e) =>
                        setLocal(e.currentTarget.currentTime)
                      }
                      onPlay={() => {
                        wantPlay.current = true;
                        setPlaying(true);
                      }}
                      onPause={(e) => {
                        if (!e.currentTarget.ended) wantPlay.current = false;
                        setPlaying(false);
                      }}
                      onEnded={() => {
                        if (index + 1 < scenes.length) {
                          wantPlay.current = true;
                          pendingSeek.current = 0;
                          setLocal(0);
                          setIndex(index + 1);
                        } else {
                          setPlaying(false);
                          setEnded(true);
                        }
                      }}
                      onError={() => setFailed(true)}
                    />
                    <input
                      type="range"
                      className="rs-seek"
                      min={0}
                      max={total || 0}
                      step={0.1}
                      value={Math.min(time, total || 0)}
                      disabled={!known}
                      style={
                        {
                          "--rs-seek-fill": `${total ? (Math.min(time, total) / total) * 100 : 0}%`,
                        } as React.CSSProperties
                      }
                      onChange={(e) => seekTo(Number(e.target.value))}
                      aria-label="Position in the story"
                      aria-valuetext={`${formatTime(time)} of ${formatTime(total)}`}
                    />
                    <span className="rs-time rs-time--now" aria-hidden>
                      {formatTime(time)}
                    </span>
                    <div className="rs-controls">
                      <button
                        type="button"
                        className="rs-skip"
                        onClick={() => seekTo(time - 10)}
                        aria-label="Back 10 seconds"
                      >
                        <RotateCcw size={22} aria-hidden />
                      </button>
                      <button
                        type="button"
                        className="rs-play"
                        onClick={toggle}
                        aria-label={playing ? "Pause" : "Play"}
                      >
                        {playing ? (
                          <Pause size={26} fill="currentColor" aria-hidden />
                        ) : (
                          <Play size={26} fill="currentColor" aria-hidden />
                        )}
                      </button>
                      <button
                        type="button"
                        className="rs-skip"
                        onClick={() => seekTo(time + 10)}
                        disabled={!known}
                        aria-label="Forward 10 seconds"
                      >
                        <RotateCw size={22} aria-hidden />
                      </button>
                    </div>
                    <span className="rs-time rs-time--total" aria-hidden>
                      {known ? formatTime(total) : "…"}
                    </span>
                  </div>
                )}
              </div>
            </div>
          </div>
        )}
      </div>
    </div>,
    document.body,
  );
}
