/**
 * Rhymes API — web port of mobile `network/RhymeApi.kt` + `domain/Rhyme.kt`. All content comes from the server.
 */
import { apiJson, ApiClientError } from "../../lib/api";

/** Library card (GET /api/v1/rhymes). */
export interface RhymeSummary {
  id: number;
  title: string;
  slug?: string;
  language: string;
  category: string;
  description?: string | null;
  coverImageUrl?: string | null;
  ageMin: number;
  ageMax: number;
  firstLine: string;
  lineCount: number;
  /** Narrator audio length once prepared; null = not narrated yet. */
  durationSeconds?: number | null;
  /** READY = real word timings; otherwise guided; null = no audio yet. */
  timingStatus?: string | null;
}

export interface RhymeLine {
  text: string;
  verse: number;
}

/** Full rhyme with lyrics (GET /api/v1/rhymes/{id}). */
export interface RhymeDetail {
  id: number;
  title: string;
  slug?: string;
  language: string;
  category: string;
  description?: string | null;
  coverImageUrl?: string | null;
  ageMin: number;
  ageMax: number;
  lyrics: string;
  lines: RhymeLine[];
  lyricsVersion: number;
  copyrightStatus?: string;
  copyrightSource?: string;
}

export interface RhymeWordTiming {
  text: string;
  startMs: number;
  endMs: number;
}

/** Ready-to-play narration (POST /api/v1/rhymes/{id}/narration). */
export interface RhymeNarration {
  rhymeId: number;
  voiceKey: string;
  audioUrl: string;
  durationSeconds: number;
  cached?: boolean;
  lyricsVersion?: number;
  style?: string;
  /** READY | PENDING | FAILED | UNAVAILABLE */
  timingStatus: string;
  words: RhymeWordTiming[];
}

export interface SungWord {
  expected: string;
  heard?: string | null;
  matched: boolean;
}

/** Rhymes Catcher score from POST /api/v1/rhymes/{id}/sing-attempts. */
export interface SingAttemptResult {
  rhymeId: number;
  /** SCORED, or UNCLEAR when too little was heard to judge. */
  status: string;
  heardText: string;
  words: SungWord[];
  correct: number;
  total: number;
  accuracy: number;
}

/** Generating narration in a cloned voice can take several seconds the first time. */
const NARRATION_TIMEOUT_MS = 90_000;
/** Listening to a sung attempt takes a few seconds (upload + transcription). */
const SING_TIMEOUT_MS = 30_000;

/** Fills the server defaults (kotlinx defaults on mobile) so the rest of the code can rely on them. */
export function normalizeSummary(r: Partial<RhymeSummary> & { id: number; title: string }): RhymeSummary {
  return {
    ...r,
    language: r.language ?? "en",
    category: r.category ?? "classic",
    ageMin: r.ageMin ?? 0,
    ageMax: r.ageMax ?? 18,
    firstLine: r.firstLine ?? "",
    lineCount: r.lineCount ?? 0,
  };
}

export function normalizeDetail(r: Partial<RhymeDetail> & { id: number; title: string }): RhymeDetail {
  return {
    ...r,
    language: r.language ?? "en",
    category: r.category ?? "classic",
    ageMin: r.ageMin ?? 0,
    ageMax: r.ageMax ?? 18,
    lyrics: r.lyrics ?? "",
    lines: (r.lines ?? []).map((l) => ({ text: l.text, verse: l.verse ?? 0 })),
    lyricsVersion: r.lyricsVersion ?? 1,
    copyrightSource: r.copyrightSource ?? "",
  };
}

function withTimeout(ms: number): { signal: AbortSignal; done: () => void } {
  const ctrl = new AbortController();
  const t = setTimeout(() => ctrl.abort(), ms);
  return { signal: ctrl.signal, done: () => clearTimeout(t) };
}

export const RhymeApi = {
  async list(): Promise<RhymeSummary[]> {
    const rows = await apiJson<RhymeSummary[]>("/rhymes");
    return (rows ?? []).map(normalizeSummary);
  },

  async get(id: number): Promise<RhymeDetail> {
    return normalizeDetail(await apiJson<RhymeDetail>(`/rhymes/${id}`));
  },

  /** Cached audio is returned at once; otherwise the server narrates it once with the chosen voice. */
  async narration(id: number, voiceProfileId: number | null): Promise<RhymeNarration> {
    const t = withTimeout(NARRATION_TIMEOUT_MS);
    try {
      const n = await apiJson<RhymeNarration>(`/rhymes/${id}/narration`, {
        method: "POST",
        body: JSON.stringify({ voiceProfileId }),
        signal: t.signal,
      });
      return { ...n, durationSeconds: n.durationSeconds ?? 0, timingStatus: n.timingStatus ?? "UNAVAILABLE", words: n.words ?? [] };
    } finally {
      t.done();
    }
  },

  /**
   * Scores a recording of the child singing [expected]. The multipart body is built by hand so the shared
   * authenticated client (token refresh, tracing headers) can send it with its boundary.
   */
  async singAttempt(id: number, expected: string, audio: Blob, fileName: string): Promise<SingAttemptResult> {
    const boundary = `----tamixa${Math.random().toString(16).slice(2)}${Date.now().toString(16)}`;
    const type = audio.type || "application/octet-stream";
    const body = new Blob([
      `--${boundary}\r\nContent-Disposition: form-data; name="expected"\r\nContent-Type: text/plain; charset=utf-8\r\n\r\n${expected}\r\n`,
      `--${boundary}\r\nContent-Disposition: form-data; name="audio"; filename="${fileName}"\r\nContent-Type: ${type}\r\n\r\n`,
      audio,
      `\r\n--${boundary}--\r\n`,
    ]);
    const t = withTimeout(SING_TIMEOUT_MS);
    try {
      const r = await apiJson<SingAttemptResult>(`/rhymes/${id}/sing-attempts`, {
        method: "POST",
        body,
        headers: { "Content-Type": `multipart/form-data; boundary=${boundary}` },
        signal: t.signal,
      });
      return { ...r, words: r.words ?? [], heardText: r.heardText ?? "" };
    } finally {
      t.done();
    }
  },
};

/** HTTP status of a failed API call (null for network / timeout errors). */
export function httpStatusOf(err: unknown): number | null {
  return err instanceof ApiClientError ? err.httpStatus : null;
}
