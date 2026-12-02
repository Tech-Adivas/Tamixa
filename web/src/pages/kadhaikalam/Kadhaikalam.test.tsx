import { beforeAll, describe, expect, it } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import Kadhaikalam from "./Kadhaikalam";

beforeAll(() => {
  // jsdom lacks matchMedia; reduced motion keeps the entrance animations off.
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

function renderPage() {
  return render(
    <MemoryRouter initialEntries={["/kadhaikalam"]}>
      <Routes>
        <Route path="/kadhaikalam" element={<Kadhaikalam />} />
        <Route
          path="/kadhaikalam/ethir-puthir"
          element={<p>Ethir Puthir page</p>}
        />
      </Routes>
    </MemoryRouter>,
  );
}

describe("Kadhaikalam", () => {
  it("shows the Tamil title and the five sections, with Kadhaikalam current in the top bar", () => {
    renderPage();
    expect(
      screen.getByRole("heading", { level: 1, name: "கதைக்களம்" }),
    ).toBeInTheDocument();
    const sections = within(
      screen.getByRole("list", { name: "Kadhaikalam sections" }),
    );
    expect(sections.getByRole("link", { name: /எதிர் புதிர்/ })).toHaveAttribute(
      "href",
      "/kadhaikalam/ethir-puthir",
    );
    expect(
      sections.getByRole("link", { name: /கதையோடு விளையாடு/ }),
    ).toHaveAttribute("href", "/kadhaikalam/kadhaiyodu-vilaiyadu");
    expect(sections.getByRole("link", { name: /கதை கேளு/ })).toHaveAttribute(
      "href",
      "/kadhaikalam/kathai-kelu",
    );
    expect(sections.getByRole("link", { name: /சொல்லியடி/ })).toHaveAttribute(
      "href",
      "/kadhaikalam/solliyadi",
    );
    expect(sections.getByRole("link", { name: /எதிர்நீச்சல்/ })).toHaveAttribute(
      "href",
      "/kadhaikalam/ethirneechal",
    );
    expect(screen.getByRole("link", { name: "Kadhaikalam" })).toHaveAttribute(
      "aria-current",
      "page",
    );
  });

  it("opens Ethir Puthir", async () => {
    renderPage();
    await userEvent.click(screen.getByRole("link", { name: /எதிர் புதிர்/ }));
    expect(screen.getByText("Ethir Puthir page")).toBeInTheDocument();
  });
});
