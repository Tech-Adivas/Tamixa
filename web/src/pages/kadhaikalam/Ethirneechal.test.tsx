import { beforeAll, describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import Ethirneechal from "./Ethirneechal";
import {
  ETHIRNEECHAL_STORIES,
  ethirneechalPicture,
} from "./ethirneechalStories";

/** Every picture under public/kadhaikalam, as the site serves it ("/kadhaikalam/..."). */
const PUBLIC_FILES = new Set(
  Object.keys(import.meta.glob("/public/kadhaikalam/**/*")).map((f) =>
    f.replace(/^\/public/, ""),
  ),
);

beforeAll(() => {
  // jsdom lacks matchMedia; reduced motion keeps the entrance animations off.
  window.matchMedia = ((query: string) => ({
    matches: query.includes("reduce"),
    media: query,
    onchange: null,
    addListener: () => {},
    removeListener: () => {},
    addEventListener: () => {},
    removeEventListener: () => {},
    dispatchEvent: () => false,
  })) as typeof window.matchMedia;
});

describe("Ethirneechal", () => {
  it("has a picture in /public for every story, and unique ids", () => {
    const ids = ETHIRNEECHAL_STORIES.map((s) => s.id);
    expect(new Set(ids).size).toBe(ids.length);
    for (const s of ETHIRNEECHAL_STORIES) {
      const file = ethirneechalPicture(s.id);
      expect(PUBLIC_FILES.has(file), `${file} is missing`).toBe(true);
      expect(s.text.trim().length).toBeGreaterThan(200);
    }
  });

  it("opens a story without a recording with the lesson and a question", async () => {
    render(
      <MemoryRouter>
        <Ethirneechal />
      </MemoryRouter>,
    );
    expect(
      screen.getByRole("heading", { level: 1, name: "எதிர்நீச்சல்" }),
    ).toBeInTheDocument();
    const first = ETHIRNEECHAL_STORIES.find((s) => !s.audio)!;
    const cards = screen.getAllByRole("button", {
      name: new RegExp(first.title),
    });
    expect(cards).toHaveLength(1);
    await userEvent.click(cards[0]);
    const dialog = screen.getByRole("dialog", { name: first.title });
    expect(dialog).toHaveTextContent(first.lesson);
    expect(dialog).toHaveTextContent(first.question);
    await userEvent.keyboard("{Escape}");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("opens a story with a recording like an Ethir Puthir story (the Tamixa opening first)", async () => {
    render(
      <MemoryRouter>
        <Ethirneechal />
      </MemoryRouter>,
    );
    const told = ETHIRNEECHAL_STORIES.find((s) => s.audio)!;
    expect(told.timeline?.full.cues.length).toBeGreaterThan(10);
    await userEvent.click(
      screen.getByRole("button", { name: new RegExp(told.title) }),
    );
    expect(
      screen.getByRole("dialog", { name: told.title }),
    ).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Skip" }));
    // Then the intro screen: the title and summary, no character list, and "Play the story".
    const dialog = screen.getByRole("dialog", { name: told.title });
    expect(dialog).toHaveTextContent(told.summary ?? told.about);
    expect(dialog).not.toHaveTextContent("The characters in this story");
    expect(
      screen.getByRole("button", { name: /Play the story/ }),
    ).toBeInTheDocument();
  });
});
