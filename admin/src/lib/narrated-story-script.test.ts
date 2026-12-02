import { buildNarratedGraph, carryOverMedia, parseNarratedStory, scenesWithoutAudio } from "./narrated-story-script";

const SCRIPT = `# Title — notes the reader skips

## Summary (intro screen)

> தேன்மொழி எங்க போனாலும்,
> அவ நிழலும் கூடவே வரும்.

## Scenes

**s01 · கதை ஆரம்பம்**
> வாங்க, இன்னைக்கு ஒரு கதை கேட்கலாம்.

**s02 · நிழல்**
> முதல் வரி.
> இரண்டாம் வரி.
`;

describe("parseNarratedStory", () => {
  it("reads the summary and the scenes in order", () => {
    const r = parseNarratedStory(SCRIPT);
    expect(r.problems).toEqual([]);
    expect(r.summary).toBe("தேன்மொழி எங்க போனாலும், அவ நிழலும் கூடவே வரும்.");
    expect(r.scenes.map((s) => s.id)).toEqual(["s01", "s02"]);
    expect(r.scenes[1]).toMatchObject({ title: "நிழல்", text: "முதல் வரி. இரண்டாம் வரி." });
    expect(r.totalWords).toBeGreaterThan(0);
  });

  it("normalises s1 to s01 and accepts other separators", () => {
    const r = parseNarratedStory("## Summary\n> hi\n**s1 - a**\n> x\n**s2: b**\n> y");
    expect(r.scenes.map((s) => s.id)).toEqual(["s01", "s02"]);
    expect(r.problems).toEqual([]);
  });

  it("reports empty, out-of-order, too long and markdown scenes", () => {
    const long = "அ ".repeat(2100);
    const r = parseNarratedStory(`## Summary\n> hi\n**s01 · a**\n**s03 · b**\n> ${long}\n**s04 · c**\n> has **bold**`);
    const msgs = r.problems.map((p) => p.message).join(" | ");
    expect(msgs).toContain("s01 has no narration");
    expect(msgs).toContain("expected s02");
    expect(msgs).toContain("too long");
    expect(msgs).toContain("markdown");
  });

  it("asks for a summary and scenes when they are missing", () => {
    const r = parseNarratedStory("just some text");
    expect(r.problems.map((p) => p.message).join(" ")).toMatch(/No summary.*No scenes/);
  });
});

describe("buildNarratedGraph", () => {
  it("chains the scenes and ends on the last one", () => {
    const g = buildNarratedGraph(parseNarratedStory(SCRIPT), { style: "kathai_kelu", narratorVoice: "Leda" });
    expect(g).toMatchObject({ format: "play_the_story", storyStyle: "kathai_kelu", narratorVoice: "Leda", startSegmentId: "s01" });
    const segs = g.segments as Record<string, Record<string, unknown>>;
    expect(segs.s01.nextSegmentId).toBe("s02");
    expect(segs.s02.ending).toBe("truth");
    expect(segs.s02.nextSegmentId).toBeUndefined();
  });
});

describe("carryOverMedia / scenesWithoutAudio", () => {
  it("keeps audio only for scenes whose text did not change", () => {
    const story = parseNarratedStory(SCRIPT);
    const prev = buildNarratedGraph(story, { style: "rashomon", narratorVoice: "Leda" });
    (prev.segments as Record<string, Record<string, unknown>>).s01.audioUrl = "a1.mp3";
    (prev.segments as Record<string, Record<string, unknown>>).s02.audioUrl = "a2.mp3";
    const edited = parseNarratedStory(SCRIPT.replace("இரண்டாம் வரி.", "மாற்றிய வரி."));
    const next = carryOverMedia(buildNarratedGraph(edited, { style: "rashomon", narratorVoice: "Leda" }), prev);
    expect(scenesWithoutAudio(next)).toEqual(["s02"]);
  });
});
