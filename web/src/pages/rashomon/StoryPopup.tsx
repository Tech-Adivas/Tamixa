/**
 * The pop-up for an Ethir Puthir story: a wide panel that fits the screen, in three steps.
 * 0. The opening (TamixaIntro), like a film studio's logo: a flipping montage of the story's pictures,
 *    TAMIXA through it, then the logo and the Tamixa guide; it moves on by itself, or with "Skip".
 * 1. The characters in this story: the story's title and summary over its picture, then each character
 *    (full-body picture, name, who they are, a line about them) — an introduction, nothing to choose —
 *    and a "Play the story" button.
 * 2. The story, told once from start to finish (StoryTelling): the picture across the whole box, the player
 *    below it; the opening, every character's side in turn, then the ending.
 * Closes with the close button, Escape or a click outside; the page behind does not scroll while it is open.
 * Drawn straight into <body> (a portal) so it covers the whole page, top bar included.
 */
import { useEffect, useMemo, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowLeft,
  Pause,
  Play,
  RotateCcw,
  RotateCw,
  Users,
  X,
} from "lucide-react";
import { transitionFor, useStageTransition } from "./stageTransition";
import type { RashomonCharacter, RashomonStory } from "./storyData";
import { paragraphs, subtitleLines, useLineChars } from "./storyText";
import { SpokenLine } from "../kadhaikalam/SpokenLine";

function formatTime(seconds: number) {
  if (!Number.isFinite(seconds) || seconds < 0) return "0:00";
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s.toString().padStart(2, "0")}`;
}

/** A character's portrait, or their first letter in a gold circle until the portrait arrives. */
export function Portrait({
  character,
  className,
}: {
  character: RashomonCharacter;
  className: string;
}) {
  return character.image ? (
    <img className={className} src={character.image} alt="" />
  ) : (
    <span className={`${className} rs-portrait--letter`} aria-hidden>
      {character.name.charAt(0)}
    </span>
  );
}

/** The characters of a story, introduced side by side. */
export function CastList({ story }: { story: RashomonStory }) {
  return (
    <ul className="rs-cast" aria-label="Characters in this story">
      {story.characters.map((c, i) => (
        <li key={c.id} className="rs-cast-card">
          <span
            className="rs-cast-stage"
            style={{ animationDelay: `${i * -0.7}s` }}
            aria-hidden
          >
            {c.figure ? (
              <img className="rs-cast-img" src={c.figure} alt="" />
            ) : (
              <Portrait character={c} className="rs-cast-portrait" />
            )}
          </span>
          <span className="rs-cast-plate">
            <strong className="rs-cast-name" lang={story.lang}>
              {c.name}
            </strong>
            <span className="rs-cast-role" lang={story.lang}>
              {c.role}
            </span>
            <span className="rs-cast-intro" lang={story.lang}>
              {c.intro}
            </span>
          </span>
        </li>
      ))}
    </ul>
  );
}

export function StoryPopup({
  story,
  image,
  onClose,
}: {
  story: RashomonStory;
  image: string;
  onClose: () => void;
}) {
  const reduced = useReducedMotion();
  const closeRef = useRef<HTMLButtonElement>(null);
  const [step, setStep] = useState<"intro" | "cast" | "telling">("intro");
  const playing = step === "telling";
  // A story told by one narrator (no characters, e.g. Ethirneechal): the intro screen shows only its title and
  // summary over the picture, then "Play the story" (no character list).
  const hasCast = story.characters.length > 0;
  // The opening's montage: the story's scene pictures, then its cover.
  const introPictures = useMemo(
    () =>
      [
        ...(story.timeline?.full?.scenes ?? []).map((sc) => sc.image),
        story.image,
      ].filter((f): f is string => Boolean(f)),
    [story],
  );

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

  return createPortal(
    <div className="dh rs-popup-backdrop" onClick={onClose}>
      <motion.div
        className={`rs-popup${playing ? " rs-popup--telling" : ""}`}
        role="dialog"
        aria-modal="true"
        aria-labelledby="rs-popup-title"
        onClick={(e) => e.stopPropagation()}
        {...(reduced
          ? {}
          : {
              initial: { opacity: 0, y: 30, scale: 0.96 },
              animate: { opacity: 1, y: 0, scale: 1 },
              transition: { duration: 0.35, ease: [0.16, 1, 0.3, 1] },
            })}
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
        {step === "intro" ? (
          <TamixaIntro
            title={story.title}
            lang={story.lang}
            pictures={introPictures}
            onDone={() => setStep("cast")}
          />
        ) : playing ? (
          <StoryTelling
            story={story}
            image={image}
            autoPlay
            onBack={() => setStep("cast")}
            backLabel={hasCast ? "The characters" : "Back"}
          />
        ) : (
          <div className={`rs-select${hasCast ? "" : " rs-select--solo"}`}>
            <header
              className="rs-select-head"
              style={{ backgroundImage: `url(${image})` }}
            >
              <div className="rs-select-head-text">
                {hasCast ? (
                  <p className="rs-popup-kicker">
                    <Users size={16} aria-hidden /> The characters in this story
                  </p>
                ) : null}
                <h2
                  id="rs-popup-title"
                  className="rs-popup-title"
                  lang={story.lang}
                >
                  {story.title}
                </h2>
                <p className="rs-popup-summary" lang={story.lang}>
                  {story.summary}
                </p>
              </div>
            </header>
            {hasCast ? <CastList story={story} /> : null}
            <div className="rs-select-foot">
              {hasCast ? (
                <p className="rs-select-intro">
                  Each of them tells the story their own way. Listen to all of
                  them, then decide what really happened.
                </p>
              ) : null}
              <button
                type="button"
                className="rs-start"
                onClick={() => setStep("telling")}
              >
                <Play size={20} fill="currentColor" aria-hidden /> Play the
                story
              </button>
            </div>
          </div>
        )}
      </motion.div>
    </div>,
    document.body,
  );
}

/** How long the Tamixa intro stays before the characters appear (ms). */
const INTRO_MS = 4600;
/** The opening's sound: "Royal fanfare" (made by tools/make_intro_choices.py, choice 2; 4.6 s). */
const INTRO_SOUND = "/kadhaikalam/intro-sound.mp3";
/** The opening's beats (ms): the montage flips, the word appears through it, the logo lands, the guide steps in. */
const BEAT = { frame: 120, word: 700, logo: 2000, guide: 2450 };

/**
 * The opening, like a film studio's logo: the story's pictures flip past fast; TAMIXA appears huge with the
 * pictures showing through its letters; then the montage cuts away and the word lands in cream letters
 * with a flash; the Tamixa guide steps in beside it. Moves on to the
 * characters by itself, or with "Skip". The story's title is there for screen readers only. Under reduced
 * motion: the finished logo and the guide, still.
 */
export function TamixaIntro({
  title,
  lang,
  pictures,
  titleId = "rs-popup-title",
  onDone,
}: {
  /** The story's title (for screen readers). */
  title: string;
  lang?: string;
  /** The story's pictures for the montage (up to ten are used). */
  pictures: string[];
  /** The id of the hidden title, which names the dialog. */
  titleId?: string;
  onDone: () => void;
}) {
  const reduced = useReducedMotion();
  const done = useRef(onDone);
  useEffect(() => {
    done.current = onDone;
  }, [onDone]);

  // The montage: the story's pictures, up to ten.
  const frames = useMemo(
    () => [...new Set(pictures.filter(Boolean))].slice(0, 10),
    // A new array with the same pictures is the same montage.
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [pictures.join("|")],
  );
  const [elapsed, setElapsed] = useState(reduced ? BEAT.guide : 0);

  // The opening's sound (timed to its beats: the timpani build-up, the fanfare as the logo lands, the final
  // chord as the guide steps in).
  // It starts with the opening (the visitor has just clicked the story, so the browser allows it) and stops
  // when the opening ends early (Skip or close).
  useEffect(() => {
    const sound = new Audio(INTRO_SOUND);
    sound.volume = 0.9;
    try {
      sound.play()?.catch(() => {});
    } catch {
      // No sound where audio can't play; the opening still runs.
    }
    return () => sound.pause();
  }, []);

  useEffect(() => {
    // Load the pictures before they flash past.
    for (const src of frames) new Image().src = src;
    const t = window.setTimeout(() => done.current(), INTRO_MS);
    if (reduced) return () => window.clearTimeout(t);
    const start = performance.now();
    const tick = window.setInterval(() => {
      const ms = performance.now() - start;
      setElapsed(ms);
      if (ms > BEAT.guide) window.clearInterval(tick);
    }, 40);
    return () => {
      window.clearTimeout(t);
      window.clearInterval(tick);
    };
  }, [frames, reduced]);

  const logo = elapsed >= BEAT.logo;
  const frame = frames.length
    ? frames[Math.floor(elapsed / BEAT.frame) % frames.length]
    : undefined;
  // The letters show a different picture from the one behind, so the word stands out.
  const letterFrame = frames.length
    ? frames[
        (Math.floor(elapsed / BEAT.frame) + Math.ceil(frames.length / 2)) %
          frames.length
      ]
    : undefined;
  const showWord = elapsed >= BEAT.word;

  return (
    <div
      className={`rs-intro rs-mv${logo ? " is-logo" : ""}${showWord ? " has-word" : ""}`}
    >
      <h2 id={titleId} className="visually-hidden" lang={lang}>
        {title}
      </h2>
      {!logo && frame ? (
        <div className="rs-mv-montage" aria-hidden>
          <img key={Math.floor(elapsed / BEAT.frame)} src={frame} alt="" />
        </div>
      ) : null}
      <div className="rs-mv-row">
        <img
          className={`rs-intro-guide rs-mv-guide${elapsed >= BEAT.guide ? " is-in" : ""}`}
          src="/tamixa-guide.png"
          alt="The Tamixa guide"
        />
        <div
          className={`rs-mv-box${logo ? " is-on" : ""}${showWord ? " is-shown" : ""}`}
        >
          <p
            className="rs-intro-brand rs-mv-word"
            aria-label="Tamixa"
            style={
              !logo && letterFrame
                ? { backgroundImage: `url(${letterFrame})` }
                : undefined
            }
          >
            <span aria-hidden>TAMIXA</span>
          </p>
        </div>
      </div>
      <button type="button" className="rs-intro-skip" onClick={onDone}>
        Skip
      </button>
    </div>
  );
}

/** The last item whose `start` has passed (items sorted by `start`). */
function current<T extends { start: number }>(
  items: T[],
  time: number,
): T | undefined {
  let found: T | undefined;
  for (const item of items) {
    if (item.start <= time + 0.05) found = item;
    else break;
  }
  return found;
}

/**
 * The story told once. The picture fills the whole width of the box: the scenes change as the story goes
 * (each fades in at its paragraph and slowly pans and zooms while the recording plays; still under reduced
 * motion), with the title on top. Over the bottom of the picture, on a see-through shade: the words being
 * spoken as a one-line subtitle, the position line, and the controls in the centre. With `showText` (the
 * story's page), below the picture, the whole story's words (opening, each side under its heading, ending) under "Read the story",
 * the paragraph being read highlighted and kept in view. `onBack` adds a "← The characters" button (in the pop-up; `backLabel` changes its words).
 */
export function StoryTelling({
  story,
  image,
  autoPlay = false,
  showText = false,
  onBack,
  backLabel = "The characters",
}: {
  story: RashomonStory;
  image: string;
  autoPlay?: boolean;
  showText?: boolean;
  onBack?: () => void;
  /** The back button's words. */
  backLabel?: string;
}) {
  const [playing, setPlaying] = useState(false);
  const [time, setTime] = useState(0);
  const textRef = useRef<HTMLDivElement>(null);
  const timeline = story.timeline?.full;
  const scenes = timeline?.scenes.length
    ? timeline.scenes
    : [{ start: 0, image }];
  const scene = current(scenes, time) ?? scenes[0];
  // How the picture changes (stageTransition.ts): the story's one transition, from the next side each time.
  const { classFor: pictureClass } = useStageTransition(
    scene.image,
    transitionFor(story.id),
  );
  const cue = timeline ? current(timeline.cues, time) : undefined;
  const stageRef = useRef<HTMLDivElement>(null);
  const lineChars = useLineChars(stageRef);
  // The subtitle is one line at a time: each sentence, split into lines that fit across the picture.
  const lines = useMemo(
    () =>
      subtitleLines(
        (timeline?.cues ?? []).flatMap(
          (q) => q.parts ?? [{ start: q.start, end: q.end, text: q.text }],
        ),
        lineChars,
      ),
    [timeline, lineChars],
  );
  const line = current(lines, time);
  const subtitle = line && time < line.end + 0.4 ? line : undefined;

  // Keep the paragraph being read in view in the text panel while the story plays (when it is open).
  useEffect(() => {
    if (!playing || !cue) return;
    const box = textRef.current;
    if (!box) return;
    const el = box.querySelector<HTMLElement>(`[data-cue="${cue.id}"]`);
    if (el)
      box.scrollTo({
        top: Math.max(el.offsetTop - box.clientHeight / 3, 0),
        behavior: "smooth",
      });
  }, [cue, playing]);

  const para = (id: string, text: string) => (
    <p
      key={id}
      data-cue={id}
      className={cue?.id === id ? "is-reading" : undefined}
    >
      {text}
    </p>
  );

  return (
    <div className="rs-telling">
      <div ref={stageRef} className={`rs-stage${playing ? " is-playing" : ""}`}>
        {scenes.map((sc) => (
          <img
            key={`${sc.start}-${sc.image}`}
            src={sc.image}
            alt=""
            aria-hidden
            className={pictureClass(sc.image)}
          />
        ))}
        <div className="rs-stage-top">
          {onBack ? (
            <button type="button" className="rs-popup-back" onClick={onBack}>
              <ArrowLeft size={18} aria-hidden /> {backLabel}
            </button>
          ) : null}
          <h2
            id="rs-popup-title"
            className="rs-popup-title rs-telling-title"
            lang={story.lang}
          >
            {story.title}
          </h2>
        </div>
        <div className="rs-stage-bottom">
          {subtitle ? (
            <SpokenLine
              line={subtitle}
              time={time}
              lang={story.lang}
              lineKey={`line-${subtitle.start}`}
              hidden
            />
          ) : null}
          <Player
            src={story.audio}
            autoPlay={autoPlay}
            onPlayingChange={setPlaying}
            onTime={setTime}
          />
        </div>
      </div>

      {showText ? (
        <div
          ref={textRef}
          className="rs-side-text"
          aria-label="The story"
          lang={story.lang}
        >
          {story.opening
            ? paragraphs(story.opening).map((t, i) => para(`o${i}`, t))
            : null}
          {story.characters.map((c) => (
            <section key={c.id} className="rs-telling-part">
              <h3
                data-cue={`${c.id}-heading`}
                className={`rs-side-heading${cue?.id === `${c.id}-heading` ? " is-reading" : ""}`}
              >
                <Portrait character={c} className="rs-telling-portrait" />
                {c.heading ?? c.name}
              </h3>
              {paragraphs(c.text).map((t, i) => para(`${c.id}-s${i}`, t))}
            </section>
          ))}
          {story.ending ? <hr className="rs-side-rule" /> : null}
          {story.ending
            ? paragraphs(story.ending).map((t, i) => para(`e${i}`, t))
            : null}
        </div>
      ) : null}
    </div>
  );
}

/**
 * The recording player. `autoPlay` starts it once it can play; if the browser blocks that, it simply
 * waits for the play button.
 */
export function Player({
  src,
  autoPlay = false,
  onPlayingChange,
  onTime,
  onEnded,
  onDuration,
  onFailed,
}: {
  src?: string;
  autoPlay?: boolean;
  /** Called when the recording cannot be played. */
  onFailed?: () => void;
  onPlayingChange?: (playing: boolean) => void;
  /** Called as the recording plays or is moved (seconds). */
  onTime?: (seconds: number) => void;
  /** Called when the recording plays to its end. */
  onEnded?: () => void;
  /** Called with the recording's length (seconds) once it is known. */
  onDuration?: (seconds: number) => void;
}) {
  const audioRef = useRef<HTMLAudioElement>(null);
  const [playing, setPlayingState] = useState(false);
  const setPlaying = (on: boolean) => {
    setPlayingState(on);
    onPlayingChange?.(on);
  };
  const [time, setTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [failed, setFailed] = useState(false);

  if (!src || failed) {
    return (
      <p className="rs-popup-soon" role="status">
        {failed
          ? "We couldn't play this recording. Please try again later."
          : "The recording is coming soon. You can read the story below."}
      </p>
    );
  }

  const toggle = () => {
    const a = audioRef.current;
    if (!a) return;
    if (a.paused) a.play().catch(() => setFailed(true));
    else a.pause();
  };
  const skip = (by: number) => {
    const a = audioRef.current;
    if (!a) return;
    a.currentTime = Math.min(
      Math.max(a.currentTime + by, 0),
      duration || a.currentTime + by,
    );
  };
  const seek = (to: number) => {
    const a = audioRef.current;
    if (!a) return;
    a.currentTime = to;
    setTime(to);
    onTime?.(to);
  };

  return (
    <div className="rs-player">
      <audio
        ref={audioRef}
        src={src}
        preload="metadata"
        onLoadedMetadata={(e) => {
          setDuration(e.currentTarget.duration);
          onDuration?.(e.currentTarget.duration);
          if (autoPlay) {
            const a = e.currentTarget;
            // If the browser blocks starting on its own, start at the next tap or key press anywhere.
            a.play().catch(() => {
              const start = () => {
                window.removeEventListener("pointerdown", start, true);
                window.removeEventListener("keydown", start, true);
                if (a.isConnected && a.paused) a.play().catch(() => {});
              };
              window.addEventListener("pointerdown", start, true);
              window.addEventListener("keydown", start, true);
            });
          }
        }}
        onTimeUpdate={(e) => {
          setTime(e.currentTarget.currentTime);
          onTime?.(e.currentTarget.currentTime);
        }}
        onPlay={() => setPlaying(true)}
        onPause={() => setPlaying(false)}
        onEnded={() => {
          setPlaying(false);
          onEnded?.();
        }}
        onError={() => {
          setFailed(true);
          onFailed?.();
        }}
      />
      <input
        type="range"
        className="rs-seek"
        min={0}
        max={duration || 0}
        step={0.1}
        value={Math.min(time, duration || 0)}
        style={
          {
            "--rs-seek-fill": `${duration ? (Math.min(time, duration) / duration) * 100 : 0}%`,
          } as React.CSSProperties
        }
        onChange={(e) => seek(Number(e.target.value))}
        aria-label="Position in the story"
        aria-valuetext={`${formatTime(time)} of ${formatTime(duration)}`}
      />
      <span className="rs-time rs-time--now" aria-hidden>
        {formatTime(time)}
      </span>
      <div className="rs-controls">
        <button
          type="button"
          className="rs-skip"
          onClick={() => skip(-10)}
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
          onClick={() => skip(10)}
          aria-label="Forward 10 seconds"
        >
          <RotateCw size={22} aria-hidden />
        </button>
      </div>
      <span className="rs-time rs-time--total" aria-hidden>
        {formatTime(duration)}
      </span>
    </div>
  );
}
