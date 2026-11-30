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
        <Route path="/kadhaikalam" element={<p>Kadhaikalam page</p>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe("Home page (Marutham)", () => {
  it("shows the heading, the four cards and the journey, with no girl and no Marutham scroll", () => {
    renderPage();
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
      "Enter a World,Live the Experience",
    );
    const cards = within(
      screen.getByRole("region", { name: "What you can do" }),
    );
    for (const title of [
      "Immersive Experience",
      "Kadhaikalam",
      "Family Circle",
    ]) {
      expect(
        cards.getByRole("button", { name: new RegExp(title) }),
      ).toBeInTheDocument();
    }
    expect(cards.queryByRole("button", { name: /Context Lens/ })).toBeNull();
    const journey = screen
      .getByRole("heading", { name: "The Marutham Journey" })
      .closest("section") as HTMLElement;
    expect(within(journey).getAllByRole("listitem")).toHaveLength(5);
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

  it("says Immersive Experience is coming soon, and opens Kadhaikalam from its card", async () => {
    renderPage();
    await userEvent.click(
      screen.getByRole("button", { name: /Immersive Experience/ }),
    );
    expect(screen.getByRole("status")).toHaveTextContent(
      "Immersive Experience is coming soon.",
    );
    await userEvent.click(screen.getByRole("button", { name: /Kadhaikalam/ }));
    expect(screen.getByText("Kadhaikalam page")).toBeInTheDocument();
  });

  it("opens the Family Circle page from its card", async () => {
    renderPage();
    await userEvent.click(
      screen.getByRole("button", { name: /Family Circle/ }),
    );
    expect(screen.getByText("Family Circle page")).toBeInTheDocument();
  });
});
