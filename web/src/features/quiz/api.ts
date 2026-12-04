/** Story quiz API — same endpoints as mobile `EducationApi.getQuizForStory` / `submitQuiz`. */
import { apiJson } from "../../lib/api";

export interface QuizQuestion {
  id: string;
  text: string;
  /** MULTIPLE_CHOICE, TRUE_FALSE or SHORT_ANSWER. */
  type: string;
  options: string[] | null;
  explanation: string | null;
}

export interface Quiz {
  id: number;
  storyId: number;
  questions: QuizQuestion[];
  difficultyLevel: number;
}

export interface QuizResult {
  quizId: number;
  score: number;
  maxScore: number;
  percentage: number;
}

export const getQuizForStory = (storyId: number) => apiJson<Quiz>(`/quizzes/stories/${encodeURIComponent(String(storyId))}`);

export const submitQuiz = (quizId: number, childId: number, answers: Record<string, string>) =>
  apiJson<QuizResult>(`/quizzes/${encodeURIComponent(String(quizId))}/submit?childId=${encodeURIComponent(String(childId))}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ answers }),
  });
