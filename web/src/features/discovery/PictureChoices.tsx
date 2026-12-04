/**
 * Large picture choices + the 🧠 Remember? card — port of `PictureChoices` / `RememberCard` in mobile
 * `DoYouKnowHome.kt`. After a pick the right answer gets a ✓ badge (shape + text, not colour alone); a different pick
 * is simply dimmed — no shake, no red, never "wrong" or a score.
 */
import { useState } from "react";
import { getLanguage } from "../../kid/i18n";
import { resolve, version, type AgeGroup, type ChoicePrompt, type Discovery } from "./model";
import type { DueReview } from "./rules";
import { S } from "./strings";
import "./discovery.css";

export function PictureChoices({ prompt, picked, compact = false, onPick }: { prompt: ChoicePrompt; picked: number | null; compact?: boolean; onPick: (i: number) => void }) {
  const lang = getLanguage();
  return (
    <div className={`dyk-choices ${compact ? "dyk-choices--compact" : ""}`} role="group" aria-label={resolve(prompt.prompt, lang)}>
      {prompt.choices.map((c, i) => {
        const isAnswer = picked != null && i === prompt.correctIndex;
        const dim = picked != null && !isAnswer;
        const label = resolve(c.label, lang);
        return (
          <button
            key={i}
            type="button"
            className={`dyk-choice ${isAnswer ? "dyk-choice--answer" : ""} ${dim ? "dyk-choice--dim" : ""}`}
            disabled={picked != null}
            aria-label={isAnswer ? `${label} ✓` : label}
            onClick={() => onPick(i)}
          >
            <span className="dyk-choice-emoji" aria-hidden>
              {c.emoji}
              {isAnswer ? <span className="dyk-choice-check">✓</span> : null}
            </span>
            <span className="dyk-choice-label" aria-hidden>
              {label}
            </span>
          </button>
        );
      })}
    </div>
  );
}

/** ~5-second review: picture choices, immediate gentle feedback, then the fact. */
export function RememberCard({ discovery, review, ageGroup, onAnswered }: { discovery: Discovery; review: DueReview; ageGroup: AgeGroup; onAnswered: (correct: boolean) => void }) {
  const lang = getLanguage();
  const [picked, setPicked] = useState<number | null>(null);
  const q = discovery.reviewQuestion;
  const answer = q.choices[q.correctIndex];
  return (
    <section className="k-card dyk-remember" aria-label={S.remember()} data-review={review.kind}>
      <p className="dyk-remember-kicker">🧠 {S.remember().toLocaleUpperCase()}</p>
      <p className="dyk-remember-q">{resolve(q.prompt, lang)}</p>
      <PictureChoices
        prompt={q}
        picked={picked}
        compact
        onPick={(i) => {
          if (picked != null) return;
          setPicked(i);
          onAnswered(i === q.correctIndex);
        }}
      />
      <div aria-live="polite">
        {picked != null && answer ? (
          <div className="dyk-feedback">
            <p className="dyk-feedback-title">
              {picked === q.correctIndex ? `${S.thatsIt()} ${answer.emoji}` : `${S.almost(resolve(answer.label, lang))} ${answer.emoji}`}
            </p>
            <p className="dyk-feedback-body">{resolve(version(discovery, ageGroup).short, lang)}</p>
          </div>
        ) : null}
      </div>
    </section>
  );
}
