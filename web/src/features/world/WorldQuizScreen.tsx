/**
 * One continent's question-and-answer cards to read (mobile `WorldQuizScreen`; no quiz, no score):
 * Previous / Next (or the arrow keys), and each card can be read aloud. Opens at the first unread card;
 * how far the child has read is saved and shown on the globe.
 */
import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { AnimatePresence, motion } from "framer-motion";
import { Square, Volume2 } from "lucide-react";
import { EmptyState, Page, PrimaryButton, ScreenHeader, Skeleton } from "../../kid/ui";
import { KidPaths } from "../../kid/paths";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { useSpeech } from "../../pages/home/useSpeech";
import { contentLang, WorldStrings } from "./strings";
import { continentById, loadQuestions, resolve, saveRead, worldProgress, type WorldQuestion } from "./world";
import "./world.css";

export default function WorldQuizScreen() {
  const { continentId } = useParams();
  const navigate = useNavigate();
  const reduced = useReducedMotion();
  const lang = contentLang();
  const continent = continentById(continentId);
  const [cards, setCards] = useState<WorldQuestion[] | null>(null);
  const [index, setIndex] = useState(0);
  const [dir, setDir] = useState(1);
  const [speaking, setSpeaking] = useState(false);
  const speech = useSpeech(() => setSpeaking(false));
  const started = useRef(false);

  useEffect(() => {
    let alive = true;
    if (!continent) {
      setCards([]);
      return;
    }
    void loadQuestions(continent.id).then((list) => {
      if (!alive) return;
      setCards(list);
      if (!started.current && list.length > 0) {
        // Open at the first unread card (the last one when all are read).
        const read = worldProgress.get()[continent.id] ?? 0;
        setIndex(Math.min(read, list.length - 1));
        started.current = true;
      }
    });
    return () => {
      alive = false;
    };
  }, [continent]);

  // Reaching a card counts it as read.
  useEffect(() => {
    if (continent && cards && cards.length > 0) saveRead(continent.id, index + 1);
  }, [continent, cards, index]);

  const { stop } = speech;
  useEffect(() => {
    stop();
    setSpeaking(false);
  }, [index, stop]);
  useEffect(() => () => stop(), [stop]);

  const backToGlobe = () => navigate(KidPaths.world);
  const n = cards?.length ?? 0;
  const go = (d: number) => {
    setDir(d);
    setIndex((i) => Math.max(0, Math.min(n - 1, i + d)));
  };

  const card = cards && n > 0 ? cards[Math.min(index, n - 1)] : null;
  const question = card ? resolve(card.q, lang) : "";
  const answer = card ? resolve(card.options[card.answer], lang) : "";
  const explain = card ? resolve(card.explain, lang) : "";
  const last = index >= n - 1;

  const readAloud = () => {
    if (speaking) {
      stop();
      setSpeaking(false);
      return;
    }
    setSpeaking(true);
    speech.play([{ text: `${question}. ${WorldStrings.answerLabel()}: ${answer}. ${explain}`, lang }], 0, { onEnd: () => setSpeaking(false) });
  };

  const title = continent ? (lang === "ta" ? continent.ta : continent.en) : WorldStrings.title();

  return (
    <Page className="wq">
      <ScreenHeader title={title} subtitle={WorldStrings.gk()} onBack={backToGlobe} />
      {cards === null ? (
        <Skeleton height={360} />
      ) : !card ? (
        <EmptyState emoji="🌍" text={WorldStrings.comingSoon()} action={<PrimaryButton onClick={backToGlobe}>{WorldStrings.back()}</PrimaryButton>} />
      ) : (
        <div
          className="wq-body"
          onKeyDown={(e) => {
            if (e.key === "ArrowRight" && !last) go(1);
            else if (e.key === "ArrowLeft" && index > 0) go(-1);
          }}
        >
          <p className="wq-count" aria-live="polite">
            {WorldStrings.cardOf(index + 1, n)}
          </p>
          <div className="wq-bar" aria-hidden>
            <span style={{ width: `${((index + 1) / n) * 100}%` }} />
          </div>

          <div className="wq-stage">
            <AnimatePresence initial={false} mode="popLayout" custom={dir}>
              <motion.article
                key={card.id}
                className="wq-card"
                lang={lang}
                custom={dir}
                initial={reduced ? false : { x: dir * 60, opacity: 0 }}
                animate={{ x: 0, opacity: 1 }}
                exit={reduced ? undefined : { x: dir * -60, opacity: 0 }}
                transition={{ duration: 0.28, ease: [0.16, 1, 0.3, 1] }}
              >
                <div className="wq-row">
                  <span className="wq-label">{WorldStrings.questionLabel()}</span>
                  {speech.supported && (
                    <button type="button" className="wq-speak" onClick={readAloud} aria-pressed={speaking} aria-label={speaking ? WorldStrings.stopReading() : WorldStrings.readAloud()}>
                      {speaking ? <Square size={18} aria-hidden /> : <Volume2 size={20} aria-hidden />}
                    </button>
                  )}
                </div>
                <h2 className="wq-question">{question}</h2>
                <span className="wq-label">{WorldStrings.answerLabel()}</span>
                <p className="wq-answer">{answer}</p>
                <p className="wq-explain">{explain}</p>
              </motion.article>
            </AnimatePresence>
          </div>

          <div className="wq-nav">
            <PrimaryButton variant="secondary" onClick={() => go(-1)} disabled={index === 0}>
              {WorldStrings.previous()}
            </PrimaryButton>
            <PrimaryButton variant="gold" onClick={() => (last ? backToGlobe() : go(1))}>
              {last ? WorldStrings.done() : WorldStrings.next()}
            </PrimaryButton>
          </div>
        </div>
      )}
    </Page>
  );
}
