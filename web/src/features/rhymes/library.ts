/** Rhyme list loading / filtering shared by the Rhymes library and the Rhymes Catcher home. */
import { useEffect, useState } from "react";
import { getLanguage } from "../../kid/i18n";
import { logger } from "../../lib/logger";
import { RhymeApi, type RhymeSummary } from "./api";

/** Rhymes in the app language first; the rest stay available (stable order otherwise). */
export function sortByLanguage<T extends { language: string }>(rows: T[], preferred: string): T[] {
  return [...rows].sort((a, b) => (a.language === preferred ? 0 : 1) - (b.language === preferred ? 0 : 1));
}

/** Rhyme length from the existing data (line count) — Short / Medium / Long; no invented difficulty. */
export type RhymeLength = "Short" | "Medium" | "Long";
export const RHYME_LENGTHS: RhymeLength[] = ["Short", "Medium", "Long"];

export function lengthOf(lineCount: number): RhymeLength {
  if (lineCount <= 4) return "Short";
  if (lineCount <= 8) return "Medium";
  return "Long";
}

export interface RhymeFilter {
  query: string;
  category: string | null;
  language?: string | null;
  length?: RhymeLength | null;
}

/** Same filter as mobile: category / language / length exact, title contains the query (case-insensitive). */
export function filterRhymes<T extends Pick<RhymeSummary, "title" | "category" | "language" | "lineCount">>(rows: T[], f: RhymeFilter): T[] {
  const q = f.query.trim().toLowerCase();
  return rows.filter(
    (r) =>
      (f.category == null || r.category === f.category) &&
      (f.language == null || r.language === f.language) &&
      (f.length == null || lengthOf(r.lineCount) === f.length) &&
      (q === "" || r.title.toLowerCase().includes(q)),
  );
}

/** Published rhymes (GET /rhymes); null while loading. */
export function useRhymeList() {
  const [rhymes, setRhymes] = useState<RhymeSummary[] | null>(null);
  const [failed, setFailed] = useState(false);
  const [reload, setReload] = useState(0);
  useEffect(() => {
    let cancelled = false;
    setFailed(false);
    setRhymes(null);
    RhymeApi.list()
      .then((rows) => {
        if (!cancelled) setRhymes(sortByLanguage(rows, getLanguage()));
      })
      .catch((err: unknown) => {
        logger.warn("rhymes", "list failed", { err: String(err) });
        if (!cancelled) setFailed(true);
      });
    return () => {
      cancelled = true;
    };
  }, [reload]);
  return { rhymes, failed, retry: () => setReload((n) => n + 1) };
}
