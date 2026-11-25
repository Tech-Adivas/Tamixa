import { describe, expect, it } from "vitest";
import { render, screen, within } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import type { LibraryStory } from "../../lib/api";
import { ARENA_POSTERS, isPlayTheStory } from "./arena";
import { StoryArena } from "./StoryArena";

const routerFuture = { v7_startTransition: true, v7_relativeSplatPath: true } as const;

function story(id: number, title: string, graph: unknown, extra: Partial<LibraryStory> = {}): LibraryStory {
  return {
    id,
    title,
    content: "",
    theme: "history",
    language: "ta",
    age: 6,
    childName: "",
    wordCount: 0,
    readingTimeMinutes: 1,
    moral: null,
    audioFileUrl: null,
    status: "PUBLISHED",
    createdAt: "2026-11-23",
    interactiveGraph: graph,
    ...extra,
  };
}

function renderArena(stories: LibraryStory[] | null) {
  return render(
    <MemoryRouter future={routerFuture}>
      <StoryArena lang="en" stories={stories} />
    </MemoryRouter>,
  );
}

describe("isPlayTheStory", () => {
  it("matches only the play_the_story graph format", () => {
    expect(isPlayTheStory(story(1, "a", { format: " play_the_story " }))).toBe(true);
    expect(isPlayTheStory(story(2, "b", { format: "point_of_view" }))).toBe(false);
    expect(isPlayTheStory(story(3, "c", undefined))).toBe(false);
    expect(isPlayTheStory(story(4, "d", "play_the_story"))).toBe(false);
  });
});

describe("StoryArena", () => {
  it("shows the four poster cards when the library has no Play the Story stories", () => {
    renderArena([story(1, "Plain story", null)]);
    expect(screen.getByRole("heading", { name: /கதைக்களம்.*Kadhaikalam/ })).toBeInTheDocument();
    const list = screen.getByRole("list");
    expect(within(list).getAllByRole("link")).toHaveLength(ARENA_POSTERS.length);
    expect(screen.getByText("The Clever Elephant").closest("a")).toHaveAttribute("href", "/stories?tab=library");
    expect(screen.getByText("Our Solar System").closest("a")).toHaveAttribute("href", "/fun");
    expect(screen.getByText("The Magic Book")).toBeInTheDocument();
    expect(screen.queryByText("Plain story")).not.toBeInTheDocument();
  });

  it("shows library Play the Story stories instead of the posters", () => {
    renderArena([story(1, "Plain story", null), story(2, "Choose the path", { format: "play_the_story" })]);
    expect(screen.getByText("Choose the path")).toBeInTheDocument();
    expect(screen.queryByText("The Chola King's Journey")).not.toBeInTheDocument();
    expect(screen.queryByText("Plain story")).not.toBeInTheDocument();
  });

  it("keeps the posters while loading", () => {
    renderArena(null);
    expect(screen.getByText("The Chola King's Journey")).toBeInTheDocument();
  });
});

describe("library story covers and tags", () => {
  it("shows the short tag and falls back when the cover file cannot load", async () => {
    const { fireEvent } = await import("@testing-library/react");
    const { container } = renderArena([story(9, "Festival bell", { format: "play_the_story" }, { theme: "Learn · Simulator · Play the Story", coverImageUrl: "https://example.test/missing.jpg" })]);
    expect(screen.getByText("Play the Story")).toBeInTheDocument();
    const img = container.querySelector(".hh-arena-art img")!;
    fireEvent.error(img);
    expect(container.querySelector(".hh-arena-art img")).toBeNull();
    expect(container.querySelector(".hh-arena-art svg")).not.toBeNull();
  });
});
