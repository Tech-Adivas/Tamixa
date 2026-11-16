import { useCallback, useMemo, useRef, useState, type CSSProperties } from "react";
import { Link } from "react-router-dom";
import { AnimatePresence, motion } from "motion/react";
import { Pause, Play, RotateCcw, SkipBack, SkipForward } from "lucide-react";
import { Kili, StoryStage } from "./art";
import { STORIES, type Story } from "./content";
import { recordActivity } from "./progress";
import { SectionHead, VoiceNotice } from "./ui";
import { useSpeech, type SpeechSegment } from "./useSpeech";

const SPEEDS = [0.75, 1, 1.25];

function segmentsFor(story: Story): SpeechSegment[] {
  return [...story.scenes, story.moral].flatMap((s) => [
    { text: s.ta, lang: "ta" as const },
    { text: s.en, lang: "en" as const },
  ]);
}

export function StorySection() {
  const [storyId, setStoryId] = useState(STORIES[0].id);
  const story = STORIES.find((s) => s.id === storyId) ?? STORIES[0];
  const [scene, setScene] = useState(0);
  const [part, setPart] = useState<"ta" | "en" | null>(null);
  const [playing, setPlaying] = useState(false);
  const [speed, setSpeed] = useState(1);
  const [finished, setFinished] = useState(false);
  const speech = useSpeech(() => {
    setPlaying(false);
    setPart(null);
  });
  const sceneRef = useRef(0);
  sceneRef.current = scene;

  const total = story.scenes.length;
  const isMoral = scene >= total;
  const current = isMoral ? story.moral : story.scenes[scene];
  const segments = useMemo(() => segmentsFor(story), [story]);

  const startFrom = useCallback(
    (sceneIndex: number, rate: number) => {
      setFinished(false);
      const ok = speech.play(segments, sceneIndex * 2, {
        rate: rate * 0.95,
        onSegmentStart: (i) => {
          setScene(Math.floor(i / 2));
          setPart(i % 2 === 0 ? "ta" : "en");
        },
        onEnd: () => {
          setPlaying(false);
          setPart(null);
          setFinished(true);
          recordActivity("story", story.id);
        },
      });
      setPlaying(ok);
    },
    [speech, segments, story.id],
  );

  const pause = () => {
    speech.stop();
    setPlaying(false);
    setPart(null);
  };

  const togglePlay = () => (playing ? pause() : startFrom(finished ? 0 : sceneRef.current, speed));

  const replay = () => {
    setScene(0);
    startFrom(0, speed);
  };

  const goTo = (index: number) => {
    const next = Math.max(0, Math.min(total, index));
    setScene(next);
    setFinished(false);
    if (playing) startFrom(next, speed);
    else if (next === total) recordActivity("story", story.id);
  };

  const changeSpeed = (s: number) => {
    setSpeed(s);
    if (playing) startFrom(sceneRef.current, s);
  };

  const chooseStory = (id: string) => {
    if (id === storyId) return;
    speech.stop();
    setPlaying(false);
    setPart(null);
    setFinished(false);
    setScene(0);
    setStoryId(id);
  };

  const progress = Math.min(1, (scene + (part === "en" ? 0.5 : 0)) / total);
  const themeStyle = { "--story-sky": story.palette.sky, "--story-ground": story.palette.ground, "--story-glow": story.palette.glow } as CSSProperties;

  return (
    <section id="stories" className="tx-section tx-stories" style={themeStyle} aria-labelledby="tx-stories-title">
      <SectionHead id="tx-stories-title" eyebrow="Story time" tamil="கதைகள் கேட்கலாமா?" title="Let's Listen to Magical Stories!" />

      <div className="tx-story-picker" role="group" aria-label="Choose a story">
        {STORIES.map((s) => (
          <button
            key={s.id}
            type="button"
            aria-pressed={s.id === storyId}
            className={`tx-story-tab${s.id === storyId ? " is-active" : ""}`}
            style={{ "--tab-glow": s.palette.glow, "--tab-sky": s.palette.sky } as CSSProperties}
            onClick={() => chooseStory(s.id)}
          >
            <span className="tx-story-tab-ta" lang="ta">
              {s.tamil}
            </span>
            <span className="tx-story-tab-en">{s.title}</span>
          </button>
        ))}
      </div>

      <div className="tx-story-player" role="region" aria-label={`Story: ${story.title}`}>
        <div className="tx-story-stage">
          <AnimatePresence mode="wait">
            <motion.div
              key={story.id}
              className="tx-story-stage-inner"
              initial={{ opacity: 0, scale: 1.06, rotateX: 8 }}
              animate={{ opacity: 1, scale: 1, rotateX: 0 }}
              exit={{ opacity: 0, scale: 0.96 }}
              transition={{ duration: 0.55, ease: [0.16, 1, 0.3, 1] }}
            >
              <StoryStage setting={story.setting} scene={Math.min(scene, total - 1)} palette={story.palette} />
            </motion.div>
          </AnimatePresence>
          <div className={`tx-story-kili${playing ? " is-talking" : ""}`} aria-hidden>
            <Kili />
          </div>
        </div>

        <div className="tx-story-panel">
          <p className="tx-story-source">{story.source}</p>
          <div className="tx-story-caption" aria-live="polite">
            <p className="tx-eyebrow">{isMoral ? "The lesson" : `Scene ${scene + 1} of ${total}`}</p>
            <AnimatePresence mode="wait">
              <motion.div key={`${story.id}-${scene}`} initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -8 }} transition={{ duration: 0.3 }}>
                <p className={`tx-story-ta${part === "ta" ? " is-speaking" : ""}`} lang="ta">
                  {current.ta}
                </p>
                <p className={`tx-story-en${part === "en" ? " is-speaking" : ""}`}>{current.en}</p>
              </motion.div>
            </AnimatePresence>
            {finished && <p className="tx-story-done">The end! You earned a star in Story Kingdom ⭐</p>}
          </div>

          <div className="tx-progress" aria-hidden>
            <span className="tx-progress-fill" style={{ width: `${progress * 100}%` }} />
          </div>
          <div className="tx-story-dots" aria-label="Jump to scene">
            {[...story.scenes, story.moral].map((_, i) => (
              <button
                key={i}
                type="button"
                className={`tx-story-dot${i === scene ? " is-current" : ""}${i < scene ? " is-done" : ""}`}
                onClick={() => goTo(i)}
                aria-label={i === total ? "Jump to the lesson" : `Jump to scene ${i + 1}`}
                aria-current={i === scene ? "step" : undefined}
              />
            ))}
          </div>

          <div className="tx-controls">
            <button type="button" className="tx-ctrl" onClick={() => goTo(scene - 1)} disabled={scene === 0} aria-label="Previous scene">
              <SkipBack size={20} aria-hidden />
            </button>
            <button type="button" className="tx-ctrl tx-ctrl--main" onClick={togglePlay} disabled={!speech.supported} aria-label={playing ? "Pause story" : "Play story"}>
              {playing ? <Pause size={26} aria-hidden /> : <Play size={26} aria-hidden />}
            </button>
            <button type="button" className="tx-ctrl" onClick={() => goTo(scene + 1)} disabled={scene >= total} aria-label="Next scene">
              <SkipForward size={20} aria-hidden />
            </button>
            <button type="button" className="tx-ctrl" onClick={replay} disabled={!speech.supported} aria-label="Replay from the start">
              <RotateCcw size={20} aria-hidden />
            </button>
            <div className="tx-speed" role="group" aria-label="Playback speed">
              {SPEEDS.map((s) => (
                <button key={s} type="button" className={`tx-speed-btn${s === speed ? " is-active" : ""}`} aria-pressed={s === speed} onClick={() => changeSpeed(s)}>
                  {s}×
                </button>
              ))}
            </div>
          </div>
          <VoiceNotice supported={speech.supported} voicesLoaded={speech.voicesLoaded} hasTamilVoice={speech.hasTamilVoice} />
          <p className="tx-fineprint">
            Narration here uses your device's built-in voice. Signed-in families can listen to more narrated stories in
            the <Link to="/login">Tamixa library</Link>.
          </p>
        </div>
      </div>
    </section>
  );
}
