/**
 * Spoken pronunciation of a word / clue in the session language — web port of mobile `WordDetectiveApi` plus the small
 * audio player of the Word Detective screens. Audio is generated once on the server and cached; the game works fine
 * without sound (the caller shows a "read it aloud" note when it is unavailable).
 */
import { useCallback, useEffect, useRef, useState } from "react";
import { apiJson, fetchStreamAsBlobUrl, getApiOrigin, resolveLibraryAudioUrl } from "../../../lib/api";
import { logger } from "../../../lib/logger";
import type { DetectiveLanguage } from "./model";

interface WordPronunciation {
  text: string;
  language: string;
  audioUrl: string;
  cached?: boolean;
}

const urlCache = new Map<string, string>();

/** Playable URL, or null when pronunciation isn't available right now. */
export async function pronunciationUrl(text: string, language: DetectiveLanguage): Promise<string | null> {
  const key = `${language}|${text}`;
  const hit = urlCache.get(key);
  if (hit) return hit;
  try {
    const res = await apiJson<WordPronunciation>("/word-detective/pronunciations", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ text, language }),
    });
    const url = resolveLibraryAudioUrl(res?.audioUrl);
    if (url) urlCache.set(key, url);
    return url;
  } catch (err) {
    logger.warn("word-detective", "pronunciation unavailable", { err: err instanceof Error ? err.name : "unknown" });
    return null;
  }
}

const isOwnServer = (url: string) => {
  try {
    return new URL(url, window.location.href).origin === getApiOrigin() || new URL(url, window.location.href).origin === window.location.origin;
  } catch {
    return false; // not a parseable URL: treat as foreign
  }
};

/** One small player for pronunciations and spoken clues. `speak` replaces whatever is playing. */
export function usePronunciation(language: DetectiveLanguage): { speak: (text: string) => void; soundUnavailable: boolean } {
  const [soundUnavailable, setSoundUnavailable] = useState(false);
  const audio = useRef<HTMLAudioElement | null>(null);
  const blobUrl = useRef<string | null>(null);
  const serial = useRef(0);

  const stop = useCallback(() => {
    audio.current?.pause();
    audio.current = null;
    if (blobUrl.current) {
      URL.revokeObjectURL(blobUrl.current);
      blobUrl.current = null;
    }
  }, []);

  useEffect(() => () => {
    serial.current++;
    stop();
  }, [stop]);

  const speak = useCallback(
    (text: string) => {
      const mine = ++serial.current;
      void (async () => {
        const url = await pronunciationUrl(text, language);
        if (mine !== serial.current) return;
        setSoundUnavailable(url === null);
        if (!url) return;
        stop();
        const el = new Audio(url);
        audio.current = el;
        try {
          await el.play();
        } catch (err) {
          if (mine !== serial.current) return;
          if (err instanceof Error && err.name === "NotAllowedError") {
            // Autoplay blocked (no user gesture yet, e.g. the first spoken clue): the Listen button plays it.
            logger.info("word-detective", "autoplay blocked");
            return;
          }
          if (!isOwnServer(url)) {
            logger.warn("word-detective", "pronunciation playback failed", { err: err instanceof Error ? err.name : "unknown" });
            setSoundUnavailable(true);
            return;
          }
          // Direct playback failed (e.g. the audio needs the session): fetch it once and play it from memory.
          try {
            const b = await fetchStreamAsBlobUrl(url);
            if (mine !== serial.current) {
              URL.revokeObjectURL(b);
              return;
            }
            stop();
            blobUrl.current = b;
            const el2 = new Audio(b);
            audio.current = el2;
            await el2.play();
          } catch (err2) {
            logger.warn("word-detective", "pronunciation playback failed", { err: err2 instanceof Error ? err2.name : "unknown" });
            if (mine === serial.current) setSoundUnavailable(true);
          }
        }
      })();
    },
    [language, stop],
  );

  return { speak, soundUnavailable };
}
