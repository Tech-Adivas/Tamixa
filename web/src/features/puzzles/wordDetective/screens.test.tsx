/** Smoke tests of the Word Detective screens (render, step navigation, a found word opens the discovery card). */
import { act, cleanup, fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { DetectiveEngine, findCategory } from "./engine";
import { WD_GAME_ROUTE, detectiveGameUrl } from "./paths";
import WordDetectiveGameScreen from "./WordDetectiveGameScreen";
import WordDetectiveHomeScreen from "./WordDetectiveHomeScreen";

beforeAll(() => {
  // Offline: reward / pronunciation calls fail and the game keeps working.
  vi.stubGlobal("fetch", vi.fn(() => Promise.reject(new TypeError("offline"))));
  vi.stubGlobal(
    "ResizeObserver",
    class {
      observe() {}
      disconnect() {}
    },
  );
  Object.defineProperty(HTMLElement.prototype, "clientWidth", { configurable: true, get: () => 320 });
  Object.defineProperty(HTMLElement.prototype, "clientHeight", { configurable: true, get: () => 320 });
});
afterEach(cleanup);

describe("WordDetectiveHomeScreen", () => {
  it("walks Play → language → mode → world → levels", () => {
    render(
      <MemoryRouter initialEntries={["/word-detective"]}>
        <Routes>
          <Route path="/word-detective" element={<WordDetectiveHomeScreen />} />
        </Routes>
      </MemoryRouter>,
    );
    fireEvent.click(screen.getByRole("button", { name: /Play Word Detective/ }));
    fireEvent.click(screen.getByRole("button", { name: /ENGLISH/ }));
    fireEvent.click(screen.getByRole("button", { name: /Word Hunter/ }));
    fireEvent.click(screen.getByRole("button", { name: /Animal Kingdom/ }));
    expect(screen.getByRole("button", { name: /Level 1\./ })).toBeEnabled();
    expect(screen.getByRole("button", { name: /Level 2\./ })).toBeDisabled();
  });
});

describe("WordDetectiveGameScreen", () => {
  it("finding a word by keyboard shows its discovery card", async () => {
    render(
      <MemoryRouter initialEntries={[detectiveGameUrl("en", "WordHunter", "animals", 1)]}>
        <Routes>
          <Route path={WD_GAME_ROUTE} element={<WordDetectiveGameScreen />} />
        </Routes>
      </MemoryRouter>,
    );
    const target = DetectiveEngine.start("en", "WordHunter", findCategory("animals")!, 1)!.puzzle.placed[0];
    const board = screen.getByRole("application");
    const moveTo = (row: number, col: number) => {
      for (let i = 0; i < 8; i++) fireEvent.keyDown(board, { key: "ArrowUp" });
      for (let i = 0; i < 8; i++) fireEvent.keyDown(board, { key: "ArrowLeft" });
      for (let i = 0; i < row; i++) fireEvent.keyDown(board, { key: "ArrowDown" });
      for (let i = 0; i < col; i++) fireEvent.keyDown(board, { key: "ArrowRight" });
    };
    const first = target.cells[0];
    const last = target.cells[target.cells.length - 1];
    moveTo(first.row, first.col);
    fireEvent.keyDown(board, { key: "Enter" });
    moveTo(last.row, last.col);
    await act(async () => {
      fireEvent.keyDown(board, { key: "Enter" });
    });
    expect(screen.getByRole("dialog", { name: target.word.en })).toBeInTheDocument();
    expect(screen.getByText("Did you know?")).toBeInTheDocument();
  });
});
