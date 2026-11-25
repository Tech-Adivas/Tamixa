import { beforeAll, beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import Heritage from "./HeritageHome";
import { HERITAGE_COLLECTIONS, HERITAGE_ITEMS } from "./content";

const routerFuture = { v7_startTransition: true, v7_relativeSplatPath: true } as const;
function HeritageHome() {
  return (
    <MemoryRouter future={routerFuture}>
      <Heritage />
    </MemoryRouter>
  );
}

let currentUser = { id: "u1", email: "mugil@example.com", nickname: "mugil" };
vi.mock("../../contexts/AuthContext", () => ({
  useAuth: () => ({ user: currentUser }),
}));
vi.mock("../../lib/api", () => ({
  getLibraryStories: () => Promise.resolve([]),
}));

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

let n = 0;
beforeEach(() => {
  // A fresh user per test keeps saved bookmarks and progress independent.
  n += 1;
  currentUser = { id: `user-${n}`, email: `reader${n}@example.com`, nickname: "mugil" };
});

describe("heritage content", () => {
  it("fills all eight collections with complete, uniquely identified items", () => {
    expect(HERITAGE_COLLECTIONS).toHaveLength(8);
    const ids = HERITAGE_ITEMS.map((i) => i.id);
    expect(new Set(ids).size).toBe(ids.length);
    for (const c of HERITAGE_COLLECTIONS) {
      expect(HERITAGE_ITEMS.some((i) => i.collection === c.id)).toBe(true);
    }
    for (const i of HERITAGE_ITEMS) {
      expect(i.title && i.tamil && i.summary).toBeTruthy();
    }
    expect(HERITAGE_ITEMS.some((i) => i.format === "listen" && i.verse)).toBe(true);
  });
});

describe("Heritage Home", () => {
  it("greets the reader and lists every collection and piece", () => {
    render(<HeritageHome />);
    expect(screen.getByText(/Mugil/)).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("Tamil heritage, ready to explore");
    for (const c of HERITAGE_COLLECTIONS) {
      expect(screen.getAllByRole("button", { name: new RegExp(c.title) }).length).toBeGreaterThan(0);
    }
    expect(screen.getByText(`${HERITAGE_ITEMS.length} pieces`)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Website/ })).toHaveAttribute("href", "/");
  });

  it("searches and filters by collection", async () => {
    const user = userEvent.setup();
    render(<HeritageHome />);
    await user.type(screen.getByRole("searchbox"), "Pongal");
    expect(screen.getByText("1 piece")).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 3, name: /Pongal/ })).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Clear filters" }));
    const chips = screen.getByRole("group", { name: "Collections" });
    await user.click(within(chips).getByRole("button", { name: "Festivals" }));
    const festivals = HERITAGE_ITEMS.filter((i) => i.collection === "festivals").length;
    expect(screen.getByText(`${festivals} pieces`)).toBeInTheDocument();
  });

  it("bookmarks a piece and shows only bookmarks", async () => {
    const user = userEvent.setup();
    render(<HeritageHome />);
    await user.type(screen.getByRole("searchbox"), "Pongal");
    const mark = screen.getByRole("button", { name: "Add bookmark: Pongal" });
    await user.click(mark);
    expect(screen.getByRole("button", { name: "Remove bookmark: Pongal" })).toHaveAttribute("aria-pressed", "true");
    expect(screen.getByText("1 saved piece")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /View bookmarks/ }));
    expect(screen.getByText("1 piece")).toBeInTheDocument();
  });

  it("opens a piece with its verse, marks it completed and remembers it", async () => {
    const user = userEvent.setup();
    render(<HeritageHome />);
    await user.type(screen.getByRole("searchbox"), "Thirukkural");
    const card = screen.getByRole("heading", { level: 3, name: /Thirukkural/ }).closest("li") as HTMLElement;
    await user.click(within(card).getByRole("button", { name: /Open/ }));

    const dialog = screen.getByRole("dialog");
    expect(within(dialog).getByRole("heading", { level: 2 })).toHaveTextContent("Thirukkural");
    expect(dialog.querySelector(".hh-verse-ta")).not.toBeNull();
    await user.click(within(dialog).getByRole("button", { name: /Mark as completed/ }));
    expect(within(dialog).getByRole("button", { name: /Completed/ })).toHaveAttribute("aria-pressed", "true");

    await user.keyboard("{Escape}");
    expect(screen.queryByRole("dialog")).toBeNull();
    expect(screen.getByText(`1 of ${HERITAGE_ITEMS.length} completed`)).toBeInTheDocument();
    expect(within(screen.getByLabelText("Your progress", { selector: "section" })).getByRole("button", { name: /Thirukkural/ })).toBeInTheDocument();
  });

  it("shows fifteen pieces at first and more on request", async () => {
    const user = userEvent.setup();
    render(<HeritageHome />);
    const cards = () => document.querySelectorAll(".hh-grid > li").length;
    expect(cards()).toBe(15);
    await user.click(screen.getByRole("button", { name: /Show 15 more/ }));
    expect(cards()).toBe(Math.min(30, HERITAGE_ITEMS.length));
    expect(screen.getByText(`Showing 30 of ${HERITAGE_ITEMS.length}`)).toBeInTheDocument();
  });

  it("switches the interface to Tamil", async () => {
    const user = userEvent.setup();
    render(<HeritageHome />);
    await user.click(screen.getByRole("button", { name: "தமிழ்" }));
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("தமிழ் மரபை அறிவோம்");
    expect(screen.getByRole("button", { name: "தமிழ்" })).toHaveAttribute("aria-pressed", "true");
  });
});
