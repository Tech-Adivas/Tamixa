import { describe, it, expect, beforeAll, vi } from "vitest";
import { act, render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import Home from "./Home";
import { COLLECTIONS, CONSONANTS, ERAS, THINAI, VOWELS } from "./home/reference";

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
  it("introduces the Tamil literature reference with navigation to each section", () => {
    renderHome();
    const h1 = screen.getByRole("heading", { level: 1 });
    expect(h1).toHaveTextContent("Welcome to Tamixa");
    expect(h1).toHaveTextContent("தமிக்ஸாவிற்கு வரவேற்கிறோம்");
    expect(screen.getByRole("link", { name: /Explore culture/ })).toHaveAttribute("href", "#traditions");
    const nav = screen.getByRole("navigation", { name: "Main" });
    for (const [label, anchor] of [["App", "#app"], ["About", "#about"], ["Culture", "#traditions"], ["Script", "#script"]]) {
      expect(within(nav).getByRole("link", { name: label })).toHaveAttribute("href", anchor);
    }
    expect(screen.getAllByRole("link", { name: "Sign In" })[0]).toHaveAttribute("href", "/login");
  });

  it("rotates through the five landscapes in the hero carousel", async () => {
    const user = userEvent.setup();
    renderHome();
    const hero = document.getElementById("landscapes") as HTMLElement;
    expect(within(hero).getByText("01 / 05")).toBeInTheDocument();
    expect(hero.querySelector(".tx-hero-name")).toHaveTextContent("Kurinji");

    await user.click(within(hero).getByRole("button", { name: "Next landscape" }));
    expect(within(hero).getByText("02 / 05")).toBeInTheDocument();
    expect(hero.querySelector(".tx-hero-name")).toHaveTextContent("Mullai");

    await new Promise((r) => setTimeout(r, 700));
    await user.click(within(hero).getByRole("button", { name: "Previous landscape" }));
    await new Promise((r) => setTimeout(r, 700));
    await user.click(within(hero).getByRole("button", { name: "Previous landscape" }));
    expect(within(hero).getByText("05 / 05")).toBeInTheDocument();
    expect(hero.querySelector(".tx-hero-name")).toHaveTextContent("Paalai");
  });
});

describe("hero carousel", () => {
  it("stays on a landscape until the visitor moves it", () => {
    vi.useFakeTimers();
    try {
      renderHome();
      const hero = document.getElementById("landscapes") as HTMLElement;
      act(() => vi.advanceTimersByTime(30000));
      expect(within(hero).getByText("01 / 05")).toBeInTheDocument();
      expect(within(hero).getByRole("button", { name: "Next landscape" })).toBeInTheDocument();
      expect(within(hero).getByRole("button", { name: "Previous landscape" })).toBeInTheDocument();
    } finally {
      vi.useRealTimers();
    }
  });
});

describe("about section", () => {
  it("replaces the poets section and links to each part of the page", () => {
    renderHome();
    expect(document.getElementById("poets")).toBeNull();
    const about = document.getElementById("about") as HTMLElement;
    expect(within(about).getByRole("heading", { level: 2 })).toHaveTextContent(/தமிக்ஸா பற்றி\s*About Tamixa/);
    for (const href of ["#landscapes", "#app", "#traditions", "#script"]) {
      expect(about.querySelector(`a[href="${href}"]`)).not.toBeNull();
    }
  });
});

describe("app section", () => {
  it("describes the mobile app's features, games, safety and plans in Tamil and English", () => {
    renderHome();
    const app = document.getElementById("app") as HTMLElement;
    expect(within(app).getByRole("heading", { level: 2 })).toHaveTextContent(/கேள் · கற்றுக் கொள் · ஒளிர்\s*Listen · Learn · Shine/);
    for (const game of ["Word Detective", "Abacus Speed Maths", "Tangram", "Memory Match", "Rhymes Catcher"]) {
      expect(within(app).getByRole("heading", { level: 4, name: new RegExp(game) })).toBeInTheDocument();
    }
    expect(within(app).getByRole("list", { name: "Languages" }).children).toHaveLength(6);
    expect(within(app).getByText("No ads anywhere in the app.")).toBeInTheDocument();
    expect(within(app).getByText("What ages is Tamixa for?")).toBeInTheDocument();
  });
});

describe("hero landscape photos", () => {
  it("puts each landscape's photo behind the carousel, loading only the front ones up front", async () => {
    const user = userEvent.setup();
    renderHome();
    expect(document.getElementById("culture")).toBeNull();
    const photo = (id: string) => document.querySelector<HTMLElement>(`#landscapes [data-photo="${id}"]`)!;
    expect(photo("kurinji").style.backgroundImage).toContain("/landscapes/kurinji.webp");
    expect(photo("kurinji").style.opacity).toBe("1");
    expect(photo("marutham").style.backgroundImage).toBe("");

    await user.click(screen.getByRole("button", { name: "Next landscape" }));
    expect(photo("mullai").style.opacity).toBe("1");
    expect(photo("mullai").style.backgroundImage).toContain("/landscapes/mullai.webp");
    expect(photo("marutham").style.backgroundImage).toContain("/landscapes/marutham.webp");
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
