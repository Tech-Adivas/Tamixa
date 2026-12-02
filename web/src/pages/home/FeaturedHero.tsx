import { useCallback, useState, type FormEvent } from "react";
import { motion } from "motion/react";
import { useOptionalAuth } from "../../contexts/AuthContext";
import { ChevronsDown, Plus } from "lucide-react";
import { CurvedCarousel } from "./CurvedCarousel";
import { HERO_CARDS } from "./homeContent";
import { ShowcaseDeck } from "./ShowcaseDeck";
import { IDEA_MAX, NAME_MAX, cleanName, isValidName } from "./guestStory";
import { StoryPopup, type StoryRequest } from "./StoryPopup";

const rise = (delay: number) => ({
  initial: { opacity: 0, y: 18 },
  animate: { opacity: 1, y: 0 },
  transition: { duration: 0.6, delay, ease: [0.16, 1, 0.3, 1] as const },
});

/**
 * Top of the home page: a headline over a moody illustration, a showcase of what a story idea becomes,
 * a call to action, then the curved row of what is inside the app.
 */
export function FeaturedHero() {
  const auth = useOptionalAuth();
  const [name, setName] = useState("");
  const [idea, setIdea] = useState("");
  const [nameError, setNameError] = useState("");
  const [request, setRequest] = useState<StoryRequest | null>(null);
  const closePopup = useCallback(() => setRequest(null), []);

  const onCreate = (e: FormEvent) => {
    e.preventDefault();
    const clean = cleanName(name);
    if (!isValidName(clean)) {
      setNameError(clean ? "Use letters only for the name, up to 30 characters." : "Type your child’s name first.");
      return;
    }
    setNameError("");
    setRequest({ name: clean, idea: idea.trim(), signedIn: !!auth?.isAuthenticated });
  };

  return (
    <section id="top" className="tx-hero" aria-labelledby="tx-hero-title">
      <div className="tx-hero-copy">
        <motion.h1 id="tx-hero-title" className="tx-hero-title" {...rise(0)}>
          Tamil stories, rhymes and games for curious young minds
        </motion.h1>
        <motion.p className="tx-hero-text" {...rise(0.08)}>
          Narrated stories, interactive adventures and learning games for children aged 5 to 10, in six languages.
        </motion.p>
      </div>

      <motion.div className="tx-showcase" {...rise(0.16)}>
        <ShowcaseDeck />
        <svg className="tx-note-arrow" viewBox="0 0 150 70" aria-hidden>
          <path d="M6 8 C 14 52, 70 66, 132 46" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" />
          <path d="M116 34 L 134 46 L 116 58" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      </motion.div>

      <motion.form className="tx-action" onSubmit={onCreate} noValidate {...rise(0.24)}>
        <p className="tx-action-text" id="tx-action-hint">
          <Plus size={16} aria-hidden />
          Add your child&apos;s name and an idea to get a new Tamil story
        </p>
        <div className="tx-action-fields">
          <label className="tx-field">
            <span className="tx-visually-hidden">Child&apos;s name</span>
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Child's name"
              maxLength={NAME_MAX}
              autoComplete="off"
              aria-invalid={nameError ? true : undefined}
              aria-describedby={nameError ? "tx-name-error" : "tx-action-hint"}
            />
          </label>
          <label className="tx-field tx-field--idea">
            <span className="tx-visually-hidden">Story idea (optional)</span>
            <input value={idea} onChange={(e) => setIdea(e.target.value)} placeholder="Idea, e.g. a trip to the moon" maxLength={IDEA_MAX} autoComplete="off" />
          </label>
          <button type="submit" className="tx-btn tx-btn--gold">
            Create a story
          </button>
        </div>
        {nameError && (
          <p id="tx-name-error" className="tx-action-error" role="alert">
            {nameError}
          </p>
        )}
      </motion.form>
      {request && <StoryPopup request={request} onClose={closePopup} />}

      <a href="#inside" className="tx-scroll-cue" aria-label="Scroll to what is inside the app">
        <ChevronsDown size={26} aria-hidden />
      </a>

      <div id="inside" className="tx-inside">
        <CurvedCarousel cards={HERO_CARDS} label="Inside the Tamixa app" />
      </div>

      <div className="tx-intro">
        <h2 className="tx-intro-title">Every story, song and game in one app</h2>
        <p className="tx-intro-text">From bedtime tales to abacus maths, everything your child needs to listen, learn and play in their own language.</p>
      </div>
    </section>
  );
}
