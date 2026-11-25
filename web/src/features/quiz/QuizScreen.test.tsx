import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import QuizScreen from "./QuizScreen";

const api = vi.hoisted(() => ({ getQuizForStory: vi.fn(), submitQuiz: vi.fn() }));
vi.mock("./api", () => api);

const routerFuture = { v7_startTransition: true, v7_relativeSplatPath: true } as const;
const renderAt = (path: string) =>
  render(
    <MemoryRouter future={routerFuture} initialEntries={[path]}>
      <Routes>
        <Route path="/quiz/:storyId/:childId" element={<QuizScreen />} />
      </Routes>
    </MemoryRouter>,
  );

const QUIZ = {
  id: 7,
  storyId: 42,
  difficultyLevel: 1,
  questions: [
    { id: "q1", text: "Who is the main character in this story?", type: "SHORT_ANSWER", options: null, explanation: null },
    { id: "q2", text: "What is the theme of this story?", type: "MULTIPLE_CHOICE", options: ["Space", "Adventure"], explanation: null },
  ],
};

beforeEach(() => {
  api.getQuizForStory.mockReset().mockResolvedValue(QUIZ);
  api.submitQuiz.mockReset().mockResolvedValue({ quizId: 7, score: 2, maxScore: 2, percentage: 100 });
});

describe("Story quiz", () => {
  it("loads the story's quiz, needs every answer, submits for the child and shows the score", async () => {
    const user = userEvent.setup();
    renderAt("/quiz/42/5");
    expect(await screen.findByText("2 questions")).toBeInTheDocument();
    const submit = screen.getByRole("button", { name: "Submit quiz" });
    expect(submit).toBeDisabled();

    await user.type(screen.getByLabelText("Who is the main character in this story?"), "Meena");
    await user.click(screen.getByLabelText("Space"));
    expect(submit).toBeEnabled();
    await user.click(submit);

    expect(api.getQuizForStory).toHaveBeenCalledWith(42);
    expect(api.submitQuiz).toHaveBeenCalledWith(7, 5, { q1: "Meena", q2: "Space" });
    expect(await screen.findByText("2 / 2 correct")).toBeInTheDocument();
  });

  it("explains that a child profile is needed when the story has no child", () => {
    renderAt("/quiz/42/0");
    expect(screen.getByText(/A child profile is needed for the quiz/)).toBeInTheDocument();
    expect(api.getQuizForStory).toHaveBeenCalled();
  });
});
