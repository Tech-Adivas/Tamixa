import {
  countWords,
  isSimulatorTheme,
  requiredGraphError,
  resolveCoverSrc,
  segmentStudioLanguageFor,
  segmentsMissingAudio,
  stringifyInteractiveGraphOverlay,
  syncSegmentScripts,
} from "./story-form-helpers";
import { INTERACTIVE_GRAPH_MASTER_LOCALE_KEY } from "@/lib/library-story-admin-constants";
import type { InteractiveSegmentDraft } from "@/lib/library-story-segment-studio";

const seg = (id: string, text: string, audioUrl = ""): InteractiveSegmentDraft => ({
  id,
  text,
  audioUrl,
  imageUrl: "",
  hasChoices: false,
});

describe("story form helpers", () => {
  it("recognises simulator themes", () => {
    expect(isSimulatorTheme("Learn · Simulator · Play the Story")).toBe(true);
    expect(isSimulatorTheme("  Learn · Simulator")).toBe(true);
    expect(isSimulatorTheme("Moral Stories")).toBe(false);
    expect(isSimulatorTheme(null)).toBe(false);
  });

  it("counts words ignoring extra spaces", () => {
    expect(countWords("  ஒரு   நாள்  கடை ")).toBe(3);
    expect(countWords("")).toBe(0);
    expect(countWords(undefined)).toBe(0);
  });

  it("turns a translation overlay into editable JSON", () => {
    expect(stringifyInteractiveGraphOverlay(null)).toBe("");
    expect(stringifyInteractiveGraphOverlay('{"a":1}')).toBe('{"a":1}');
    expect(stringifyInteractiveGraphOverlay({ a: 1 })).toBe('{\n  "a": 1\n}');
  });

  it("keeps absolute cover URLs and rejects blanks", () => {
    expect(resolveCoverSrc("https://cdn.example.com/c.jpg")).toBe("https://cdn.example.com/c.jpg");
    expect(resolveCoverSrc("   ")).toBeNull();
  });

  it("picks the segment studio language from the graph locale", () => {
    expect(segmentStudioLanguageFor(INTERACTIVE_GRAPH_MASTER_LOCALE_KEY, "TA")).toBe("ta");
    expect(segmentStudioLanguageFor("EN", "ta")).toBe("en");
  });

  it("requires a graph only for simulator themes", () => {
    expect(requiredGraphError(false, "")).toBeNull();
    expect(requiredGraphError(true, "  ")).toMatch(/Interactive graph/);
    expect(requiredGraphError(true, "{}")).toBeNull();
  });

  it("lists scenes without audio", () => {
    expect(segmentsMissingAudio([seg("s01", "a", "/x.mp3"), seg("s02", "b"), seg("s03", "c", "  ")]).map((s) => s.id)).toEqual([
      "s02",
      "s03",
    ]);
  });

  it("keeps typed scripts for scenes that still exist and starts new scenes from their text", () => {
    const next = syncSegmentScripts({ s01: "edited", s02: "  ", gone: "old" }, [seg("s01", "a"), seg("s02", "b"), seg("s03", "c")]);
    expect(next).toEqual({ s01: "edited", s02: "b", s03: "c" });
  });
});
