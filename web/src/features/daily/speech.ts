/**
 * Narration for Daily items with the browser's speechSynthesis (mobile plays server narration). A Listen button is
 * shown only when the browser has a voice for the content language.
 */
import { useCallback, useEffect, useRef, useState } from "react";
import { logger } from "../../lib/logger";
import type { ContentLang } from "./types";

export interface VoiceLike {
  lang: string;
  name: string;
  localService?: boolean;
}

/** Preferred BCP-47 tags per content language, best first. */
const PREFERRED: Record<ContentLang, string[]> = {
  ta: ["ta-in", "ta-lk", "ta-sg", "ta"],
  en: ["en-in", "en-gb", "en-us", "en-au", "en"],
};

/** Best voice for [lang], or null when the browser has none (pure; tested). */
export function pickVoice<V extends VoiceLike>(voices: readonly V[], lang: ContentLang): V | null {
  const norm = (v: V) => v.lang.toLowerCase().replace("_", "-");
  const matching = voices.filter((v) => norm(v) === lang || norm(v).startsWith(`${lang}-`));
  if (matching.length === 0) return null;
  for (const tag of PREFERRED[lang]) {
    const exact = matching.filter((v) => norm(v) === tag);
    if (exact.length) return exact.find((v) => v.localService) ?? exact[0];
  }
  return matching[0];
}

function synth(): SpeechSynthesis | null {
  return typeof window !== "undefined" && "speechSynthesis" in window && typeof SpeechSynthesisUtterance !== "undefined" ? window.speechSynthesis : null;
}

export interface Speech {
  /** True when a voice exists for [lang]. */
  canSpeak: (lang: ContentLang) => boolean;
  /** Key of the part being read aloud, or null. */
  playingKey: string | null;
  failed: boolean;
  /** Starts reading [text] under [key]; calling again with the playing key stops it (like mobile's toggle). */
  toggle: (key: string, text: string, lang: ContentLang) => void;
  stop: () => void;
}

export function useSpeech(): Speech {
  const [voices, setVoices] = useState<SpeechSynthesisVoice[]>(() => synth()?.getVoices() ?? []);
  const [playingKey, setPlayingKey] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);
  const current = useRef<SpeechSynthesisUtterance | null>(null);

  useEffect(() => {
    const s = synth();
    if (!s) return;
    const update = () => setVoices(s.getVoices());
    update();
    s.addEventListener("voiceschanged", update);
    return () => {
      s.removeEventListener("voiceschanged", update);
      s.cancel();
    };
  }, []);

  const stop = useCallback(() => {
    current.current = null;
    synth()?.cancel();
    setPlayingKey(null);
  }, []);

  const toggle = useCallback(
    (key: string, text: string, lang: ContentLang) => {
      const s = synth();
      if (!s) return;
      if (playingKey === key) {
        stop();
        return;
      }
      s.cancel();
      const voice = pickVoice(voices, lang);
      if (!voice || text.trim() === "") return;
      const u = new SpeechSynthesisUtterance(text);
      u.voice = voice;
      u.lang = voice.lang;
      u.rate = 0.9;
      u.onend = () => {
        if (current.current === u) {
          current.current = null;
          setPlayingKey(null);
        }
      };
      u.onerror = (e) => {
        if (current.current !== u) return;
        current.current = null;
        setPlayingKey(null);
        if (e.error !== "interrupted" && e.error !== "canceled") {
          logger.warn("daily", "speech failed", { error: e.error, lang });
          setFailed(true);
        }
      };
      current.current = u;
      setFailed(false);
      setPlayingKey(key);
      s.speak(u);
    },
    [playingKey, stop, voices],
  );

  const canSpeak = useCallback((lang: ContentLang) => synth() != null && pickVoice(voices, lang) != null, [voices]);

  return { canSpeak, playingKey, failed, toggle, stop };
}
