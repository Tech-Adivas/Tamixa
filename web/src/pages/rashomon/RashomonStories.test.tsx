import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import type { RashomonStory } from "./storyData";

const stories = vi.hoisted(() => ({ list: [] as RashomonStory[] }));
vi.mock("./storyData", () => ({
  get RASHOMON_STORIES() {
    return stories.list;
  },
}));

import RashomonStories from "./RashomonStories";

const SAMPLE: RashomonStory = {
  id: "the-broken-pot",
  title: "The Broken Pot",
  summary: "A clay pot falls at the village well.",
  audio: "/rashomon/the-broken-pot/full.mp3",
  opening: "Every morning the pot sat by the well.",
  ending: "In the end they made a new pot together.",
  characters: [
    {
      id: "valli",
      name: "Valli",
      role: "the girl at the well",
      intro: "She was drawing water.",
      heading: "Valli's side",
      text: "I only reached for the rope.\n\nThen I heard it crack.",
    },
    {
      id: "murugan",
      name: "Murugan",
      role: "the potter",
      intro: "It was his best pot.",
      heading: "Murugan's side",
      text: "Someone was careless with my best pot.",
    },
  ],
};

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

afterEach(() => {
  stories.list = [];
});

function renderAt(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/stories/ethir-puthir" element={<RashomonStories />} />
        <Route
          path="/stories/ethir-puthir/:storyId"
          element={<RashomonStories />}
        />
      </Routes>
    </MemoryRouter>,
  );
}

describe("Ethir Puthir (Rashomon stories)", () => {
  it("says the stories are on their way while there are none", () => {
    renderAt("/stories/ethir-puthir");
    expect(
      screen.getByRole("heading", { level: 1, name: "எதிர் புதிர்" }),
    ).toBeInTheDocument();
    // The top bar's "Stories" and the back link both lead to the Stories page.
    for (const link of screen.getAllByRole("link", { name: /Stories/ }))
      expect(link).toHaveAttribute("href", "/stories");
    expect(
      screen.getByText("The first stories are on their way"),
    ).toBeInTheDocument();
  });

  it("introduces the characters (nothing to choose), then plays the whole story once", async () => {
    stories.list = [SAMPLE];
    renderAt("/stories/ethir-puthir");
    await userEvent.click(
      screen.getByRole("button", { name: /The Broken Pot/ }),
    );

    // First the Tamixa guide and the word TAMIXA, then the characters.
    let dialog = screen.getByRole("dialog", { name: "The Broken Pot" });
    expect(within(dialog).getByLabelText("Tamixa")).toBeInTheDocument();
    expect(
      within(dialog).getByRole("img", { name: "The Tamixa guide" }),
    ).toBeInTheDocument();
    await userEvent.click(within(dialog).getByRole("button", { name: "Skip" }));

    dialog = screen.getByRole("dialog", { name: "The Broken Pot" });
    const cast = within(
      within(dialog).getByRole("list", { name: "Characters in this story" }),
    );
    expect(cast.getAllByRole("listitem")).toHaveLength(2);
    expect(cast.getByText("Valli")).toBeInTheDocument();
    expect(cast.getByText("It was his best pot.")).toBeInTheDocument();
    // An introduction only: the characters are not buttons.
    expect(cast.queryByRole("button")).toBeNull();

    await userEvent.click(
      within(dialog).getByRole("button", { name: "Play the story" }),
    );
    dialog = screen.getByRole("dialog", { name: "The Broken Pot" });
    expect(
      within(dialog).getByRole("button", { name: "Play" }),
    ).toBeInTheDocument();
    // The picture and the player only: the words are spoken as subtitles, not shown as text.
    expect(within(dialog).queryByLabelText("The story")).toBeNull();

    await userEvent.click(
      within(dialog).getByRole("button", { name: /The characters/ }),
    );
    expect(
      within(screen.getByRole("dialog")).getByRole("button", {
        name: "Play the story",
      }),
    ).toBeInTheDocument();
    await userEvent.keyboard("{Escape}");
    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("shows the story's page: its characters and the whole story to listen to", () => {
    stories.list = [SAMPLE];
    renderAt("/stories/ethir-puthir/the-broken-pot");
    expect(
      screen.getByRole("heading", { level: 1, name: "The Broken Pot" }),
    ).toBeInTheDocument();
    expect(
      within(
        screen.getByRole("list", { name: "Characters in this story" }),
      ).getAllByRole("listitem"),
    ).toHaveLength(2);
    expect(screen.getByRole("button", { name: "Play" })).toBeInTheDocument();
    expect(screen.queryByRole("tab")).toBeNull();
    // The whole story, in order: opening, each side under its heading, ending.
    const text = screen.getByLabelText("The story").textContent ?? "";
    for (const part of [
      "Every morning",
      "Valli's side",
      "Then I heard it crack.",
      "Murugan's side",
      "Someone was careless",
      "In the end",
    ]) {
      expect(text).toContain(part);
    }
    expect(text.indexOf("Valli's side")).toBeLessThan(
      text.indexOf("Murugan's side"),
    );
    expect(text.indexOf("Murugan's side")).toBeLessThan(
      text.indexOf("In the end"),
    );
    expect(screen.getByText(/Who do you believe/)).toBeInTheDocument();
  });

  it("explains when a story address does not exist", () => {
    renderAt("/stories/ethir-puthir/nope");
    expect(
      screen.getByRole("heading", { name: "We couldn't find that story" }),
    ).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /All stories/ })).toHaveAttribute(
      "href",
      "/stories/ethir-puthir",
    );
  });
});
