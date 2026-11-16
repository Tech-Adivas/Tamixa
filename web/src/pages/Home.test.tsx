import { describe, it, expect, beforeAll, beforeEach } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import Home from "./Home";
import { ISLANDS, challengeForDay, islandStars, levelFor, resetProgressForTests, type ProgressState } from "./home/progress";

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

beforeEach(() => {
  window.localStorage.clear();
  resetProgressForTests();
});

describe("Home page", () => {
  it("greets kids in Tamil and links sign-up and sign-in", () => {
    renderHome();
    const h1 = screen.getByRole("heading", { level: 1 });
    expect(h1).toHaveTextContent("தமிழோடு விளையாடு!");
    expect(h1).toHaveTextContent("Discover the Magic of Tamil Stories & Songs");
    expect(screen.getByRole("link", { name: "Start Your Adventure" })).toHaveAttribute("href", "/register");
    expect(screen.getAllByRole("link", { name: "Sign In" })[0]).toHaveAttribute("href", "/login");
    const nav = screen.getByRole("navigation", { name: "Main" });
    for (const label of ["Home", "Stories", "Songs", "Learn Tamil", "Explore Culture"]) {
      expect(within(nav).getByRole("link", { name: label })).toBeInTheDocument();
    }
  });

  it("opens a treasure book preview with the real verse and earns a Wisdom Mountain star", async () => {
    const user = userEvent.setup();
    renderHome();
    await user.click(screen.getByRole("button", { name: "Explore Thirukkural" }));
    expect(screen.getByText("எண்ணென்ப ஏனை எழுத்தென்ப இவ்விரண்டும்")).toBeInTheDocument();
    expect(screen.getByText("Kural 392")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Wisdom Mountain: 1 of 3 stars/ })).toBeInTheDocument();
  });

  it("shows a word for a tapped letter and unlocks the First Letter badge", async () => {
    const user = userEvent.setup();
    renderHome();
    await user.click(screen.getByRole("button", { name: "Letter aa, as in aadu" }));
    expect(await screen.findByText("aadu · goat")).toBeInTheDocument();
    const badge = screen.getByText("First Letter").closest("li");
    expect(badge).toHaveClass("is-earned");
  });

  it("celebrates a correct answer in the letter match game", async () => {
    const user = userEvent.setup();
    renderHome();
    // Round 0 asks about இலை (ilai), which starts with இ.
    expect(screen.getByText("இலை")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Letter i" }));
    expect(screen.getByText(/Yes! Well done!/)).toBeInTheDocument();
  });

  it("steps through story scenes", async () => {
    const user = userEvent.setup();
    renderHome();
    expect(screen.getByText("In the city of Poompuhar lived Kannagi and Kovalan.")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Next scene" }));
    expect(await screen.findByText("They travelled to Madurai to start a new life.")).toBeInTheDocument();
  });
});

describe("learning progress rules", () => {
  const base: ProgressState = { seen: {}, matches: 0, day: "2026-11-16", today: {}, todayMatches: 0 };

  it("awards island stars at each threshold", () => {
    const stories = ISLANDS.find((i) => i.id === "stories")!;
    expect(islandStars(stories, base)).toBe(0);
    expect(islandStars(stories, { ...base, seen: { "story:kannagi": true } })).toBe(1);
    expect(islandStars(stories, { ...base, seen: { "story:kannagi": true, "story:amudhasurabhi": true, "story:suttapazham": true } })).toBe(3);
  });

  it("grows a level every three stars and picks a stable daily challenge", () => {
    expect(levelFor(0).name).toBe("Seed");
    expect(levelFor(3).name).toBe("Sprout");
    expect(levelFor(15).nextAt).toBeNull();
    expect(challengeForDay("2026-11-16").id).toBe(challengeForDay("2026-11-16").id);
  });
});
