/** Port of mobile `commonTest/.../AbacusTutorialTest.kt`. */
import { describe, expect, it } from "vitest";
import { AbacusMethod, Sorobans } from "./engine";
import { ABACUS_OPS, AbacusMath } from "./questions";
import { AbacusTutorials } from "./progress";
import { AbacusTutorialContent } from "./tutorialContent";

describe("tutorial content", () => {
  it("demos end on their answer", () => {
    for (const id of AbacusTutorials.all) {
      const pages = AbacusTutorialContent.pages(id);
      expect(pages.length).toBeGreaterThan(0);
      for (const page of pages) {
        if (page.kind !== "demo") continue;
        const expected = Number(page.title.split("=").pop()!.trim());
        expect(Sorobans.value(page.steps[page.steps.length - 1].soroban), `${id}: ${page.title}`).toBe(expected);
      }
    }
  });

  it("every operation lesson has examples and two to three practices", () => {
    for (const op of ABACUS_OPS) {
      const pages = AbacusTutorialContent.pages(op);
      expect(pages.filter((p) => p.kind === "demo").length).toBeGreaterThanOrEqual(3);
      const practice = pages.flatMap((p) => (p.kind === "practice" ? [p] : []));
      expect(practice.length >= 2 && practice.length <= 3).toBe(true);
      expect(practice.every((p) => p.op === op && AbacusMath.fits(op, p.a, p.b))).toBe(true);
    }
    const basics = AbacusTutorialContent.basics();
    expect(basics.flatMap((p) => (p.kind === "try" ? [p.target] : []))).toEqual([3, 7, 25, 138]);
    expect(basics.some((p) => p.kind === "free")).toBe(true);
  });

  it("division counts the quotient and multiplication uses repeated addition", () => {
    const steps = AbacusMethod.repeatedAddition(4, 3);
    expect(Sorobans.value(steps[steps.length - 1].soroban)).toBe(12);
    const values = [...new Set(steps.filter((s) => s.rod >= 0).map((s) => Sorobans.value(s.soroban)))].filter((v) => v % 4 === 0);
    expect(values).toEqual([4, 8, 12]);
    const div = AbacusMethod.division(48, 6);
    expect(div[div.length - 1].tally).toBe(8);
  });
});
