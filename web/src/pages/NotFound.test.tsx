import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import NotFound from "./NotFound";

const routerFuture = { v7_startTransition: true, v7_relativeSplatPath: true } as const;

describe("NotFound", () => {
  it("names the missing address and links back to the home page and sign-in", () => {
    render(
      <MemoryRouter future={routerFuture} initialEntries={["/no-such-page"]}>
        <NotFound />
      </MemoryRouter>,
    );
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(/பக்கம் கிடைக்கவில்லை\s*Page not found/);
    expect(screen.getByText("/no-such-page")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Go to the home page/ })).toHaveAttribute("href", "/");
    expect(screen.getByRole("link", { name: /Sign in/ })).toHaveAttribute("href", "/login");
    expect(screen.getByRole("button", { name: /Go back/ })).toBeInTheDocument();
  });
});
