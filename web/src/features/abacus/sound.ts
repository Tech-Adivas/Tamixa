/**
 * The soft game tones of mobile `MemoryTones` (Tap, Match, Complete, Bead, TryAgain, TimerTick), synthesised with
 * Web Audio from the same note specs: quick attack, smooth decay, low peak. No audio files, never required to play.
 */
import { logger } from "../../lib/logger";

export type AbacusTone = "tap" | "match" | "complete" | "bead" | "tryAgain" | "timerTick";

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

const SPECS: Record<AbacusTone, Spec> = {
  tap: { durationMs: 90, peak: 0.18, notes: [{ freq: 880, start: 0, decay: 0.025 }] },
  match: { durationMs: 450, peak: 0.3, notes: [{ freq: 1046.5, start: 0, decay: 0.12 }, { freq: 1568, start: 0.08, decay: 0.14 }] },
  bead: { durationMs: 70, peak: 0.16, notes: [{ freq: 520, start: 0, decay: 0.012 }, { freq: 1560, start: 0, decay: 0.006 }] },
  tryAgain: { durationMs: 380, peak: 0.2, notes: [{ freq: 440, start: 0, decay: 0.1 }, { freq: 349.23, start: 0.12, decay: 0.14 }] },
  timerTick: { durationMs: 80, peak: 0.14, notes: [{ freq: 1318.5, start: 0, decay: 0.015 }] },
  complete: {
    durationMs: 1100,
    peak: 0.3,
    notes: [
      { freq: 523.25, start: 0, decay: 0.18 },
      { freq: 659.25, start: 0.13, decay: 0.18 },
      { freq: 783.99, start: 0.26, decay: 0.2 },
      { freq: 1046.5, start: 0.39, decay: 0.32 },
    ],
  },
};

/** Mono samples in -1..1 (same formula as mobile `MemoryTones.pcm16`, without the 16-bit scaling). */
export function toneSamples(tone: AbacusTone, sampleRate: number): Float32Array {
  const s = SPECS[tone];
  const n = Math.floor((sampleRate * s.durationMs) / 1000);
  const out = new Float32Array(n);
  const fadeSamples = sampleRate * 0.015;
  const norm = 1.2 * Math.max(1, s.notes.length);
  for (let i = 0; i < n; i++) {
    const t = i / sampleRate;
    let v = 0;
    for (const note of s.notes) {
      const nt = t - note.start;
      if (nt < 0) continue;
      const env = Math.min(1, nt / 0.005) * Math.exp(-nt / note.decay);
      v += env * (Math.sin(2 * Math.PI * note.freq * nt) + 0.2 * Math.sin(2 * Math.PI * note.freq * 2 * nt));
    }
    const tail = Math.min(1, (n - i) / fadeSamples);
    out[i] = Math.max(-1, Math.min(1, (v / norm) * tail * s.peak));
  }
  return out;
}

type AudioCtor = typeof AudioContext;
let ctx: AudioContext | null = null;
let unavailable = false;
const buffers = new Map<AbacusTone, AudioBuffer>();

function context(): AudioContext | null {
  if (ctx || unavailable) return ctx;
  const Ctor: AudioCtor | undefined = window.AudioContext ?? (window as unknown as { webkitAudioContext?: AudioCtor }).webkitAudioContext;
  if (!Ctor) {
    unavailable = true;
    return null;
  }
  ctx = new Ctor();
  return ctx;
}

/** Plays a tone. Never throws. */
export function playTone(tone: AbacusTone): void {
  try {
    const ac = context();
    if (!ac) return;
    if (ac.state === "suspended") void ac.resume();
    let buffer = buffers.get(tone);
    if (!buffer) {
      const data = toneSamples(tone, ac.sampleRate);
      buffer = ac.createBuffer(1, data.length, ac.sampleRate);
      buffer.copyToChannel(data, 0);
      buffers.set(tone, buffer);
    }
    const src = ac.createBufferSource();
    src.buffer = buffer;
    src.connect(ac.destination);
    src.start();
  } catch (err) {
    unavailable = true;
    logger.warn("abacus", "sound unavailable", { err: String(err) });
  }
}
