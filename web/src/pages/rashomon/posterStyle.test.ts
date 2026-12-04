import { describe, expect, it } from "vitest";
import { STYLES, posterStyle } from "./posterStyle";

describe("poster card title styles", () => {
  it("gives each known story its own film-title style", () => {
    const known = [
      posterStyle("the-night-the-moon-fell", "நிலா குளத்தில் விழுந்த இரவு"),
      posterStyle(89, "காணாமல் போன பணம்"),
      posterStyle(90, "சத்திய மாணிக்கம்"),
      posterStyle(91, "பட்டம் அறுந்த நாள்"),
      posterStyle(96, "கண்ணாமூச்சி"),
    ];
    expect(new Set(known).size).toBe(5);
  });

  it("gives any other story one of the styles, always the same one", () => {
    const a = posterStyle(1234, "புதிய கதை");
    expect(STYLES).toContain(a);
    expect(posterStyle(1234, "புதிய கதை")).toBe(a);
  });
});
