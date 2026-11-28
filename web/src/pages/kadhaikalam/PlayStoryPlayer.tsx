/**
 * The player for a "Play the Story" story (playStories.ts), in a pop-up, following the Android app's player:
 * - each scene's recording plays with its words; when it ends the story moves on by itself (a branch whose facts
 *   match, else the next scene), or
 * - at a decision (சொல்லியடி) the question and the choices appear; only the choices the earlier picks allow are
 *   offered, and the pick is remembered for the rest of the story;
 * - at the end, an ending card: which ending this was and how many of the story's endings have been found (kept
 *   in this browser), with "Play again".
 * "Next" skips the rest of a scene. Closes with the close button, Escape or a click outside.
 */
import { useCallback, useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { ChevronRight, RotateCcw, Sparkles, X } from "lucide-react";
import { Player } from "../rashomon/StoryPopup";
import {
  afterChoice,
  allEndings,
  availableChoices,
  endingOf,
  nextSceneFor,
  segmentAudio,
  type Facts,
  type PlayChoice,
  type PlayEnding,
  type PlayStory,
} from "./playStories";
import "../rashomon/rashomon.css";
import "./playStory.css";

const endingsKey = (id: number) => `tamixa.playStory.endings.${id}`;

function readEndings(id: number): string[] {
  try {
    const raw = localStorage.getItem(endingsKey(id));
    const list = raw ? (JSON.parse(raw) as unknown) : [];
    return Array.isArray(list)
      ? list.filter((x): x is string => typeof x === "string")
      : [];
  } catch {
    return [];
  }
}

function saveEndings(id: number, list: string[]) {
  try {
    localStorage.setItem(endingsKey(id), JSON.stringify(list));
  } catch {
    // Private window or storage blocked: the count just isn't kept.
  }
}

export function PlayStoryPlayer({
  story,
  section,
  onClose,
}: {
  story: PlayStory;
  /** The Kadhaikalam section's name, shown above the title (e.g. சொல்லியடி). */
  section: string;
  onClose: () => void;
}) {
  const { graph } = story;
  const [segId, setSegId] = useState(graph.startSegmentId);
  const [facts, setFacts] = useState<Facts>({});
  const [choosing, setChoosing] = useState(false);
  const [ending, setEnding] = useState<PlayEnding | null>(null);
  const [found, setFound] = useState<string[]>(() => readEndings(story.id));
  const [scenesHeard, setScenesHeard] = useState(1);
  // Each scene (and each replay) gets a fresh player that starts by itself.
  const [run, setRun] = useState(0);
  const closeRef = useRef<HTMLButtonElement>(null);
  const textRef = useRef<HTMLDivElement>(null);

  const seg = graph.segments[segId];
  const endings = allEndings(graph);
  const choices = seg ? availableChoices(seg, facts) : [];
  const isDecisionStory = Object.values(graph.segments).some(
    (s) => s.choices?.length,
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

  // A new scene starts at the top of its words.
  useEffect(() => {
    textRef.current?.scrollTo({ top: 0 });
  }, [segId]);

  const goTo = useCallback((id: string) => {
    setSegId(id);
    setChoosing(false);
    setScenesHeard((n) => n + 1);
    setRun((r) => r + 1);
  }, []);

  /** The scene is over (its recording ended, or "Next"): choices, the next scene, or the ending. */
  const sceneOver = useCallback(() => {
    if (!seg || ending) return;
    const heard = seg.sets ? { ...facts, ...seg.sets } : facts;
    if (heard !== facts) setFacts(heard);
    if (seg.choices?.length) {
      setChoosing(true);
      return;
    }
    const next = nextSceneFor(seg, heard, graph);
    if (next) {
      goTo(next);
      return;
    }
    const reached = endingOf(graph, seg) ?? { id: "end", title: "" };
    setEnding(reached);
    setFound((prev) => {
      if (prev.includes(reached.id)) return prev;
      const list = [...prev, reached.id];
      saveEndings(story.id, list);
      return list;
    });
  }, [seg, facts, graph, ending, story.id, goTo]);

  const choose = (choice: PlayChoice) => {
    setFacts((f) => afterChoice(f, choice, seg?.choices ?? []));
    if (graph.segments[choice.nextSegmentId]) goTo(choice.nextSegmentId);
  };

  const playAgain = () => {
    setEnding(null);
    setFacts({});
    setScenesHeard(1);
    setSegId(graph.startSegmentId);
    setChoosing(false);
    setRun((r) => r + 1);
  };

  const foundCount = found.filter((id) =>
    endings.some((e) => e.id === id),
  ).length;
  const question = seg?.thought?.trim() || seg?.question?.trim();

  return createPortal(
    <div className="dh rs-popup-backdrop" onClick={onClose}>
      <div
        className="rs-popup ps-popup"
        role="dialog"
        aria-modal="true"
        aria-labelledby="ps-title"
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

        <header className="ps-head">
          <p className="ps-kicker" lang="ta">
            {section}
          </p>
          <h2 id="ps-title" className="ps-title" lang={story.lang}>
            {story.title}
          </h2>
        </header>

        {ending ? (
          <section className="ps-ending" aria-label="The ending">
            <Sparkles size={34} className="ps-ending-icon" aria-hidden />
            <p className="ps-ending-kicker">
              {isDecisionStory ? "You reached an ending" : "The whole story"}
            </p>
            {ending.title ? (
              <h3 className="ps-ending-title" lang={story.lang}>
                {ending.title}
              </h3>
            ) : null}
            {isDecisionStory && endings.length > 1 ? (
              <p className="ps-ending-count">
                Endings found: {foundCount} of {endings.length}. Choose
                differently to find another!
              </p>
            ) : null}
            <div className="ps-ending-actions">
              <button type="button" className="rs-start" onClick={playAgain}>
                <RotateCcw size={18} aria-hidden /> Play again
              </button>
              <button type="button" className="ps-secondary" onClick={onClose}>
                Close
              </button>
            </div>
          </section>
        ) : seg ? (
          <div className="ps-body">
            <div className="ps-scene">
              <p className="ps-step">Part {scenesHeard}</p>
              {seg.title ? (
                <h3 className="ps-scene-title" lang={story.lang}>
                  {seg.title}
                </h3>
              ) : null}
              <div ref={textRef} className="ps-text" lang={story.lang}>
                {(seg.text ?? "").split(/\n\s*\n/).map((p, i) => (
                  <p key={i}>{p}</p>
                ))}
              </div>
            </div>

            <div className="ps-controls">
              <Player
                key={run}
                src={segmentAudio(seg) ?? undefined}
                autoPlay
                onEnded={sceneOver}
              />
              {!choosing ? (
                <button type="button" className="ps-next" onClick={sceneOver}>
                  Next <ChevronRight size={18} aria-hidden />
                </button>
              ) : null}
            </div>

            {choosing ? (
              <section className="ps-decision" aria-label="Your choice">
                {question ? (
                  <p className="ps-question" lang={story.lang}>
                    {question}
                  </p>
                ) : null}
                <div className="ps-choices">
                  {choices.map((c) => (
                    <button
                      key={c.id}
                      type="button"
                      className="ps-choice"
                      onClick={() => choose(c)}
                      lang={story.lang}
                    >
                      {c.label}
                    </button>
                  ))}
                </div>
              </section>
            ) : null}
          </div>
        ) : (
          <p className="rs-popup-soon" role="status">
            This part of the story is missing.
          </p>
        )}
      </div>
    </div>,
    document.body,
  );
}
