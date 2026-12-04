import { describe, expect, it } from "vitest";
import backup from "../../../public/kadhaikalam/play-stories-backup.json";
import {
  afterChoice,
  allEndings,
  availableChoices,
  endingOf,
  isDecision,
  isKathaiKelu,
  isLearn,
  isRashomon,
  nextSceneFor,
  parsePlayGraph,
  type PlayGraph,
  type PlayStory,
} from "./playStories";

const graph: PlayGraph = {
  format: "play_the_story",
  startSegmentId: "d1",
  segments: {
    d1: {
      text: "Pack the kit or leave now?",
      choices: [
        { id: "kit", label: "Pack", nextSegmentId: "c1", sets: { kit: true } },
        {
          id: "rush",
          label: "Rush",
          nextSegmentId: "c1",
          sets: { rush: true },
        },
      ],
    },
    c1: {
      text: "On the way.",
      nextSegmentId: "n2",
      branches: [{ when: { kit: true }, nextSegmentId: "n1" }],
    },
    n1: { text: "The inhaler was in the bag.", ending: "ready" },
    n2: { text: "The inhaler was at home.", ending: "late" },
    d3: {
      text: "Credit?",
      choices: [
        {
          id: "a",
          label: "Give (kit)",
          nextSegmentId: "n1",
          requires: { kit: true },
        },
        {
          id: "b",
          label: "Give (rush)",
          nextSegmentId: "n2",
          requires: { rush: true },
        },
      ],
    },
  },
  endings: [
    { id: "ready", title: "Prepared" },
    { id: "late", title: "Rushed" },
  ],
};

describe("Play the Story rules (as in the Android app)", () => {
  it("offers only the choices the earlier picks allow, or all of them if none match", () => {
    expect(
      availableChoices(graph.segments.d3, { kit: true }).map((c) => c.id),
    ).toEqual(["a"]);
    expect(
      availableChoices(graph.segments.d3, { rush: true }).map((c) => c.id),
    ).toEqual(["b"]);
    expect(availableChoices(graph.segments.d3, {}).map((c) => c.id)).toEqual([
      "a",
      "b",
    ]);
  });

  it("follows the first branch whose facts match, else the next scene; nothing after a decision or an ending", () => {
    expect(nextSceneFor(graph.segments.c1, { kit: true }, graph)).toBe("n1");
    expect(nextSceneFor(graph.segments.c1, {}, graph)).toBe("n2");
    expect(nextSceneFor(graph.segments.d1, {}, graph)).toBeNull();
    expect(nextSceneFor(graph.segments.n1, {}, graph)).toBeNull();
  });

  it("remembers a choice and forgets what the other options of that decision had set", () => {
    const [kit, rush] = graph.segments.d1.choices!;
    const first = afterChoice({}, kit, graph.segments.d1.choices!);
    expect(first).toEqual({ kit: true });
    expect(afterChoice(first, rush, graph.segments.d1.choices!)).toEqual({
      rush: true,
    });
  });

  it("knows the story's endings and which one a scene reaches", () => {
    expect(allEndings(graph).map((e) => e.id)).toEqual(["ready", "late"]);
    expect(endingOf(graph, graph.segments.n2)).toEqual({
      id: "late",
      title: "Rushed",
    });
    expect(endingOf(graph, graph.segments.c1)).toBeNull();
  });

  it("accepts only Play the Story graphs (as an object or JSON text)", () => {
    expect(parsePlayGraph(JSON.stringify(graph))?.startSegmentId).toBe("d1");
    expect(parsePlayGraph({ ...graph, format: "other" })).toBeNull();
    expect(parsePlayGraph("not json")).toBeNull();
  });
});

describe("the stories backup", () => {
  const stories: PlayStory[] = backup.stories.map((s) => ({
    ...s,
    cover: s.cover ?? null,
    graph: parsePlayGraph(s.graph)!,
  }));

  it("has all 30 stories, sorted into Kadhaikalam sections as on Android", () => {
    expect(stories).toHaveLength(30);
    expect(stories.every((s) => s.graph)).toBe(true);
    expect(stories.filter(isRashomon).map((s) => s.title)).toEqual([
      "காணாமல் போன பணம்",
      "சத்திய மாணிக்கம்",
      "பட்டம் அறுந்த நாள்",
      "கண்ணாமூச்சி",
      "மறைஞ்ச பரிசு",
      "விழுந்த தடி",
      "ஒரே ஒரு லட்டு",
      "லிஃப்ட்டுல ஒரு பூனைக்குட்டி",
    ]);
    expect(stories.filter(isKathaiKelu).map((s) => s.title)).toEqual([
      "பேசும் வானொலி",
      "பேசும் பென்சில் பெட்டி",
      "கனவுப் படகு",
      "பறக்கும் வீடு",
      "தேனீ ராணியின் கடிதம்",
      "தலைகீழ் நாள்",
      "நிழல் ஓடிப்போன நாள்",
      "மேகக் குதிரை",
      "நீலநதிக்குக் கீழ ஒரு நகரம்",
    ]);
    expect(stories.filter(isDecision).map((s) => s.title)).toEqual([
      "புயல் இரவு",
      "ஒரு நாள் கடைக்காரன்",
      "ரயில்ல தொலைஞ்சவன்",
      "ஆஸ்பத்திரி வரிசை",
      "காயம் பட்ட நாய்க்குட்டி",
      "பொருட்காட்சியில ஒரு அழுகுற குழந்தை",
      "கிணத்துல ஒரு ஆட்டுக்குட்டி",
      "கோபம் வந்த நாள்",
      "மாமாவோட ஹெல்மெட்",
    ]);
    expect(stories.filter(isLearn).map((s) => s.id)).toEqual([75, 79, 80, 81]);
  });

  it("never puts a கதை கேளு story in சொல்லியடி, and tells each one straight through (no choices)", () => {
    for (const s of stories.filter(isKathaiKelu)) {
      expect(isDecision(s), s.title).toBe(false);
      for (const seg of Object.values(s.graph.segments))
        expect(seg.choices ?? [], s.title).toHaveLength(0);
    }
  });

  it("gives every Learn with Tamixa task a known kind, a praise and (where set) a hint that exist", () => {
    const known = [
      "choice",
      "drag_and_drop",
      "fill_form",
      "floor_plan",
      "calendar_date",
      "catalogue_search",
    ];
    for (const s of stories.filter(isLearn)) {
      const segs = s.graph.segments;
      const tasks = Object.values(segs).filter((seg) => seg.activity);
      expect(tasks.length, `${s.title} has no tasks`).toBeGreaterThan(0);
      for (const seg of tasks) {
        expect(known).toContain(seg.activity!.type);
        expect(
          segs[seg.activity!.doneSegmentId!],
          `${s.title}: praise missing`,
        ).toBeDefined();
        if (seg.activity!.retrySegmentId)
          expect(segs[seg.activity!.retrySegmentId]).toBeDefined();
      }
    }
  });

  it("leads nowhere missing: every next scene, branch and choice exists, and every scene has a recording", () => {
    for (const s of stories) {
      const ids = new Set(Object.keys(s.graph.segments));
      for (const seg of Object.values(s.graph.segments)) {
        const targets = [
          seg.nextSegmentId,
          ...(seg.branches ?? []).map((b) => b.nextSegmentId),
          ...(seg.choices ?? []).map((c) => c.nextSegmentId),
          seg.activitySegmentId,
          seg.doubtSegmentId,
          seg.explainSegmentId,
        ];
        for (const t of targets.filter(Boolean))
          expect(ids.has(t!), `${s.title}: ${t} is missing`).toBe(true);
        expect(seg.audioUrl, `${s.title}: a scene has no recording`).toMatch(
          /^\/audio\/stories\//,
        );
      }
    }
  });
});
