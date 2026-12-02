import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { LearnActivity } from "./LearnActivity";
import type { StoryActivity } from "./playStories";

function renderTask(activity: StoryActivity) {
  const onDone = vi.fn();
  const onWrong = vi.fn();
  render(
    <LearnActivity
      activity={activity}
      lang="ta"
      onDone={onDone}
      onWrong={onWrong}
    />,
  );
  return { onDone, onWrong };
}

describe("Learn with Tamixa tasks", () => {
  it("choice: a wrong option is a wrong try; every right option finishes it", async () => {
    const { onDone, onWrong } = renderTask({
      type: "choice",
      config: {
        question: "Safety kit?",
        options: [
          { id: "helmet", label: "Helmet", correct: true },
          { id: "candy", label: "Candy" },
          { id: "vest", label: "Vest", correct: true },
        ],
      },
    });
    await userEvent.click(screen.getByRole("button", { name: /Candy/ }));
    expect(onWrong).toHaveBeenCalledTimes(1);
    await userEvent.click(screen.getByRole("button", { name: /Helmet/ }));
    expect(onDone).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: /Vest/ }));
    expect(onDone).toHaveBeenCalledTimes(1);
  });

  it("fill_form: a card in the wrong box is a wrong try (and shows the box's hint); filling every box finishes it", async () => {
    const { onDone, onWrong } = renderTask({
      type: "fill_form",
      title: "Bank form",
      fields: [
        { id: "name", label: "Name", hint: "Whose account?", answer: "c_name" },
        { id: "amount", label: "Amount", answer: "c_500" },
      ],
      cards: [
        { id: "c_name", label: "Ramasamy" },
        { id: "c_500", label: "₹500" },
        { id: "c_5000", label: "₹5000" },
      ],
    });
    await userEvent.click(screen.getByRole("button", { name: "₹5000" }));
    await userEvent.click(screen.getByRole("button", { name: "Name: empty" }));
    expect(onWrong).toHaveBeenCalledTimes(1);
    expect(screen.getByText("Whose account?")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Ramasamy" }));
    await userEvent.click(screen.getByRole("button", { name: "Name: empty" }));
    await userEvent.click(screen.getByRole("button", { name: "₹500" }));
    await userEvent.click(
      screen.getByRole("button", { name: "Amount: empty" }),
    );
    expect(onDone).toHaveBeenCalledTimes(1);
  });

  it("an unknown task type still lets the story go on", async () => {
    const { onDone } = renderTask({ type: "something_new" });
    await userEvent.click(screen.getByRole("button", { name: /Next/ }));
    expect(onDone).toHaveBeenCalledTimes(1);
  });
});
