import { beforeAll, beforeEach, describe, expect, it } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import WorldQuizScreen from "./WorldQuizScreen";
import { worldProgress } from "./world";

const routerFuture = { v7_startTransition: true, v7_relativeSplatPath: true } as const;
// The question cards load from a JSON file; under a full parallel test run that can take over the default 1 s.
const LOAD = { timeout: 5000 };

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
});

function renderAt(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]} future={routerFuture}>
      <Routes>
        <Route path="/world/:continentId" element={<WorldQuizScreen />} />
        <Route path="/world" element={<p>Globe</p>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe("WorldQuizScreen", () => {
  beforeEach(() => worldProgress.set({}));

  it("shows the first Asia card with its answer and saves the reading", async () => {
    renderAt("/world/asia");
    expect(await screen.findByText("Which is the biggest continent in the world?", {}, LOAD)).toBeInTheDocument();
    expect(screen.getByText("1 of 20")).toBeInTheDocument();
    // Saving the reading happens just after the card shows, so wait for it.
    await waitFor(() => expect(worldProgress.get().asia).toBe(1));
    await userEvent.click(screen.getByRole("button", { name: "Next" }));
    expect(await screen.findByText("2 of 20", {}, LOAD)).toBeInTheDocument();
    await waitFor(() => expect(worldProgress.get().asia).toBe(2));
  });

  it("opens at the first unread card", async () => {
    worldProgress.set({ asia: 5 });
    renderAt("/world/asia");
    expect(await screen.findByText("6 of 20", {}, LOAD)).toBeInTheDocument();
  });

  it("says questions are coming soon for a continent without cards", async () => {
    renderAt("/world/europe");
    expect(await screen.findByText("Questions coming soon!", {}, LOAD)).toBeInTheDocument();
  });
});
