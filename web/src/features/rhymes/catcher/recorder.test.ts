import { describe, expect, it } from "vitest";
import { pickRecordingFormat, recordingFileName } from "./recorder";

describe("recorder format", () => {
  it("prefers webm/opus, falls back to mp4", () => {
    expect(pickRecordingFormat(() => true)?.ext).toBe("webm");
    expect(pickRecordingFormat((m) => m === "audio/mp4")).toEqual({ mime: "audio/mp4", ext: "m4a" });
    expect(pickRecordingFormat(() => false)).toBeNull();
  });

  it("names uploads by container", () => {
    expect(recordingFileName("audio/webm;codecs=opus")).toBe("singing.webm");
    expect(recordingFileName("audio/mp4")).toBe("singing.m4a");
    expect(recordingFileName("audio/ogg;codecs=opus")).toBe("singing.ogg");
  });
});
