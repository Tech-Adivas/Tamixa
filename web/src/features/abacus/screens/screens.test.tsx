import { act, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";

const reportCompletion = vi.fn<(game: string, levelKey: string, stars: number) => Promise<{ kind: "pending" }>>(async () => ({ kind: "pending" }));

vi.mock("../../../kid/rewards", async (importOriginal) => {
  const actual = await importOriginal<typeof import("../../../kid/rewards")>();
  return {
    ...actual,
    reportCompletion: (game: string, levelKey: string, stars: number) => reportCompletion(game, levelKey, stars),
    getLevelResults: async () => [],
  };
});

import { routes } from "../routes";
import { abacusStore } from "../logic/store";
import { AbacusRuns, RunStats } from "../logic/run";
import { AbacusTutorials, DEFAULT_SETTINGS } from "../logic/progress";
import { AbacusStrings as S } from "../strings";
import { AbacusLevels } from "../logic/questions";
import { formatClock } from "../format";

function renderAt(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        {routes.map((r) => (
          <Route key={r.path} path={r.path} element={r.element} />
        ))}
      </Routes>
    </MemoryRouter>,
  );
}

/** Sets each rod from the keyboard (ones rod first), like a keyboard player. */
function setAbacus(value: number) {
  const rods = screen.getAllByRole("spinbutton");
  rods.forEach((rod, i) => fireEvent.keyDown(rod, { key: String(Math.floor(value / 10 ** i) % 10) }));
}

beforeEach(() => {
  reportCompletion.mockClear();
  // No motion (no animation frames) and no sound in tests; lessons already seen.
  abacusStore.setSettings({ ...DEFAULT_SETTINGS, motion: "off", soundEffects: false });
  AbacusTutorials.all.forEach((id) => abacusStore.markTutorialSeen(id));
  abacusStore.clearSuspended();
});

describe("Abacus screens", () => {
  it("shows the home screen with the start button", async () => {
    renderAt("/abacus");
    expect(await screen.findByRole("heading", { name: S.gameTitle() }, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: S.startLearningLevel1() })).toBeInTheDocument();
  });

  it("lists the 20 levels with only level 1 open at first", async () => {
    renderAt("/abacus/levels");
    expect(await screen.findByRole("button", { name: S.levelRowDescriptionUnlocked(1, AbacusLevels.rangeName(1), 0) }, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: S.levelRowDescriptionUnlocked(2, AbacusLevels.rangeName(2), 0) })).toBeNull();
    expect(screen.getByRole("group", { name: S.levelRowDescriptionLocked(2, AbacusLevels.rangeName(2)) })).toBeInTheDocument();
    expect(screen.getAllByRole("group", { name: /./ }).filter((g) => g.classList.contains("ab-card"))).toHaveLength(19);
  });

  it("answers a time-attack question from the keyboard", async () => {
    renderAt("/abacus/play/time-attack/0");
    fireEvent.click(await screen.findByRole("button", { name: S.start() }, { timeout: 5000 }));
    const question = document.querySelector(".ab-question")?.textContent ?? "";
    const m = /^(\d+) ([+−×÷]) (\d+) = \?$/.exec(question);
    expect(m).not.toBeNull();
    const [a, op, b] = [Number(m![1]), m![2], Number(m![3])];
    const answer = op === "+" ? a + b : op === "−" ? a - b : op === "×" ? a * b : a / b;
    setAbacus(answer);
    fireEvent.click(screen.getByRole("button", { name: S.submitAnswer() }));
    expect(await screen.findByText(S.correctPoints(100))).toBeInTheDocument();
  });

  it("finishes a suspended level and reports its stars to the shared rewards", async () => {
    // A level with nine questions already solved first time, paused on the last one.
    let run = AbacusRuns.level(1);
    for (let i = 0; i < 9; i++) {
      run = AbacusRuns.submit(run, RunStats.current(run)!.question.answer)[0];
      run = AbacusRuns.next(run);
    }
    abacusStore.suspendRun(run);
    const last = RunStats.current(run)!.question.answer;

    renderAt("/abacus/play/level/1");
    fireEvent.click(await screen.findByRole("button", { name: S.continueRun(10, formatClock(RunStats.remainingMs(run) ?? 0)) }, { timeout: 5000 }));
    setAbacus(last);
    fireEvent.click(screen.getByRole("button", { name: S.submitAnswer() }));

    expect(await screen.findByText(S.levelCompletedCaps("01"), {}, { timeout: 3000 })).toBeInTheDocument();
    await waitFor(() => expect(reportCompletion).toHaveBeenCalledWith("abacus-speed-maths", "level-1", 3));
    expect(abacusStore.get().suspended).toBeNull();
    await act(async () => {});
  });
});
