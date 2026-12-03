/** Port of mobile `commonTest/.../discovery/DoYouKnowTest.kt`. */
import { describe, expect, it } from "vitest";
import { EMPTY_SAVE, ageGroupForAge, profileOf, sanitizeSave, type ChoicePrompt, type ClaimType, type ContentStatus, type Discovery, type DiscoveryCategory, type DiscoverySave, type InteractionType, type LocalDate, type ProfileDiscoveryState, type AgeVersion } from "./model";
import { DoYouKnowRepository, QUEUE_SIZE, type DiscoveryProfile, type TodayState } from "./repository";
import { UTC_ZONE, activeSeasonalTags, ageFrom, dayLabel, discoveryStages, exploreLinkFromKey, plusDays, selectDaily, symbolAngle } from "./rules";
import { explorePath } from "./links";
import { findRelatedActivity } from "./relatedActivities";

const t = (s: string) => ({ en: s });
const q: ChoicePrompt = { prompt: t("Which?"), choices: [{ emoji: "🐙", label: t("Octopus") }, { emoji: "🐬", label: t("Dolphin") }, { emoji: "🐢", label: t("Turtle") }], correctIndex: 0 };
const ver = (withQuestion = true): AgeVersion => ({ teaser: t("teaser"), short: t("short"), detail: t("detail"), voice: t("voice"), question: withQuestion ? q : null });

const ALL_CATEGORIES: DiscoveryCategory[] = ["animals", "india", "space", "body", "nature", "science", "dinosaurs", "inventions", "art", "earth"];

function fact(
  id: string,
  category: DiscoveryCategory = "animals",
  opts: { status?: ContentStatus; claim?: ClaimType; asOf?: LocalDate; reviewAgainBy?: LocalDate; seasonal?: string[]; interaction?: InteractionType; activity?: string } = {},
): Discovery {
  return {
    id,
    category,
    status: opts.status ?? "published",
    interactionType: opts.interaction ?? "guess",
    age4to6: ver(),
    age7to10: ver(),
    title: t(id),
    claimType: opts.claim ?? "established",
    asOf: opts.asOf ?? null,
    reviewAgainBy: opts.reviewAgainBy ?? null,
    animationTemplate: "animal",
    illustration: { emoji: "🐙" },
    seasonalTags: opts.seasonal ?? [],
    reviewQuestion: q,
    relatedActivityId: opts.activity ?? null,
  };
}

class Clock {
  constructor(
    public date: LocalDate,
    public hour = 9,
  ) {}
  millis = () => UTC_ZONE.startOfDay(this.date) + this.hour * 3_600_000;
  nextDay(days = 1) {
    this.date = plusDays(this.date, days);
  }
}

class Fixture {
  saved: DiscoverySave = EMPTY_SAVE;
  online = true;
  clock: Clock;
  events: string[] = [];
  anna: DiscoveryProfile = { id: "child-1", ageGroup: "age7to10" };
  ben: DiscoveryProfile = { id: "child-2", ageGroup: "age4to6" };
  constructor(
    public library: Discovery[],
    startDate: LocalDate = "2026-11-02",
  ) {
    this.clock = new Clock(startDate);
  }
  /** A fresh repository over the same persisted save = an app restart / page reload. */
  repo() {
    return new DoYouKnowRepository({
      store: { get: () => this.saved, set: (s) => (this.saved = s) },
      source: {
        publishedLibrary: async () => {
          if (!this.online) throw new Error("offline");
          return this.library.filter((d) => d.status === "published");
        },
      },
      profiles: { current: async () => null },
      analytics: (e) => this.events.push(e),
      now: this.clock.millis,
      zone: () => UTC_ZONE,
    });
  }
  profile(id: string): ProfileDiscoveryState {
    return profileOf(this.saved, id);
  }
}

function idOf(s: TodayState): string {
  if (s.kind !== "ready") throw new Error(`expected ready, got ${s.kind}`);
  return s.discovery.id;
}

describe("daily assignment", () => {
  const mixed = [fact("a1", "animals"), fact("s1", "space"), fact("b1", "body"), fact("n1", "nature"), fact("i1", "india"), fact("x1", "science")];

  it("same fact all day and across app restarts", async () => {
    const f = new Fixture(mixed);
    const first = idOf(await f.repo().today(f.anna));
    f.clock.hour = 23;
    expect(idOf(await f.repo().today(f.anna))).toBe(first);
    expect(idOf(await f.repo().today(f.anna))).toBe(first);
  });

  it("next local day assigns the next new fact", async () => {
    const f = new Fixture(mixed);
    const r = f.repo();
    const day1 = idOf(await r.today(f.anna));
    f.clock.nextDay();
    expect(idOf(await r.today(f.anna))).not.toBe(day1);
  });

  it("missed days consume nothing", async () => {
    const f = new Fixture(mixed);
    const r = f.repo();
    expect(idOf(await r.today(f.anna))).toBe("a1");
    f.clock.nextDay(3);
    expect(idOf(await r.today(f.anna))).toBe("s1");
  });

  it("already shown facts are never new again; then Volume explored", async () => {
    const f = new Fixture(mixed);
    const r = f.repo();
    const seen = new Set<string>();
    for (let i = 0; i < mixed.length; i++) {
      const id = idOf(await r.today(f.anna));
      expect(seen.has(id)).toBe(false);
      seen.add(id);
      f.clock.nextDay();
    }
    expect(await r.today(f.anna)).toEqual({ kind: "volumeExplored", volume: 1 });
  });

  it("expired, unpublished, undated records and disabled interactions are excluded", async () => {
    const f = new Fixture([
      fact("draft", "animals", { status: "review" }),
      fact("old-record", "animals", { claim: "countOrRecord", asOf: "2020-01-01", reviewAgainBy: "2026-01-01" }),
      fact("no-dates", "animals", { claim: "countOrRecord" }),
      fact("listen", "animals", { interaction: "listen" }),
      fact("ok"),
    ]);
    expect(idOf(await f.repo().today(f.anna))).toBe("ok");
  });

  it("clock moved backwards does not assign again", async () => {
    const f = new Fixture(mixed);
    const r = f.repo();
    f.clock.nextDay(2);
    const current = idOf(await r.today(f.anna));
    f.clock.nextDay(-1);
    expect(idOf(await r.today(f.anna))).toBe(current);
  });

  it("siblings have independent histories", async () => {
    const f = new Fixture(mixed);
    const r = f.repo();
    expect(idOf(await r.today(f.anna))).toBe("a1");
    expect(idOf(await r.today(f.ben))).toBe("a1");
    r.markViewed(f.anna.id, "a1");
    expect(r.myDiscoveries(f.ben.id)).toHaveLength(0);
    expect(r.myDiscoveries(f.anna.id)).toHaveLength(1);
  });

  it("offline uses the cached queue", async () => {
    const f = new Fixture(mixed);
    const r = f.repo();
    await r.today(f.anna);
    f.online = false;
    f.clock.nextDay();
    expect(idOf(await r.today(f.anna))).toBe("s1");
    expect(Object.keys(f.saved.profiles)).not.toHaveLength(0);
    expect(idOf(await f.repo().today(f.anna))).toBe("s1");
  });

  it("first launch offline is unavailable", async () => {
    const f = new Fixture(mixed);
    f.online = false;
    expect(await f.repo().today(f.anna)).toEqual({ kind: "unavailable" });
  });

  it("queue keeps about seven items", async () => {
    const f = new Fixture(Array.from({ length: 12 }, (_, i) => fact(`f${i + 1}`, ALL_CATEGORIES[(i + 1) % ALL_CATEGORIES.length])));
    await f.repo().today(f.anna);
    expect(f.profile(f.anna.id).queue).toHaveLength(QUEUE_SIZE - 1);
  });

  it("opened today stays the same card", async () => {
    const f = new Fixture(mixed);
    const r = f.repo();
    const id = idOf(await r.today(f.anna));
    r.markViewed(f.anna.id, id);
    const again = await r.today(f.anna);
    expect(again.kind === "ready" && again.discovery.id === id && again.opened).toBe(true);
  });

  it("concurrent callers never assign twice on the same day", async () => {
    const f = new Fixture(mixed);
    const r = f.repo();
    const [a, b] = await Promise.all([r.today(f.anna), r.today(f.anna)]);
    expect(idOf(a)).toBe(idOf(b));
    expect(f.events.filter((e) => e === "daily_discovery_assigned")).toHaveLength(1);
  });

  it("only published content reaches the cache", async () => {
    const f = new Fixture([fact("pub"), fact("draft", "space", { status: "draft" })]);
    await f.repo().today(f.anna);
    expect(Object.keys(f.saved.cachedContent)).toEqual(["pub"]);
  });
});

describe("category variety", () => {
  const today = "2026-11-02";
  const profileWith = (...dailyIds: string[]): ProfileDiscoveryState => ({
    profileId: "p",
    queue: [],
    history: Object.fromEntries(dailyIds.map((id, i) => [id, { discoveryId: id, firstAssignedDate: plusDays(today, -i - 1) }])),
  });

  it("prefers a different category and relaxes when it cannot", () => {
    const cats: Record<string, DiscoveryCategory> = { y: "animals", y2: "space", y3: "body" };
    const animals = fact("animals2", "animals");
    const space = fact("space2", "space");
    const nature = fact("nature1", "nature");
    const p = profileWith("y", "y2", "y3");
    expect(selectDaily([animals, space, nature], p, today, (id) => cats[id], new Set())?.id).toBe("nature1");
    expect(selectDaily([animals, space], p, today, (id) => cats[id], new Set())?.id).toBe("space2");
    expect(selectDaily([animals], p, today, (id) => cats[id], new Set())?.id).toBe("animals2");
  });

  it("seasonal wins but never overrides publishing or expiry", () => {
    const p = profileWith();
    const plain = fact("plain");
    const tiger = fact("tiger", "india", { seasonal: ["world_tiger_day"] });
    const tigerDraft = fact("tiger-draft", "animals", { seasonal: ["world_tiger_day"], status: "draft" });
    expect(selectDaily([tigerDraft, plain, tiger], p, today, () => null, new Set(["world_tiger_day"]))?.id).toBe("tiger");
    expect(selectDaily([tigerDraft, plain], p, today, () => null, new Set(["world_tiger_day"]))?.id).toBe("plain");
    expect(activeSeasonalTags("2026-11-13").has("childrens_day")).toBe(true);
    expect(activeSeasonalTags("2026-10-07").has("space_week")).toBe(true);
    expect(activeSeasonalTags("2026-11-08").has("diwali")).toBe(true);
    expect(activeSeasonalTags("2026-11-20").size).toBe(0);
  });

  it("selection depends only on content, history and calendar", () => {
    const list = [fact("a"), fact("b", "space")];
    const p = profileWith();
    for (let i = 0; i < 5; i++) expect(selectDaily(list, p, today, () => null, new Set())?.id).toBe("a");
  });
});

describe("Remember? reviews", () => {
  it("day 2 and day 7 reviews are scheduled from the first view", async () => {
    const f = new Fixture([fact("octo"), fact("venus", "space")]);
    const r = f.repo();
    await r.today(f.anna);
    r.markViewed(f.anna.id, "octo");
    const h = f.profile(f.anna.id).history.octo;
    const day = 86_400_000;
    const start = UTC_ZONE.startOfDay("2026-11-02");
    expect(h.review2Day?.dueAt).toBe(start + 2 * day);
    expect(h.review7Day?.dueAt).toBe(start + 7 * day);
    expect(h.savedToDiscoveries).toBe(true);

    expect(r.dueReview(f.anna.id)).toBeNull();
    f.clock.nextDay(2);
    const due = r.dueReview(f.anna.id);
    expect(due?.review.kind).toBe("day2");
    r.completeReview(f.anna.id, due!.review, true);
    expect(r.dueReview(f.anna.id)).toBeNull();

    f.clock.nextDay(5);
    const week = r.dueReview(f.anna.id);
    expect(week?.review.kind).toBe("day7");
    r.completeReview(f.anna.id, week!.review, false);
    expect(f.profile(f.anna.id).history.octo.review7Day?.correct).toBe(false);
    expect(f.events).toContain("remember_review_answered");
    expect(f.events).toContain("remember_completed");
  });

  it("overdue reviews appear later and never stack", async () => {
    const f = new Fixture([fact("a"), fact("b", "space"), fact("c", "body")]);
    const r = f.repo();
    for (const id of ["a", "b", "c"]) {
      expect(idOf(await r.today(f.anna))).toBe(id);
      r.markViewed(f.anna.id, id);
      f.clock.nextDay();
    }
    f.clock.nextDay(10);
    const first = r.dueReview(f.anna.id);
    expect(first?.review).toEqual({ discoveryId: "a", kind: "day2" });
    r.completeReview(f.anna.id, first!.review, true);
    expect(r.dueReview(f.anna.id)).toBeNull();
    f.clock.nextDay();
    expect(r.dueReview(f.anna.id)).not.toBeNull();
  });

  it("reviews work offline from cached content", async () => {
    const f = new Fixture([fact("a"), fact("b", "space")]);
    const r = f.repo();
    await r.today(f.anna);
    r.markViewed(f.anna.id, "a");
    f.online = false;
    f.clock.nextDay(2);
    expect(f.repo().dueReview(f.anna.id)?.discovery.id).toBe("a");
  });

  it("re-opening keeps the original schedule and logs a reopen", async () => {
    const f = new Fixture([fact("a")]);
    const r = f.repo();
    await r.today(f.anna);
    r.markViewed(f.anna.id, "a");
    const due = f.profile(f.anna.id).history.a.review2Day?.dueAt;
    f.clock.nextDay();
    r.markViewed(f.anna.id, "a");
    expect(f.profile(f.anna.id).history.a.review2Day?.dueAt).toBe(due);
    expect(f.events).toEqual(["daily_discovery_assigned", "daily_discovery_opened", "daily_discovery_reopened"]);
  });
});

describe("discovery flow and links", () => {
  it("young children are told first, older children guess first", () => {
    const young = discoveryStages("age4to6", "spotIt", true);
    expect(young[0]).toBe("tell");
    expect(young.indexOf("tell")).toBeLessThan(young.indexOf("choose"));
    expect(young).not.toContain("teaser");
    expect(discoveryStages("age7to10", "guess", true)).toEqual(["teaser", "choose", "reveal", "explain", "goFurther"]);
    expect(discoveryStages("age7to10", "fact", true)).not.toContain("choose");
    expect(ageGroupForAge(6)).toBe("age4to6");
    expect(ageGroupForAge(7)).toBe("age7to10");
  });

  it("related activity points at a real activity; explore keys map to web paths", () => {
    expect(findRelatedActivity(fact("rainbow", "science", { activity: "torn-paper-rainbow" }).relatedActivityId)).not.toBeNull();
    expect(findRelatedActivity("cardboard-robot")?.adultHelp).toBe("required");
    expect(exploreLinkFromKey("learn")).toBe("learn");
    expect(exploreLinkFromKey("ocean-animals-page-that-does-not-exist")).toBeNull();
    expect(explorePath("tales")).toBe("/my-stories");
    expect(explorePath("today")).toBe("/fun");
    expect(explorePath("games")).toBe("/games");
  });
});

describe("helpers", () => {
  it("age from date of birth", () => {
    expect(ageFrom("2020-11-13", "2026-11-12")).toBe(5);
    expect(ageFrom("2020-11-12T00:00:00Z", "2026-11-12")).toBe(6);
    expect(ageFrom("not a date", "2026-11-12")).toBeNull();
    expect(ageFrom("1990-01-01", "2026-11-12")).toBeNull();
  });

  it("seen label", () => {
    const now = UTC_ZONE.startOfDay("2026-11-12") + 10 * 3_600_000;
    expect(dayLabel(now - 3_600_000, now, UTC_ZONE)).toEqual({ kind: "today" });
    expect(dayLabel(now - 86_400_000, now, UTC_ZONE)).toEqual({ kind: "yesterday" });
    expect(dayLabel(UTC_ZONE.startOfDay("2026-11-03"), now, UTC_ZONE)).toEqual({ kind: "date", text: "Nov 3" });
  });

  it("sanitizes malformed saves", () => {
    expect(sanitizeSave("garbage")).toEqual(EMPTY_SAVE);
    expect(sanitizeSave({ profiles: [], cachedContent: null })).toEqual(EMPTY_SAVE);
  });

  it("reveal symbols sit around the subject", () => {
    expect(symbolAngle("animal", 0, 3)).toBeCloseTo(-Math.PI / 2);
    expect(symbolAngle("nature", 1, 3)).toBeCloseTo(Math.PI / 2);
  });
});

describe("bundled content", () => {
  it("every published entry is well-formed and links resolve", async () => {
    // Vite resolves the JSON import (no node typings in this project); the file is the one served at /app/content/.
    const mod = (await import("../../../public/app/content/discovery-volume1.json")) as unknown as { default: { discoveries: Discovery[] } };
    const lib = mod.default;
    expect(lib.discoveries.length).toBeGreaterThan(0);
    for (const d of lib.discoveries.filter((x) => x.status === "published")) {
      for (const p of [d.reviewQuestion, d.age4to6.question, d.age7to10.question]) {
        if (p) expect(p.correctIndex).toBeLessThan(p.choices.length);
      }
      if (d.relatedActivityId) expect(findRelatedActivity(d.relatedActivityId)).not.toBeNull();
      if (d.relatedExploreId) expect(exploreLinkFromKey(d.relatedExploreId)).not.toBeNull();
    }
  });
});
