import { beforeAll, describe, expect, it } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import Experience from "./Experience";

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
  window.IntersectionObserver = Observer as unknown as typeof IntersectionObserver;
});

function renderPage() {
  return render(
    <MemoryRouter initialEntries={["/experience"]}>
      <Experience />
    </MemoryRouter>,
  );
}

describe("Experience page", () => {
  it("shows the Marutham heading, the three ways to play and the sign-in link", () => {
    renderPage();
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("Marutham –Water for Every Field");
    const adventure = screen.getByRole("heading", { name: "Your Adventure Begins" }).closest("section") as HTMLElement;
    for (const t of ["Explore Freely", "Meet the Villagers", "Play Canal Challenge"]) expect(within(adventure).getByText(t)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Sign In to Explore" })).toHaveAttribute("href", "/login");
    expect(screen.queryByText("Guardian Registration")).toBeNull();
    expect(screen.queryByText("Context Lens")).toBeNull();
    expect(screen.queryByRole("link", { name: "Experience" })).not.toBeInTheDocument();
  });

  it("steps through the gameplay concepts and says the spots are coming soon", async () => {
    renderPage();
    expect(screen.getByRole("img", { name: "Gameplay concept 1 of 3" })).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Next concept" }));
    expect(screen.getByRole("img", { name: "Gameplay concept 2 of 3" })).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: /Talk to Farmer/ }));
    expect(screen.getByRole("status")).toHaveTextContent("Talk to Farmer is coming soon.");
  });
});
