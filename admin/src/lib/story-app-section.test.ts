import { APP_SECTIONS, APP_SECTION_LABELS, appSectionOf } from "./story-app-section";

const scenes = { s01: { text: "…", choices: [] } };

describe("appSectionOf", () => {
  it("treats stories without scenes as regular", () => {
    expect(appSectionOf(null)).toBe("regular");
    expect(appSectionOf(undefined)).toBe("regular");
    expect(appSectionOf("")).toBe("regular");
    expect(appSectionOf("{not json")).toBe("regular");
    expect(appSectionOf({ format: "play_the_story", segments: {} })).toBe("regular");
  });

  it("splits play_the_story by storyStyle", () => {
    expect(appSectionOf({ format: "play_the_story", storyStyle: "rashomon", segments: scenes })).toBe("ethir_puthir");
    expect(appSectionOf({ format: "play_the_story", storyStyle: " thiraiyattam ", segments: scenes })).toBe(
      "thiraiyattam",
    );
    expect(appSectionOf({ format: "play_the_story", segments: scenes })).toBe("solliyadi");
  });

  it("reads Learn with Tamixa and point-of-view stories", () => {
    expect(appSectionOf({ format: "learn_with_tamixa", segments: scenes })).toBe("learn_with_tamixa");
    expect(appSectionOf({ segments: scenes })).toBe("pov");
  });

  it("accepts the graph as a JSON string, as edit forms keep it", () => {
    expect(appSectionOf(JSON.stringify({ format: "play_the_story", storyStyle: "rashomon", segments: scenes }))).toBe(
      "ethir_puthir",
    );
  });

  it("has a label for every section", () => {
    for (const s of APP_SECTIONS) expect(APP_SECTION_LABELS[s].ta).toBeTruthy();
  });
});
