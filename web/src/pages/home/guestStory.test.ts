import { describe, expect, it } from "vitest";
import { buildGuestStory, cleanName, isValidName } from "./guestStory";

describe("guest sample story", () => {
  it("accepts names in any script and rejects digits or symbols", () => {
    expect(isValidName(cleanName("  Meera  "))).toBe(true);
    expect(isValidName("மீரா")).toBe(true);
    expect(isValidName("Anne-Marie O'Neil")).toBe(true);
    expect(isValidName("")).toBe(false);
    expect(isValidName("R2D2")).toBe(false);
    expect(isValidName("<b>")).toBe(false);
    expect(isValidName("a".repeat(31))).toBe(false);
  });

  it("puts the name in the story and gives the same story for the same input", () => {
    const a = buildGuestStory("Arun", "a lost kite");
    expect(a.title).toContain("Arun");
    expect(a.paragraphs.join(" ")).toContain("a lost kite");
    expect(buildGuestStory("Arun", "a lost kite")).toEqual(a);
    expect(buildGuestStory("Arun", "").paragraphs.join(" ")).not.toContain("“”");
  });
});
