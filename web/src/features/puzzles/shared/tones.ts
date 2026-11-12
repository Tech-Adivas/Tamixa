/**
 * The puzzle games' gentle sounds, synthesised in code like mobile `TangramChime` and `MemoryTones` (no audio assets):
 * quick attack, smooth decay and a low peak so they never startle. There is no "wrong" sound.
 * Playback uses Web Audio and never throws; sound is never required to play.
 */
import { logger } from "../../../lib/logger";

export const SAMPLE_RATE = 44_100;

export type Tone = "tap" | "flip" | "match" | "complete" | "chime";

interface Note {
  freq: number;
  start: number;
  decay: number;
}
interface Spec {
  durationMs: number;
  peak: number;
  notes: Note[];
}

/** Specs of `MemoryTones` (tap / flip / match / complete). */
function spec(tone: Exclude<Tone, "chime">): Spec {
  switch (tone) {
    case "tap":
      return { durationMs: 90, peak: 0.18, notes: [{ freq: 880, start: 0, decay: 0.025 }] };
    case "flip":
      return { durationMs: 140, peak: 0.2, notes: [{ freq: 660, start: 0, decay: 0.04 }, { freq: 990, start: 0.03, decay: 0.04 }] };
    case "match":
      return { durationMs: 450, peak: 0.3, notes: [{ freq: 1046.5, start: 0, decay: 0.12 }, { freq: 1568, start: 0.08, decay: 0.14 }] };
    case "complete":
      return {
        durationMs: 1_100,
        peak: 0.3,
        notes: [
          { freq: 523.25, start: 0, decay: 0.18 },
          { freq: 659.25, start: 0.13, decay: 0.18 },
          { freq: 783.99, start: 0.26, decay: 0.2 },
          { freq: 1046.5, start: 0.39, decay: 0.32 },
        ],
      };
  }
}

const SHORT_MAX = 32767;
const clamp16 = (v: number) => Math.max(-32767, Math.min(32767, Math.trunc(v)));

/** Mono 16-bit PCM of a Memory tone (same formula as mobile `MemoryTones.pcm16`). */
export function memoryTonePcm(tone: Exclude<Tone, "chime">, sampleRate = SAMPLE_RATE): Int16Array {
  const s = spec(tone);
  const n = Math.floor((sampleRate * s.durationMs) / 1000);
  const out = new Int16Array(n);
  const fadeSamples = sampleRate * 0.015;
  for (let i = 0; i < n; i++) {
    const t = i / sampleRate;
    let v = 0;
    for (const note of s.notes) {
      const nt = t - note.start;
      if (nt < 0) continue;
      const attack = Math.min(nt / 0.005, 1);
      const env = attack * Math.exp(-nt / note.decay);
      v += env * (Math.sin(2 * Math.PI * note.freq * nt) + 0.2 * Math.sin(2 * Math.PI * note.freq * 2 * nt));
    }
    const tail = Math.min((n - i) / fadeSamples, 1);
    out[i] = clamp16((v / (1.2 * Math.max(s.notes.length, 1))) * tail * s.peak * SHORT_MAX);
  }
  return out;
}

export const CHIME_DURATION_MS = 420;
/** Peak level (0..1 of full scale) of the Tangram chime. */
export const CHIME_PEAK = 0.32;

/** The Tangram "bling" (E6 then B6), same formula as mobile `TangramChime.pcm16`. */
export function tangramChimePcm(sampleRate = SAMPLE_RATE): Int16Array {
  const n = Math.floor((sampleRate * CHIME_DURATION_MS) / 1000);
  const out = new Int16Array(n);
  const notes = [
    { freq: 1318.5, start: 0 },
    { freq: 1975.5, start: 0.075 },
  ];
  for (let i = 0; i < n; i++) {
    const t = i / sampleRate;
    let v = 0;
    for (const note of notes) {
      const nt = t - note.start;
      if (nt < 0) continue;
      const attack = Math.min(nt / 0.006, 1);
      const env = attack * Math.exp(-nt / 0.11);
      v += env * (Math.sin(2 * Math.PI * note.freq * nt) + 0.25 * Math.sin(2 * Math.PI * note.freq * 2 * nt));
    }
    const tail = Math.min((n - i) / (sampleRate * 0.02), 1);
    out[i] = clamp16((v / 2.5) * tail * CHIME_PEAK * SHORT_MAX);
  }
  return out;
}

let ctx: AudioContext | null = null;
const buffers = new Map<Tone, AudioBuffer>();

function audioContext(): AudioContext | null {
  if (ctx) return ctx;
  const Ctor = typeof window !== "undefined" ? window.AudioContext : undefined;
  if (!Ctor) return null;
  ctx = new Ctor();
  return ctx;
}

/** Plays a tone. Never throws (a blocked or missing audio device just stays silent). */
export function playTone(tone: Tone): void {
  try {
    const ac = audioContext();
    if (!ac) return;
    if (ac.state === "suspended") void ac.resume().catch((err: unknown) => logger.debug("puzzles", "audio resume failed", { err: String(err) }));
    let buffer = buffers.get(tone);
    if (!buffer) {
      const pcm = tone === "chime" ? tangramChimePcm(ac.sampleRate) : memoryTonePcm(tone, ac.sampleRate);
      buffer = ac.createBuffer(1, pcm.length, ac.sampleRate);
      const data = buffer.getChannelData(0);
      for (let i = 0; i < pcm.length; i++) data[i] = pcm[i] / SHORT_MAX;
      buffers.set(tone, buffer);
    }
    const src = ac.createBufferSource();
    src.buffer = buffer;
    src.connect(ac.destination);
    src.start();
  } catch (err) {
    logger.debug("puzzles", "tone unavailable", { tone, err: String(err) });
  }
}
