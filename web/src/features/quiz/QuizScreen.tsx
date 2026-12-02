/** Story quiz — port of mobile `QuizScreen.kt`: answer the questions for a generated story, then see the score. */
import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { EmptyState, ErrorState, Page, PrimaryButton, ScreenHeader, Skeleton } from "../../kid/ui";
import { getQuizForStory, submitQuiz, type Quiz, type QuizResult } from "./api";
import { QS } from "./strings";
import "./quiz.css";

export default function QuizScreen() {
  const navigate = useNavigate();
  const params = useParams();
  const storyId = Number(params.storyId);
  const childId = Number(params.childId);
  const [quiz, setQuiz] = useState<Quiz | null>(null);
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [result, setResult] = useState<QuizResult | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    if (!(storyId > 0)) return;
    let active = true;
    setLoading(true);
    setFailed(false);
    getQuizForStory(storyId)
      .then((q) => active && setQuiz(q))
      .catch(() => active && setFailed(true))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, [storyId, attempt]);

  const answered = quiz ? quiz.questions.filter((q) => (answers[q.id] ?? "").trim()).length : 0;
  const canSubmit = !!quiz && answered === quiz.questions.length && !submitting;

  const submit = async () => {
    if (!quiz || !canSubmit) return;
    setSubmitting(true);
    try {
      setResult(await submitQuiz(quiz.id, childId, answers));
    } catch {
      setFailed(true);
    } finally {
      setSubmitting(false);
    }
  };

  let body;
  if (!(childId > 0)) body = <EmptyState emoji="👧" text={QS.needsChild()} />;
  else if (loading) body = <Skeleton height={260} />;
  else if (failed) body = <ErrorState onRetry={() => setAttempt((a) => a + 1)} />;
  else if (result)
    body = (
      <section className="k-card qz-result" aria-live="polite">
        <span className="qz-result-emoji" aria-hidden>
          {result.percentage >= 67 ? "🌟" : "👏"}
        </span>
        <p className="qz-result-score">{QS.score(result.score, result.maxScore)}</p>
        <PrimaryButton onClick={() => navigate(-1)}>{QS.done()}</PrimaryButton>
      </section>
    );
  else if (!quiz || quiz.questions.length === 0) body = <EmptyState emoji="📝" text={QS.noQuiz()} />;
  else
    body = (
      <form
        className="qz-form"
        onSubmit={(e) => {
          e.preventDefault();
          void submit();
        }}
      >
        <p className="qz-count">{QS.questionCount(quiz.questions.length)}</p>
        <ol className="qz-questions">
          {quiz.questions.map((q, i) => (
            <li key={q.id} className="k-card qz-question">
              <fieldset>
                <legend>
                  {i + 1}. {q.text}
                </legend>
                {q.options && q.options.length > 0 ? (
                  <div className="qz-options">
                    {q.options.map((o) => (
                      <label key={o} className={`qz-option${answers[q.id] === o ? " is-selected" : ""}`}>
                        <input type="radio" name={q.id} value={o} checked={answers[q.id] === o} onChange={() => setAnswers((a) => ({ ...a, [q.id]: o }))} />
                        {o}
                      </label>
                    ))}
                  </div>
                ) : (
                  <input
                    className="qz-text"
                    aria-label={q.text}
                    placeholder={QS.answerPlaceholder()}
                    value={answers[q.id] ?? ""}
                    onChange={(e) => setAnswers((a) => ({ ...a, [q.id]: e.target.value }))}
                  />
                )}
              </fieldset>
            </li>
          ))}
        </ol>
        <PrimaryButton type="submit" block disabled={!canSubmit}>
          {submitting ? "…" : QS.submit()}
        </PrimaryButton>
      </form>
    );

  return (
    <Page className="qz-page">
      <ScreenHeader title={`📝 ${QS.title()}`} />
      {body}
    </Page>
  );
}
