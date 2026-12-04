/** Smoke tests of the Memory Match and Tangram screens (render, preview → play, tap a card, select / rotate a piece). */
import { act, cleanup, fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import TangramGameScreen from "../tangram/TangramGameScreen";
import TangramLevelSelectScreen from "../tangram/TangramLevelSelectScreen";
import MemoryGameScreen from "./MemoryGameScreen";
import MemoryLevelSelectScreen from "./MemoryLevelSelectScreen";

beforeAll(() => {
  // Offline: reward calls fail and the games keep working.
  vi.stubGlobal("fetch", vi.fn(() => Promise.reject(new TypeError("offline"))));
  vi.stubGlobal(
    "ResizeObserver",
    class {
      observe() {}
      disconnect() {}
    },
  );
  Object.defineProperty(HTMLElement.prototype, "clientWidth", { configurable: true, get: () => 360 });
  Object.defineProperty(HTMLElement.prototype, "clientHeight", { configurable: true, get: () => 560 });
});
afterEach(() => {
  cleanup();
  vi.useRealTimers();
});

const at = (url: string, path: string, element: JSX.Element) =>
  render(
    <MemoryRouter initialEntries={[url]}>
      <Routes>
        <Route path={path} element={element} />
      </Routes>
    </MemoryRouter>,
  );

describe("Memory Match screens", () => {
  it("level grid opens level 1 and locks level 2", () => {
    at("/memory-match", "/memory-match", <MemoryLevelSelectScreen />);
    expect(screen.getByRole("button", { name: /Level 1, Baby Animals/ })).toBeEnabled();
    expect(screen.getByRole("button", { name: /Level 2, .*Locked/ })).toBeDisabled();
  });

  it("previews the cards, then turns them face down for play", () => {
    vi.useFakeTimers();
    at("/memory-match/play/1", "/memory-match/play/:level", <MemoryGameScreen />);
    expect(screen.getAllByRole("button", { name: /^Card \d, 🐣|^Card \d, \S/ }).length).toBe(4);
    act(() => {
      vi.advanceTimersByTime(5_200);
    });
    const down = screen.getAllByRole("button", { name: /face down/ });
    expect(down.length).toBe(4);
    fireEvent.click(down[0]);
    expect(screen.getAllByRole("button", { name: /face down/ }).length).toBe(3);
  });
});

describe("Tangram screens", () => {
  it("level grid shows stages and opens level 1", () => {
    at("/tangram", "/tangram", <TangramLevelSelectScreen />);
    expect(screen.getByRole("button", { name: /^Level 1$/ })).toBeEnabled();
  });

  it("keyboard picks a piece and rotates it", () => {
    at("/tangram/play/1", "/tangram/play/:level", <TangramGameScreen />);
    const rotate = screen.getByRole("button", { name: "Rotate" });
    expect(rotate).toBeDisabled();
    expect(screen.getByRole("application")).toBeInTheDocument();
    // Level 1 pre-places five helper pieces; the small triangles (keys 4, 5) are free.
    fireEvent.keyDown(window, { key: "4" });
    expect(screen.getByRole("button", { name: "Rotate" })).toBeEnabled();
    fireEvent.keyDown(window, { key: "Escape" });
    fireEvent.click(screen.getByRole("button", { name: "Rotate" }));
    expect(screen.getByRole("application")).toBeInTheDocument();
  });
});
