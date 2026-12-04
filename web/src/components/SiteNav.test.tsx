import { describe, expect, it } from "vitest";
import { render, screen, within } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { SiteNav } from "./SiteNav";

describe("SiteNav", () => {
  it("shows the home page's bar, labelled Site, with Home going back to the home page", () => {
    render(
      <MemoryRouter initialEntries={["/privacy"]}>
        <SiteNav />
      </MemoryRouter>,
    );
    const nav = screen.getByRole("navigation", { name: "Site" });
    expect(within(nav).getByRole("link", { name: "Tamixa home" })).toHaveAttribute("href", "/");
    expect(within(nav).getByRole("link", { name: "Home" })).toHaveAttribute("href", "/");
    expect(within(nav).getByRole("link", { name: "Sign In" })).toHaveAttribute("href", "/login");
    expect(within(nav).getByRole("link", { name: "Family Circle" })).toHaveAttribute("href", "/family-circle");
    // Experience opens from the home page's Immersive Experience card, not the top bar.
    expect(within(nav).queryByRole("link", { name: "Experience" })).not.toBeInTheDocument();
    expect(within(nav).queryByRole("button", { name: /appearance/i })).not.toBeInTheDocument();
  });
});

describe("SiteNav is the same bar on every page", () => {
  it("shows the same links and tools on an app page, marking the current link from the address", () => {
    render(
      <MemoryRouter initialEntries={["/family-circle/anything"]}>
        <SiteNav />
      </MemoryRouter>,
    );
    const nav = screen.getByRole("navigation", { name: "Site" });
    for (const name of ["Home", "Stories", "Family Circle", "About Us"]) {
      expect(within(nav).getByRole("link", { name })).toBeInTheDocument();
    }
    expect(within(nav).getByRole("link", { name: "Stories" })).toHaveAttribute("href", "/stories");
    expect(within(nav).getByRole("link", { name: "Family Circle" })).toHaveAttribute("aria-current", "page");
    expect(within(nav).getByRole("link", { name: "Home" })).not.toHaveAttribute("aria-current");
    expect(within(nav).getByRole("link", { name: "About Us" })).toHaveAttribute("href", "/about");
    // Signed out: no favourites (♥) or notifications (they are for signed-in families).
    expect(within(nav).queryByRole("link", { name: "My favourites" })).not.toBeInTheDocument();
    expect(within(nav).queryByRole("button", { name: "Notifications" })).not.toBeInTheDocument();
  });
});
