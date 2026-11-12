import { describe, expect, it } from "vitest";
import { pickVoice, type VoiceLike } from "./speech";
import { summarizeLevels } from "./games";
import type { GameLevelResult } from "../../kid/rewards";

const v = (lang: string, name = lang, localService = false): VoiceLike => ({ lang, name, localService });

describe("pickVoice", () => {
  it("returns null when no voice speaks the language", () => {
    expect(pickVoice([v("en-US"), v("hi-IN")], "ta")).toBeNull();
    expect(pickVoice([], "en")).toBeNull();
  });

  it("prefers the Indian voice, then other regions", () => {
    expect(pickVoice([v("en-US"), v("en_IN"), v("en-GB")], "en")?.lang).toBe("en_IN");
    expect(pickVoice([v("en-US"), v("en-GB")], "en")?.lang).toBe("en-GB");
    expect(pickVoice([v("ta-LK"), v("ta-IN")], "ta")?.lang).toBe("ta-IN");
  });

  it("prefers a local voice among equals and accepts unknown regions", () => {
    expect(pickVoice([v("ta-IN", "remote"), v("ta-IN", "local", true)], "ta")?.name).toBe("local");
    expect(pickVoice([v("en-ZA")], "en")?.lang).toBe("en-ZA");
  });

  it("does not match a language that only shares a prefix", () => {
    expect(pickVoice([v("tal-XX")], "ta")).toBeNull();
  });
});

describe("summarizeLevels", () => {
  it("counts completed levels and best stars", () => {
    const r = (bestStars: number, completions: number) => ({ levelKey: `l${bestStars}${completions}`, bestStars, completions }) as GameLevelResult;
    expect(summarizeLevels([])).toEqual({ completed: 0, stars: 0 });
    expect(summarizeLevels([r(3, 2), r(0, 1), r(0, 0), r(2, 0)])).toEqual({ completed: 3, stars: 5 });
  });
});
