/**
 * The "Create a story" popup on the home page. A signed-in parent gets a real Tamil story from the story
 * service (it is also saved to their stories). A visitor gets a short sample with the child's name and
 * a sign-up button, because story generation needs a parent account.
 */
import { useCallback, useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { BookOpen, Loader2, X } from "lucide-react";
import { ApiClientError, generateStory, STORY_GENERATE_ERROR_CODES } from "../../lib/api";
import { buildGuestStory, type GuestStory } from "./guestStory";

export type StoryRequest = { name: string; idea: string; signedIn: boolean };

type State = { kind: "loading" } | { kind: "story"; story: GuestStory; real: boolean } | { kind: "error"; message: string };

const DEFAULT_THEME = "a kind and brave adventure";
// The age the home page asks the story service for; parents pick the exact age on the Stories page.
const DEFAULT_AGE = 7;

function errorMessage(err: unknown): string {
  if (err instanceof ApiClientError && err.code === STORY_GENERATE_ERROR_CODES.GENERATION_LANGUAGE_NOT_SUPPORTED) {
    return "Story generation is available in Tamil only for now.";
  }
  if (err instanceof ApiClientError && (err.httpStatus === 402 || err.httpStatus === 429)) {
    return err.message || "You have reached your story limit for now.";
  }
  return "We couldn’t create the story just now. Please try again in a moment.";
}

function toParagraphs(content: string): string[] {
  return content
    .split(/\n\s*\n|\r?\n/)
    .map((p) => p.trim())
    .filter(Boolean);
}

export function StoryPopup({ request, onClose }: { request: StoryRequest; onClose: () => void }) {
  const [state, setState] = useState<State>(() =>
    request.signedIn ? { kind: "loading" } : { kind: "story", story: buildGuestStory(request.name, request.idea), real: false },
  );
  const closeRef = useRef<HTMLButtonElement>(null);
  const alive = useRef(true);
  const sent = useRef(false);

  // Each generation is one paid AI call, so it is sent once per open (and once per "Try again"),
  // never from an effect that React may run twice in development.
  const create = useCallback(() => {
    setState({ kind: "loading" });
    generateStory({ childName: request.name, age: DEFAULT_AGE, language: "ta", theme: request.idea.trim() || DEFAULT_THEME })
      .then((s) => {
        if (alive.current) {
          setState({ kind: "story", story: { title: s.title?.trim() || `${request.name}'s story`, paragraphs: toParagraphs(s.content) }, real: true });
        }
      })
      .catch((err: unknown) => {
        if (alive.current) setState({ kind: "error", message: errorMessage(err) });
      });
  }, [request]);

  useEffect(() => {
    alive.current = true;
    if (request.signedIn && !sent.current) {
      sent.current = true;
      create();
    }
    return () => {
      alive.current = false;
    };
  }, [request, create]);

  // Focus the close button, close on Escape, keep the page behind from scrolling, and give focus back on close.
  useEffect(() => {
    const opener = document.activeElement as HTMLElement | null;
    closeRef.current?.focus();
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    document.addEventListener("keydown", onKey);
    const overflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      document.removeEventListener("keydown", onKey);
      document.body.style.overflow = overflow;
      opener?.focus();
    };
  }, [onClose]);

  return (
    <div className="tx-story-backdrop" onClick={onClose}>
      <div className="tx-story-pop" role="dialog" aria-modal="true" aria-labelledby="tx-story-title" onClick={(e) => e.stopPropagation()}>
        <button ref={closeRef} type="button" className="tx-story-close" onClick={onClose} aria-label="Close story">
          <X size={20} aria-hidden />
        </button>

        {state.kind === "loading" && (
          <div className="tx-story-status" role="status">
            <Loader2 className="tx-story-spin" size={32} aria-hidden />
            <h2 id="tx-story-title">Writing {request.name}&apos;s story…</h2>
            <p>This can take up to a minute.</p>
          </div>
        )}

        {state.kind === "error" && (
          <div className="tx-story-status" role="alert">
            <h2 id="tx-story-title">Something went wrong</h2>
            <p>{state.message}</p>
            <button type="button" className="tx-btn tx-btn--gold" onClick={create}>
              Try again
            </button>
          </div>
        )}

        {state.kind === "story" && (
          <>
            <p className="tx-story-eyebrow">
              <BookOpen size={16} aria-hidden /> {state.real ? "Your new story" : "A sample story"}
            </p>
            <h2 id="tx-story-title" className="tx-story-title">
              {state.story.title}
            </h2>
            <div className="tx-story-body" lang={state.real ? "ta" : undefined} tabIndex={0}>
              {state.story.paragraphs.map((p, i) => (
                <p key={i}>{p}</p>
              ))}
            </div>
            <div className="tx-story-foot">
              {state.real ? (
                <>
                  <p>Saved to your stories, where you can listen to it narrated.</p>
                  <Link to="/my-stories?tab=mine" className="tx-btn tx-btn--gold">
                    Open my stories
                  </Link>
                </>
              ) : (
                <>
                  <p>Sign up free to get a full, narrated Tamil story made just for {request.name}.</p>
                  <Link to="/register" className="tx-btn tx-btn--gold">
                    Sign up free
                  </Link>
                </>
              )}
            </div>
          </>
        )}
      </div>
    </div>
  );
}
