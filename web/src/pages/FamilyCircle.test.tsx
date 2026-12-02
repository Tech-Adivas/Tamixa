import { beforeAll, describe, expect, it } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import FamilyCircle from "./FamilyCircle";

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
    <MemoryRouter initialEntries={["/family-circle"]}>
      <FamilyCircle />
    </MemoryRouter>,
  );
}

describe("Family Circle page", () => {
  it("shows the heading, the four ways to take part, Golden Times and real sign-up links", () => {
    renderPage();
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("Stories that Travel AcrossGenerations");
    const features = within(screen.getByRole("list", { name: "What families can do" }));
    for (const t of ["Tell Your Story", "Golden Times", "Together Learn", "Preserve & Pass On"]) expect(features.getByText(t)).toBeInTheDocument();
    const golden = screen.getByRole("heading", { name: "Golden Times" }).closest("section") as HTMLElement;
    expect(within(golden).getAllByRole("listitem")).toHaveLength(5);
    expect(screen.getByRole("link", { name: "Create Guardian Account" })).toHaveAttribute("href", "/register");
    expect(screen.getAllByRole("link", { name: "Sign In" })[0]).toHaveAttribute("href", "/login");
    expect(screen.getByRole("link", { name: "Family Circle" })).toHaveAttribute("aria-current", "page");
  });

  it("says a Golden Times story is coming soon", async () => {
    renderPage();
    await userEvent.click(screen.getByRole("button", { name: /Village Life Stories/ }));
    expect(screen.getByRole("status")).toHaveTextContent("Village Life Stories is coming soon.");
  });
});
