import { beforeEach, describe, expect, it, vi } from "vitest";
import { toHomeKural } from "./todayKural";
import { loadDailyPackage, markDailyItemCompleted, needsPackageLoad, resetDailyStoreForTests, type PackageState } from "./store";
import { fetchDailyPackage } from "./api";
import type { DailyItem, DailyPackage } from "./types";

vi.mock("./api", () => ({ fetchDailyPackage: vi.fn() }));
const fetchMock = vi.mocked(fetchDailyPackage);

const kuralItem: DailyItem = {
  id: 11,
  category: "THIRUKKURAL",
  contentDate: "2026-11-05",
  kural: { number: 391, chapterNumber: 40, chapterNameTa: "கல்வி", chapterNameEn: "Learning", sectionNameTa: "பொருட்பால்", sectionNameEn: "Wealth", line1: "கற்க கசடறக் கற்பவை கற்றபின்", line2: "நிற்க அதற்குத் தக" },
};
const pkg = (items: DailyItem[]): DailyPackage => ({ date: "2026-11-05", total: items.length, completed: 0, streakDays: 0, items });

describe("toHomeKural (mobile homeKural)", () => {
  it("maps the kural of the day with the chapter in the content language", () => {
    expect(toHomeKural(pkg([{ id: 1, category: "RIDDLE", contentDate: "2026-11-05" }, kuralItem]), "ta")).toEqual({
      itemId: 11,
      number: 391,
      chapter: "கல்வி",
      line1: "கற்க கசடறக் கற்பவை கற்றபின்",
      line2: "நிற்க அதற்குத் தக",
      completed: false,
    });
    expect(toHomeKural(pkg([kuralItem]), "en")?.chapter).toBe("Learning");
  });

  it("reflects completion", () => {
    const done = { ...kuralItem, progress: { completed: true, attempts: 0, hintsUsed: 0 } };
    expect(toHomeKural(pkg([done]), "en")?.completed).toBe(true);
  });

  it("is null without a package, a kural item or its verified couplet", () => {
    expect(toHomeKural(null, "en")).toBeNull();
    expect(toHomeKural(pkg([{ id: 1, category: "RIDDLE", contentDate: "2026-11-05" }]), "en")).toBeNull();
    expect(toHomeKural(pkg([{ ...kuralItem, kural: null }]), "en")).toBeNull();
  });
});

describe("package cache", () => {
  beforeEach(() => {
    resetDailyStoreForTests();
    fetchMock.mockReset();
  });

  const state = (over: Partial<PackageState>): PackageState => ({ pkg: null, loading: false, failed: false, loadedAt: 0, stale: false, ...over });

  it("decides when a load is needed", () => {
    const now = 1_000_000_000;
    expect(needsPackageLoad(state({}), now)).toBe(true);
    expect(needsPackageLoad(state({ loading: true }), now)).toBe(false);
    expect(needsPackageLoad(state({ failed: true }), now)).toBe(false);
    expect(needsPackageLoad(state({ pkg: pkg([]), loadedAt: now - 60_000 }), now)).toBe(false);
    expect(needsPackageLoad(state({ pkg: pkg([]), loadedAt: now - 11 * 60_000 }), now)).toBe(true);
    expect(needsPackageLoad(state({ pkg: pkg([]), loadedAt: now, stale: true }), now)).toBe(true);
  });

  it("shares one request, caches it, and refetches when forced", async () => {
    fetchMock.mockResolvedValue(pkg([kuralItem]));
    const [a, b] = await Promise.all([loadDailyPackage(), loadDailyPackage()]);
    expect(a).toBe(b);
    expect(fetchMock).toHaveBeenCalledTimes(1);
    await loadDailyPackage();
    expect(fetchMock).toHaveBeenCalledTimes(1);
    await loadDailyPackage(true);
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });

  it("marks completion at once and refetches afterwards", async () => {
    fetchMock.mockResolvedValue(pkg([kuralItem]));
    await loadDailyPackage();
    markDailyItemCompleted(11);
    fetchMock.mockResolvedValue(pkg([{ ...kuralItem, progress: { completed: true, attempts: 0, hintsUsed: 0 } }]));
    const next = await loadDailyPackage();
    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(toHomeKural(next, "en")?.completed).toBe(true);
  });

  it("returns null on failure and waits for an explicit retry", async () => {
    fetchMock.mockRejectedValue(new Error("offline"));
    expect(await loadDailyPackage()).toBeNull();
    expect(await loadDailyPackage()).toBeNull();
    expect(fetchMock).toHaveBeenCalledTimes(1);
    fetchMock.mockResolvedValue(pkg([kuralItem]));
    expect((await loadDailyPackage(true))?.items).toHaveLength(1);
  });
});
