import { describe, expect, it } from "vitest";
import { RASHOMON_STORIES } from "./storyData";
import { paragraphs } from "./storyText";

/** Every file under public/rashomon, as the site serves it ("/rashomon/..."). */
const PUBLIC_FILES = new Set(Object.keys(import.meta.glob("/public/rashomon/**/*")).map((f) => f.replace(/^\/public/, "")));

describe("Rashomon story data", () => {
  it("has the Tamil story with its four characters, each with words to read", () => {
    const story = RASHOMON_STORIES.find((s) => s.id === "the-night-the-moon-fell");
    expect(story).toBeDefined();
    expect(story?.lang).toBe("ta");
    expect(story?.audio).toBeTruthy();
    expect(story?.opening).toBeTruthy();
    expect(story?.ending).toBeTruthy();
    expect(story?.characters.map((c) => c.id)).toEqual(["muyal", "anil", "valaikkaradi", "aanthai"]);
    for (const c of story?.characters ?? []) {
      expect(c.text.length).toBeGreaterThan(200);
      expect(c.heading).toBeTruthy();
    }
  });

  it("points only at pictures and recordings that exist in /public", () => {
    for (const story of RASHOMON_STORIES) {
      const files = [
        story.image,
        story.audio,
        ...(story.openingScenes ?? []).map((sc) => sc.image),
        ...(story.endingScenes ?? []).map((sc) => sc.image),
        ...story.characters.flatMap((c) => [c.image, c.figure, c.scene, ...(c.scenes ?? []).map((sc) => sc.image)]),
      ].filter((f): f is string => Boolean(f));
      for (const file of files) {
        expect(PUBLIC_FILES.has(file), `${file} is missing from public/`).toBe(true);
      }
    }
  });

  it("uses unique story ids and unique character ids within each story", () => {
    const ids = RASHOMON_STORIES.map((s) => s.id);
    expect(new Set(ids).size).toBe(ids.length);
    for (const story of RASHOMON_STORIES) {
      const cids = story.characters.map((c) => c.id);
      expect(new Set(cids).size).toBe(cids.length);
    }
  });

  it("has subtitles for the whole-story recording: in order, not overlapping, each matching a paragraph", () => {
    for (const story of RASHOMON_STORIES.filter((s) => s.audio)) {
      const t = story.timeline?.full;
      expect(t, `${story.id} has no timeline`).toBeDefined();
      if (!t) continue;
      const expected = [
        ...paragraphs(story.opening ?? "").map((p, i) => [`o${i}`, p]),
        ...story.characters.flatMap((c) => [[`${c.id}-heading`, `${c.heading}.`], ...paragraphs(c.text).map((p, i) => [`${c.id}-s${i}`, p])]),
        ...paragraphs(story.ending ?? "").map((p, i) => [`e${i}`, p]),
      ];
      const cues = t.cues.filter((q) => q.id !== "title");
      expect(cues.map((q) => [q.id, q.text])).toEqual(expected);
      for (let i = 0; i < t.cues.length; i++) {
        expect(t.cues[i].end).toBeGreaterThan(t.cues[i].start);
        if (i > 0) expect(t.cues[i].start).toBeGreaterThanOrEqual(t.cues[i - 1].end - 0.01);
      }
      expect(t.cues[t.cues.length - 1].end).toBeLessThanOrEqual(t.duration);
      expect(t.scenes.length).toBeGreaterThan(1);
      expect(t.scenes.every((sc, i) => i === 0 || sc.start >= t.scenes[i - 1].start)).toBe(true);
    }
  });
});
