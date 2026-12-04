import { beforeAll, describe, expect, it } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import MaruthamHome from "./MaruthamHome";

beforeAll(() => {
  // jsdom lacks these browser APIs; reduced motion keeps the entrance animations off.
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
  class Observer {
    observe() {}
    unobserve() {}
    disconnect() {}
    takeRecords() {
      return [];
    }
  }
  window.IntersectionObserver =
    Observer as unknown as typeof IntersectionObserver;
});

function renderPage() {
  return render(
    <MemoryRouter>
      <Routes>
        <Route path="/" element={<MaruthamHome />} />
        <Route path="/family-circle" element={<p>Family Circle page</p>} />
        <Route path="/experience" element={<p>Experience page</p>} />
        <Route path="/stories" element={<p>Kadhaikalam page</p>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe("Home page (Marutham)", () => {
  it("shows the heading and the cards, with no journey, no girl and no Marutham scroll", () => {
    renderPage();
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
      "Enter a World,Live the Experience",
    );
    const cards = within(
      screen.getByRole("region", { name: "What you can do" }),
    );
    for (const title of ["Immersive Experience", "Stories", "Family Circle"]) {
      expect(
        cards.getByRole("link", { name: new RegExp(title) }),
      ).toBeInTheDocument();
    }
    expect(cards.queryByRole("button", { name: /Context Lens/ })).toBeNull();
    expect(screen.queryByText("The Marutham Journey")).toBeNull();
    expect(screen.queryByRole("button", { name: "Enter World" })).toBeNull();
    expect(document.querySelector(".dh-girl")).toBeNull();
  });

  it("shows the arch picture with the village in its opening (still under reduced motion)", () => {
    renderPage();
    expect(
      document.querySelector('.dh-scene-img[src="/marutham/scene-3.webp"]'),
    ).not.toBeNull();
    // The tests ask for reduced motion, so the opening shows the still frame rather than the video.
    expect(
      document.querySelector(
        '.dh-arch-video img[src="/marutham/arch-video-poster.webp"]',
      ),
    ).not.toBeNull();
  });

  it("opens the Experience page from the Immersive Experience card", async () => {
    renderPage();
    await userEvent.click(
      screen.getByRole("link", { name: /Immersive Experience/ }),
    );
    expect(screen.getByText("Experience page")).toBeInTheDocument();
  });

  it("opens Stories from its card", async () => {
    renderPage();
    await userEvent.click(
      within(screen.getByRole("region", { name: "What you can do" })).getByRole(
        "link",
        { name: /^Stories/ },
      ),
    );
    expect(screen.getByText("Kadhaikalam page")).toBeInTheDocument();
  });

  it("opens the Family Circle page from its card", async () => {
    renderPage();
    await userEvent.click(
      within(screen.getByRole("region", { name: "What you can do" })).getByRole(
        "link",
        { name: /Family Circle/ },
      ),
    );
    expect(screen.getByText("Family Circle page")).toBeInTheDocument();
  });
});
