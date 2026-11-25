import { describe, it, expect, beforeAll } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import Home from "./Home";
import { COLLECTIONS, CONSONANTS, ERAS, THINAI, VOWELS } from "./home/reference";
import { HERO_CARDS } from "./home/homeContent";

const routerFuture = { v7_startTransition: true, v7_relativeSplatPath: true } as const;

function renderHome() {
  return render(
    <MemoryRouter future={routerFuture}>
      <Home />
    </MemoryRouter>,
  );
}

beforeAll(() => {
  // jsdom lacks these browser APIs; reduced motion keeps decorative timers off.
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
  HTMLCanvasElement.prototype.getContext = (() => null) as typeof HTMLCanvasElement.prototype.getContext;
  window.scrollTo = () => {};
  Element.prototype.scrollIntoView = () => {};
  class VisibleObserver {
    constructor(private cb: IntersectionObserverCallback) {}
    observe(target: Element) {
      this.cb([{ isIntersecting: true, target, intersectionRatio: 1 } as IntersectionObserverEntry], this as unknown as IntersectionObserver);
    }
    unobserve() {}
    disconnect() {}
    takeRecords() {
      return [];
    }
  }
  window.IntersectionObserver = VisibleObserver as unknown as typeof IntersectionObserver;
});

describe("Home page", () => {
  it("opens on the featured banner with a page heading and the main navigation", () => {
    renderHome();
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(/Tamil stories, rhymes and games/);
    const nav = screen.getByRole("navigation", { name: "Main" });
    for (const [label, anchor] of [["Home", "#top"]]) {
      expect(within(nav).getByRole("link", { name: label })).toHaveAttribute("href", anchor);
    }
    expect(screen.getAllByRole("link", { name: "Sign In" })[0]).toHaveAttribute("href", "/login");
  });

  it("shows the app's artwork in the curved card row, still when motion is reduced", () => {
    renderHome();
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(/Tamil stories, rhymes and games/);
    const row = screen.getByRole("list", { name: "Inside the Tamixa app" });
    for (const card of HERO_CARDS) expect(within(row).getAllByText(card.title).length).toBeGreaterThan(0);
    // With reduced motion the row does not drift, so there is nothing to pause.
    expect(screen.queryByRole("button", { name: /Pause cards/ })).toBeNull();
  });

  it("has no play buttons, list buttons or player bar before sign-in", () => {
    renderHome();
    expect(screen.queryByRole("button", { name: /^Play$/ })).toBeNull();
    expect(screen.queryByRole("button", { name: /My List/i })).toBeNull();
    expect(screen.queryByRole("link", { name: /My List/i })).toBeNull();
  });

  it("lists the age bands and story themes, with no For parents section", () => {
    renderHome();
    expect(within(screen.getByRole("list", { name: "Age groups in the app" })).getAllByRole("listitem")).toHaveLength(3);
    expect(within(screen.getByRole("list", { name: "Story themes" })).getAllByRole("listitem")).toHaveLength(9);
    expect(document.getElementById("parents")).toBeNull();
    expect(screen.queryByRole("link", { name: "For parents" })).toBeNull();
    expect(screen.getByRole("link", { name: /Create a family account/ })).toHaveAttribute("href", "/register");
  });
});

describe("Create a story", () => {
  it("asks for a name before opening the story", async () => {
    const user = userEvent.setup();
    renderHome();
    await user.click(screen.getByRole("button", { name: "Create a story" }));
    expect(screen.getByRole("alert")).toHaveTextContent("Type your child’s name first.");
    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("shows a visitor a sample story with the child's name in a popup, and closes on Escape", async () => {
    const user = userEvent.setup();
    renderHome();
    await user.type(screen.getByRole("textbox", { name: "Child's name" }), "Meera");
    await user.type(screen.getByRole("textbox", { name: "Story idea (optional)" }), "a trip to the moon");
    await user.click(screen.getByRole("button", { name: "Create a story" }));
    const dialog = screen.getByRole("dialog");
    expect(within(dialog).getByRole("heading", { level: 2 })).toHaveTextContent("Meera");
    expect(within(dialog).getByText(/a trip to the moon/)).toBeInTheDocument();
    expect(within(dialog).getByRole("link", { name: "Sign up free" })).toHaveAttribute("href", "/register");
    await user.keyboard("{Escape}");
    expect(screen.queryByRole("dialog")).toBeNull();
  });
});

describe("reference data", () => {
  it("has unique ids and complete entries", () => {
    const ids = COLLECTIONS.flatMap((c) => c.works.map((w) => w.id));
    expect(new Set(ids).size).toBe(ids.length);
    for (const c of COLLECTIONS) {
      expect(c.works.length).toBeGreaterThan(0);
      for (const w of c.works) {
        expect(w.title && w.tamil && w.author && w.summary).toBeTruthy();
        if (w.verse) expect(w.verse.source).toBeTruthy();
      }
    }
  });

  it("matches the classical counts", () => {
    expect(COLLECTIONS.find((c) => c.id === "ettuthokai")!.works).toHaveLength(8);
    expect(COLLECTIONS.find((c) => c.id === "pathuppattu")!.works).toHaveLength(10);
    expect(COLLECTIONS.find((c) => c.id === "kilkanakku")!.works).toHaveLength(18);
    expect(COLLECTIONS.find((c) => c.id === "epics")!.works).toHaveLength(5);
    expect(COLLECTIONS.find((c) => c.id === "minor-epics")!.works).toHaveLength(5);
    expect(THINAI).toHaveLength(5);
    expect(VOWELS.length + CONSONANTS.length + VOWELS.length * CONSONANTS.length + 1).toBe(247);
    expect(ERAS.length).toBeGreaterThan(0);
  });
});
