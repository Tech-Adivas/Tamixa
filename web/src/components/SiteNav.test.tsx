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
    expect(within(nav).getByRole("link", { name: "Get started" })).toHaveAttribute("href", "/register");
    expect(within(nav).getByRole("button", { name: /Switch to (light|dark) appearance/ })).toBeInTheDocument();
  });
});

describe("SiteNav in the app", () => {
  it("carries the app's tabs, marks the current one, and has no My library button", () => {
    render(
      <MemoryRouter initialEntries={["/categories"]}>
        <SiteNav
          appLinks={[
            { to: "/home", label: "Home", icon: null, active: false },
            { to: "/categories", label: "Categories", icon: null, active: true },
          ]}
        />
      </MemoryRouter>,
    );
    const nav = screen.getByRole("navigation", { name: "Site" });
    expect(within(nav).getByRole("link", { name: "Home" })).toHaveAttribute("href", "/home");
    expect(within(nav).getByRole("link", { name: "Categories" })).toHaveAttribute("aria-current", "page");
    expect(within(nav).queryByRole("link", { name: "My library" })).toBeNull();
  });
});
