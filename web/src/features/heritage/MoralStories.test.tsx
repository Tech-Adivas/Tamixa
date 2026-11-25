import { beforeAll, describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import type { LibraryStory } from "../../lib/api";
import { MoralStories } from "./MoralStories";
import { moralStories, titleWords } from "./libraryStories";

const routerFuture = { v7_startTransition: true, v7_relativeSplatPath: true } as const;

function story(id: number, title: string, graph: unknown = null, theme = "moral"): LibraryStory {
  return {
    id,
    title,
    content: "",
    theme,
    language: "en",
    age: 6,
    childName: "",
    wordCount: 0,
    readingTimeMinutes: 1,
    moral: null,
    audioFileUrl: null,
    status: "PUBLISHED",
    createdAt: "2026-11-23",
    interactiveGraph: graph,
  };
}

beforeAll(() => {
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

function renderRow(stories: LibraryStory[] | null) {
  return render(
    <MemoryRouter future={routerFuture}>
      <MoralStories lang="en" stories={stories} />
    </MemoryRouter>,
  );
}

describe("moralStories", () => {
  it("keeps plain library stories only, newest first", () => {
    const list = moralStories([
      story(1, "Old tale"),
      story(5, "Choose a path", { format: "play_the_story", nodes: [] }),
      story(3, "New tale"),
    ]);
    expect(list.map((s) => s.title)).toEqual(["New tale", "Old tale"]);
  });
});

describe("titleWords", () => {
  it("keeps Tamil letters whole and splits on spaces", () => {
    expect(titleWords("புத்திசாலி  யானை")).toEqual([
      ["பு", "த்", "தி", "சா", "லி"],
      ["யா", "னை"],
    ]);
  });
});

describe("MoralStories", () => {
  it("shows the newest story first with a Listen link that plays it", () => {
    renderRow([story(2, "The Thirsty Crow"), story(7, "The Honest Woodcutter")]);
    expect(screen.getByRole("heading", { name: /நீதிக் கதைகள்.*Neethi Kadhaikal/ })).toBeInTheDocument();
    expect(screen.getByText("W")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /^Listen$/ })).toHaveAttribute("href", "/stories?tab=library");
    expect(screen.getByRole("button", { name: "Choose The Thirsty Crow" })).toBeInTheDocument();
  });

  it("moves to the next story with the arrow", async () => {
    renderRow([story(2, "The Thirsty Crow"), story(7, "The Honest Woodcutter")]);
    await userEvent.click(screen.getByRole("button", { name: "Next story" }));
    expect(screen.getByRole("link", { name: "Listen: The Thirsty Crow" })).toBeInTheDocument();
  });

  it("shows unlit lanterns and a note while the library has no moral stories", () => {
    renderRow([story(5, "Choose a path", { format: "play_the_story", nodes: [] })]);
    expect(screen.getByText(/lanterns light up/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Next story" })).not.toBeInTheDocument();
  });
});
