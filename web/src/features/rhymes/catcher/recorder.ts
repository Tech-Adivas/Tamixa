/**
 * Microphone recorder for Rhymes Catcher — web counterpart of mobile `rememberVoiceAnswerRecorder`.
 * Records with MediaRecorder, reports a live peak level (0..1) and releases the microphone after every attempt.
 * Nothing is stored: the recording is a Blob in memory, uploaded once for scoring.
 */
import { logger } from "../../../lib/logger";

/** Container types in order of preference, with the file name the transcription service will see. */
const CANDIDATES: { mime: string; ext: string }[] = [
  { mime: "audio/webm;codecs=opus", ext: "webm" },
  { mime: "audio/webm", ext: "webm" },
  { mime: "audio/mp4", ext: "m4a" },
  { mime: "audio/ogg;codecs=opus", ext: "ogg" },
];

/** Picks a supported recording type; `isSupported` is injectable for tests. */
export function pickRecordingFormat(isSupported: (mime: string) => boolean): { mime: string; ext: string } | null {
  return CANDIDATES.find((c) => isSupported(c.mime)) ?? null;
}

/** File name for an uploaded recording of [mime] (server picks the decoder by extension). */
export function recordingFileName(mime: string): string {
  const m = mime.toLowerCase();
  if (m.includes("mp4") || m.includes("aac") || m.includes("m4a")) return "singing.m4a";
  if (m.includes("ogg")) return "singing.ogg";
  if (m.includes("wav")) return "singing.wav";
  return "singing.webm";
}

export function micSupported(): boolean {
  return typeof window !== "undefined" && typeof MediaRecorder !== "undefined" && !!navigator.mediaDevices?.getUserMedia;
}

/** "granted" | "denied" | "prompt" | "unknown" — without prompting. */
export async function micPermissionState(): Promise<"granted" | "denied" | "prompt" | "unknown"> {
  try {
    const status = await navigator.permissions?.query({ name: "microphone" as PermissionName });
    return status ? (status.state as "granted" | "denied" | "prompt") : "unknown";
  } catch (err) {
    logger.debug("rhyme-catcher", "permission query unsupported", { err: String(err) });
    return "unknown";
  }
}

export type StartError = "denied" | "unavailable" | "failed";

export class MicRecorder {
  private stream: MediaStream | null = null;
  private recorder: MediaRecorder | null = null;
  private chunks: Blob[] = [];
  private ctx: AudioContext | null = null;
  private analyser: AnalyserNode | null = null;
  private buf: Uint8Array | null = null;
  mime = "";

  /** Asks for the microphone (first time) and starts recording. */
  async start(): Promise<StartError | null> {
    if (!micSupported()) return "unavailable";
    try {
      this.stream = await navigator.mediaDevices.getUserMedia({ audio: { echoCancellation: true, noiseSuppression: true } });
    } catch (err) {
      const name = err instanceof DOMException ? err.name : "";
      logger.warn("rhyme-catcher", "microphone unavailable", { name });
      return name === "NotAllowedError" || name === "SecurityError" ? "denied" : "unavailable";
    }
    try {
      const fmt = pickRecordingFormat((m) => MediaRecorder.isTypeSupported(m));
      this.recorder = fmt ? new MediaRecorder(this.stream, { mimeType: fmt.mime }) : new MediaRecorder(this.stream);
      this.mime = this.recorder.mimeType || fmt?.mime || "audio/webm";
      this.chunks = [];
      this.recorder.ondataavailable = (e) => {
        if (e.data.size > 0) this.chunks.push(e.data);
      };
      this.recorder.start(250);
      this.startLevel();
      return null;
    } catch (err) {
      logger.warn("rhyme-catcher", "recording failed to start", { err: String(err) });
      this.release();
      return "failed";
    }
  }

  private startLevel() {
    try {
      const Ctx = window.AudioContext ?? (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
      if (!Ctx || !this.stream) return;
      this.ctx = new Ctx();
      const src = this.ctx.createMediaStreamSource(this.stream);
      this.analyser = this.ctx.createAnalyser();
      this.analyser.fftSize = 1024;
      src.connect(this.analyser);
      this.buf = new Uint8Array(new ArrayBuffer(this.analyser.fftSize));
      // Started outside a tap (after the countdown) the context can be suspended; ask it to run.
      if (this.ctx.state === "suspended") void this.ctx.resume().catch((err: unknown) => logger.debug("rhyme-catcher", "level meter not resumed", { err: String(err) }));
    } catch (err) {
      logger.debug("rhyme-catcher", "level meter unavailable", { err: String(err) });
    }
  }

  /** True when [level] reports real loudness (otherwise silence cannot be told from singing). */
  get metered(): boolean {
    return this.analyser != null && this.ctx?.state === "running";
  }

  /** Peak amplitude 0..1 since the last call (like Android's maxAmplitude / 32767). */
  level(): number {
    if (!this.analyser || !this.buf) return 0;
    this.analyser.getByteTimeDomainData(this.buf);
    let peak = 0;
    for (const v of this.buf) peak = Math.max(peak, Math.abs(v - 128) / 128);
    return peak;
  }

  /** Stops and returns the recording (null when nothing was captured). */
  async stop(): Promise<Blob | null> {
    const rec = this.recorder;
    if (!rec) {
      this.release();
      return null;
    }
    const blob = await new Promise<Blob | null>((resolve) => {
      rec.onstop = () => resolve(this.chunks.length ? new Blob(this.chunks, { type: this.mime }) : null);
      rec.onerror = () => resolve(null);
      try {
        if (rec.state !== "inactive") rec.stop();
        else resolve(this.chunks.length ? new Blob(this.chunks, { type: this.mime }) : null);
      } catch (err) {
        logger.warn("rhyme-catcher", "recording stop failed", { err: String(err) });
        resolve(null);
      }
    });
    this.release();
    return blob;
  }

  /** Drops any recording and turns the microphone off. */
  cancel(): void {
    try {
      if (this.recorder && this.recorder.state !== "inactive") this.recorder.stop();
    } catch (err) {
      logger.debug("rhyme-catcher", "cancel stop failed", { err: String(err) });
    }
    this.chunks = [];
    this.release();
  }

  private release() {
    this.stream?.getTracks().forEach((t) => t.stop());
    this.stream = null;
    this.recorder = null;
    this.analyser = null;
    this.buf = null;
    if (this.ctx) {
      void this.ctx.close().catch((err: unknown) => logger.debug("rhyme-catcher", "audio context close failed", { err: String(err) }));
      this.ctx = null;
    }
  }
}
