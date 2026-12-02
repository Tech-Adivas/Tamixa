/** Port of mobile `commonTest/.../AbacusRunTest.kt` (the store tests run against the pure record functions). */
import { describe, expect, it } from "vitest";
import { ACCURACY_DIFFICULTIES, ABACUS_OPS } from "./questions";
import { KotlinRandom } from "./random";
import { AbacusRuns, AbacusScoring, RunStats, type AbacusRun } from "./run";
import {
  AbacusTutorials,
  SaveView,
  decodeSave,
  decodeSaveText,
  emptySave,
  mergeServerResults,
  recordRun,
  withDailyStage,
  type AbacusSave,
} from "./progress";

function answerAll(start: AbacusRun, firstTry: number): AbacusRun {
  let run = start;
  for (let i = 0; i < 10; i++) {
    const q = RunStats.current(run)!.question;
    if (i >= firstTry) run = AbacusRuns.submit(run, q.answer + 1)[0];
    run = AbacusRuns.next(AbacusRuns.submit(run, q.answer)[0]);
  }
  return run;
}

const R = (seed: number) => KotlinRandom.ofInt(seed);

describe("AbacusRuns", () => {
  it("scoring and stars", () => {
    const perfect = answerAll(AbacusRuns.tick(AbacusRuns.level(1, R(1)), 60_000), 10);
    expect(perfect.end).toBe("complete");
    expect(RunStats.accuracy(perfect)).toBe(100);
    expect(AbacusScoring.stars(perfect)).toBe(3);
    expect(AbacusScoring.total(perfect)).toBe(10 * 100 + 100 + 50);

    const eight = answerAll(AbacusRuns.level(1, R(1)), 8);
    expect(RunStats.accuracy(eight)).toBe(80);
    expect(AbacusScoring.stars(eight)).toBe(2);
    expect(RunStats.points(eight)).toBe(8 * 100 + 2 * 50);
    expect(RunStats.wrongAttempts(eight)).toBe(2);

    const five = answerAll(AbacusRuns.level(1, R(1)), 5);
    expect(AbacusScoring.stars(five)).toBe(1);
  });

  it("no double points", () => {
    let run = AbacusRuns.level(2, R(4));
    const answer = RunStats.current(run)!.question.answer;
    run = AbacusRuns.submit(run, answer)[0];
    const [again, feedback] = AbacusRuns.submit(run, answer);
    expect(feedback).toEqual({ kind: "ignored" });
    expect(RunStats.points(again)).toBe(100);
  });

  it("wrong answer does not block", () => {
    let run = AbacusRuns.level(3, R(4));
    const [afterWrong, feedback] = AbacusRuns.submit(run, 0);
    expect(feedback.kind).toBe("wrong");
    if (feedback.kind === "wrong") expect(feedback.expected).toBe(RunStats.current(run)!.question.answer);
    expect(AbacusRuns.next(run)).toBe(run);
    expect(AbacusRuns.skip(run)).toBe(run);
    run = AbacusRuns.skip(afterWrong);
    expect(run.index).toBe(1);
    expect(run.answers[0].skipped).toBe(true);
  });

  it("timer ends levels and time attack", () => {
    const level = AbacusRuns.level(20);
    expect(level.limitMs).toBe(70_000);
    const late = AbacusRuns.tick(level, 70_001);
    expect(late.end).toBe("time-up");
    expect(AbacusScoring.stars(late)).toBe(0);
    expect(AbacusRuns.submit(late, 1)[0]).toBe(late);
    expect(AbacusRuns.tick(AbacusRuns.tick(level, 30_000), 10_000).elapsedMs).toBe(30_000);

    let attack = AbacusRuns.timeAttack(9);
    for (let i = 0; i < 12; i++) attack = AbacusRuns.next(AbacusRuns.submit(attack, RunStats.current(attack)!.question.answer)[0]);
    expect(attack.answers).toHaveLength(13);
    expect(attack.bestStreak).toBe(12);
    expect(AbacusRuns.tick(attack, 59_999).end).toBe("none");
    expect(AbacusRuns.tick(attack, 60_000).end).toBe("complete");
    expect(attack.answers[attack.answers.length - 1].question.stage).toBeGreaterThan(1);
  });

  it("endless ends on first mistake", () => {
    let run = AbacusRuns.endless(5);
    for (let i = 0; i < 7; i++) run = AbacusRuns.next(AbacusRuns.submit(run, RunStats.current(run)!.question.answer)[0]);
    expect(run.end).toBe("none");
    expect(run.limitMs).toBeNull();
    run = AbacusRuns.submit(run, RunStats.current(run)!.question.answer + 1)[0];
    expect(run.end).toBe("mistake");
    expect(RunStats.correct(run)).toBe(7);
    expect(AbacusRuns.stop(AbacusRuns.endless(5)).end).toBe("stopped");
  });

  it("open-ended runs are reproducible from their seed", () => {
    const a = AbacusRuns.timeAttack(42);
    const b = AbacusRuns.timeAttack(42);
    expect(a.answers[0].question).toEqual(b.answers[0].question);
  });

  it("accuracy challenge has ten mixed questions", () => {
    ACCURACY_DIFFICULTIES.forEach((difficulty, ordinal) => {
      const run = AbacusRuns.accuracy(difficulty, false, R(ordinal));
      expect(run.answers).toHaveLength(10);
      expect(run.limitMs).toBeNull();
      expect(new Set(run.answers.map((a) => a.question.op))).toEqual(new Set(ABACUS_OPS));
      const [lo, hi] = difficulty === "easy" ? [1, 2] : difficulty === "medium" ? [2, 3] : [4, 5];
      expect(run.answers.every((a) => a.question.stage >= lo && a.question.stage <= hi)).toBe(true);
    });
    expect(AbacusRuns.accuracy("easy", true).limitMs).toBe(AbacusRuns.ACCURACY_TIMER_MS);
  });

  it("tutorials appear at the right levels", () => {
    expect(AbacusTutorials.requiredBefore(1, [])).toBe("basics");
    expect(AbacusTutorials.requiredBefore(1, ["basics"])).toBe("add");
    expect(AbacusTutorials.requiredBefore(2, ["basics"])).toBeNull();
    expect(AbacusTutorials.requiredBefore(6, ["basics", "add"])).toBe("sub");
    expect(AbacusTutorials.requiredBefore(11, ["basics", "add", "sub"])).toBe("mul");
    expect(AbacusTutorials.requiredBefore(16, ["basics", "add", "sub", "mul"])).toBe("div");
    expect(AbacusTutorials.requiredBefore(16, AbacusTutorials.all)).toBeNull();
  });
});

describe("progress", () => {
  const record = (s: AbacusSave, run: AbacusRun, date = "2026-11-06") => recordRun(s, run, date);

  it("progress survives restart and unlocks", () => {
    let save: AbacusSave = { ...emptySave(), playerId: "p1" };
    expect(SaveView.isUnlocked(save, 1)).toBe(true);
    expect(SaveView.isUnlocked(save, 2)).toBe(false);

    save = record(save, AbacusRuns.tick(AbacusRuns.level(1, R(2)), 999_000)).save;
    expect(SaveView.isUnlocked(save, 2)).toBe(false);

    const first = record(save, answerAll(AbacusRuns.level(1, R(2)), 6));
    save = first.save;
    expect(first.outcome.stars).toBe(1);
    expect(first.outcome.firstCompletion).toBe(true);
    expect(SaveView.isUnlocked(save, 2)).toBe(true);
    expect(SaveView.isUnlocked(save, 3)).toBe(false);

    save = record(save, answerAll(AbacusRuns.level(1, R(3)), 10)).save;
    save = record(save, answerAll(AbacusRuns.level(1, R(4)), 7)).save;
    save = { ...save, tutorialsSeen: [...save.tutorialsSeen, "basics"], suspended: AbacusRuns.level(2, R(5)) };

    const reopened = decodeSave(JSON.parse(JSON.stringify(save)));
    expect(SaveView.best(reopened, 1).stars).toBe(3);
    expect(SaveView.best(reopened, 1).plays).toBe(4);
    expect(SaveView.totalStars(reopened)).toBe(3);
    expect(SaveView.completedLevels(reopened)).toBe(1);
    expect(reopened.tutorialsSeen).toContain("basics");
    expect(reopened.suspended?.level).toBe(2);
    expect(reopened.playerId).toBe("p1");
    expect(SaveView.opStats(reopened, "add").attempted).toBe(30);
  });

  it("daily counts once per day", () => {
    let save = withDailyStage({ ...emptySave(), playerId: "p1" }, "2026-11-06");
    const stage = save.dailyStage;
    const run = answerAll(AbacusRuns.daily("2026-11-06", "p1", stage, false), 9);
    const r1 = record(save, run);
    expect(r1.outcome.officialDaily).toBe(true);
    save = r1.save;
    const again = answerAll(AbacusRuns.daily("2026-11-06", "p1", stage, true), 10);
    const r2 = record(save, again);
    expect(r2.outcome.officialDaily).toBe(false);
    save = r2.save;
    expect(save.daily).toHaveLength(1);
    expect(SaveView.dailyRecord(save, "2026-11-06")?.score).toBe(AbacusScoring.total(run));
    expect(SaveView.dailyStreak(save, "2026-11-06")).toBe(1);
    save = withDailyStage(save, "2026-11-07");
    save = record(save, answerAll(AbacusRuns.daily("2026-11-07", "p1", save.dailyStage, false), 10), "2026-11-07").save;
    expect(SaveView.dailyStreak(save, "2026-11-07")).toBe(2);
    expect(SaveView.dailyStreak(save, "2026-11-08")).toBe(2);
    expect(SaveView.dailyStreak(save, "2026-11-10")).toBe(0);
    expect(SaveView.longestDailyStreak(save)).toBe(2);
  });

  it("mode records keep the best", () => {
    let save = emptySave();
    let run = AbacusRuns.endless(1);
    for (let i = 0; i < 5; i++) run = AbacusRuns.next(AbacusRuns.submit(run, RunStats.current(run)!.question.answer)[0]);
    save = record(save, AbacusRuns.stop(run)).save;
    save = record(save, AbacusRuns.stop(AbacusRuns.endless(2))).save;
    const endless = SaveView.mode(save, "endless");
    expect(endless.plays).toBe(2);
    expect(endless.mostCorrect).toBe(5);
    expect(endless.bestStreak).toBe(5);
    expect(endless.bestScore).toBe(500);
  });

  it("broken saves do not crash", () => {
    expect(decodeSaveText("not json")).toEqual(emptySave());
    expect(decodeSaveText("")).toEqual(emptySave());
    const tampered = decodeSaveText(`{"levels":{"1":{"stars":9,"accuracy":400},"99":{"stars":3}},"tutorialsSeen":["basics","hack"],"dailyStage":40}`);
    expect(SaveView.best(tampered, 1).stars).toBe(3);
    expect(SaveView.best(tampered, 1).accuracy).toBe(100);
    expect(tampered.levels["99"]).toBeUndefined();
    expect(tampered.tutorialsSeen).toEqual(["basics"]);
    expect(tampered.dailyStage).toBe(5);
    const round = decodeSave(JSON.parse(JSON.stringify({ ...tampered, suspended: AbacusRuns.level(5, R(1)) })));
    expect(round.suspended).not.toBeNull();
    expect(round.suspended!.answers).toHaveLength(10);
  });

  it("server stars unlock levels but never lower local bests", () => {
    const local = recordRun(emptySave(), answerAll(AbacusRuns.level(1, R(1)), 10), "2026-11-06").save;
    const merged = mergeServerResults(local, [
      { levelKey: "level-1", bestStars: 1, completions: 1 },
      { levelKey: "level-2", bestStars: 2, completions: 3 },
      { levelKey: "level-99", bestStars: 3, completions: 1 },
      { levelKey: "item-4", bestStars: 3, completions: 1 },
    ]);
    expect(SaveView.best(merged, 1).stars).toBe(3);
    expect(SaveView.best(merged, 2).stars).toBe(2);
    expect(SaveView.isUnlocked(merged, 3)).toBe(true);
    expect(merged.levels["99"]).toBeUndefined();
    expect(mergeServerResults(local, [])).toBe(local);
  });
});
