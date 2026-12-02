import { beforeEach, describe, expect, it } from "vitest";
import {
  CONTINENTS,
  continentAt,
  continentById,
  continentNearTap,
  loadQuestionCounts,
  loadQuestions,
  lonDelta,
  projectGlobe,
  ringContains,
  saveRead,
  unprojectGlobe,
  validQuestions,
  worldProgress,
  wrapLon,
  type ContinentShape,
} from "./world";

const asia = continentById("asia")!;
const africa = continentById("africa")!;

describe("globe maths (same cases as the mobile GlobeMathTest)", () => {
  it("puts the centre of the view in the middle of the disc, facing us", () => {
    const p = projectGlobe(80, 18, 80, 18);
    expect(p.x).toBeCloseTo(0, 2);
    expect(p.y).toBeCloseTo(0, 2);
    expect(p.z).toBeCloseTo(1, 2);
  });

  it("hides a point behind the globe", () => {
    expect(projectGlobe(-100, -18, 80, 18).z).toBeLessThan(0);
  });

  it("unprojects what it projects", () => {
    for (const [lon, lat] of [[78, 11], [100, 40], [60, -10], [120, 30]]) {
      const p = projectGlobe(lon, lat, 80, 18);
      const back = unprojectGlobe(p.x, p.y, 80, 18);
      expect(back).not.toBeNull();
      expect(back![0]).toBeCloseTo(lon, 1);
      expect(back![1]).toBeCloseTo(lat, 1);
    }
  });

  it("finds nothing outside the globe", () => {
    expect(unprojectGlobe(0.9, 0.9, 0, 0)).toBeNull();
  });

  it("wraps longitude and turns the short way", () => {
    expect(wrapLon(190)).toBeCloseTo(-170);
    expect(wrapLon(-190)).toBeCloseTo(170);
    expect(lonDelta(170, -170)).toBeCloseTo(20);
    expect(lonDelta(-170, 170)).toBeCloseTo(-20);
  });

  it("tests a point in a ring", () => {
    const square = [0, 0, 10, 0, 10, 10, 0, 10];
    expect(ringContains(square, 5, 5)).toBe(true);
    expect(ringContains(square, 15, 5)).toBe(false);
  });

  const india: ContinentShape = { continent: asia, rings: [[68, 8, 90, 8, 90, 30, 68, 30]] };
  const africaBox: ContinentShape = { continent: africa, rings: [[-15, -30, 45, -30, 45, 30, -15, 30]] };

  it("picks Asia for a tap on India", () => {
    expect(continentAt([africaBox, india], 78, 11)).toBe(asia);
    expect(continentAt([africaBox, india], 20, 0)).toBe(africa);
    expect(continentAt([africaBox, india], 70, -20)).toBeNull();
  });

  it("still picks the land for a tap just off the coast", () => {
    expect(continentAt([india], 79, 5)).toBeNull();
    expect(continentNearTap([india], 0, 0, 79, 5)).toBe(asia);
    expect(continentNearTap([india], 0, 0, 79, -40)).toBeNull();
  });
});

describe("progress", () => {
  beforeEach(() => worldProgress.set({}));

  it("keeps the furthest card read", () => {
    saveRead("asia", 12);
    saveRead("asia", 4);
    expect(worldProgress.get().asia).toBe(12);
    expect(worldProgress.get().europe).toBeUndefined();
  });
});

describe("bundled questions (the mobile app's file)", () => {
  it("has well-formed Asia cards and no cards yet for the other continents", async () => {
    const asiaCards = await loadQuestions("asia");
    expect(asiaCards.length).toBe(20);
    expect(asiaCards[0].q.en).toMatch(/biggest continent/);
    const counts = await loadQuestionCounts();
    expect(Object.keys(counts)).toHaveLength(CONTINENTS.length);
    expect(counts.europe).toBe(0);
  });

  it("drops cards whose answer is out of range", () => {
    const ok = { id: "a", q: { ta: "", en: "" }, options: [{ ta: "", en: "" }, { ta: "", en: "" }], answer: 1, explain: { ta: "", en: "" } };
    expect(validQuestions([ok, { ...ok, id: "b", answer: 2 }, { ...ok, id: "c", options: [ok.options[0]] }])).toEqual([ok]);
  });
});
