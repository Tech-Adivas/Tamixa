import { StrictMode } from "react";
import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";

const generateStory = vi.fn();
vi.mock("../../lib/api", async (orig) => ({ ...(await orig<typeof import("../../lib/api")>()), generateStory: (...a: unknown[]) => generateStory(...a) }));

import { StoryPopup } from "./StoryPopup";

function open(signedIn: boolean) {
  return render(
    <StrictMode>
      <MemoryRouter>
        <StoryPopup request={{ name: "Meera", idea: "a trip to the moon", signedIn }} onClose={() => {}} />
      </MemoryRouter>
    </StrictMode>,
  );
}

describe("StoryPopup", () => {
  it("asks the story service once for a signed-in parent and shows the story", async () => {
    generateStory.mockReset();
    generateStory.mockResolvedValue({ title: "மீராவின் நிலா பயணம்", content: "ஒரு நாள்.\n\nமறு நாள்." });
    open(true);
    expect(await screen.findByRole("heading", { name: "மீராவின் நிலா பயணம்" })).toBeInTheDocument();
    expect(generateStory).toHaveBeenCalledTimes(1);
    expect(generateStory.mock.calls[0][0]).toMatchObject({ childName: "Meera", theme: "a trip to the moon", language: "ta" });
    expect(screen.getByRole("link", { name: "Open my stories" })).toHaveAttribute("href", "/my-stories?tab=mine");
  });

  it("shows an error with Try again, which sends one more request", async () => {
    generateStory.mockReset();
    generateStory.mockImplementationOnce(() => Promise.reject(new Error("down")));
    generateStory.mockImplementationOnce(() => Promise.resolve({ title: "Second go", content: "Text" }));
    open(true);
    await userEvent.click(await screen.findByRole("button", { name: "Try again" }));
    expect(await screen.findByRole("heading", { name: "Second go" })).toBeInTheDocument();
    expect(generateStory).toHaveBeenCalledTimes(2);
  });

  it("never calls the story service for a visitor", () => {
    generateStory.mockReset();
    open(false);
    expect(screen.getByRole("heading", { level: 2 })).toHaveTextContent("Meera");
    expect(generateStory).not.toHaveBeenCalled();
  });
});
