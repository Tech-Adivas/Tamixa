import { useCallback, useEffect, useId, useRef, useState } from "react";

/**
 * Thin wrapper over the browser's Web Speech API (speechSynthesis).
 * Highlighting is driven by the utterances' real start/boundary events, never by timers.
 * Only one component speaks at a time: starting playback interrupts any other owner.
 */

export type SpeechSegment = { text: string; lang: "ta" | "en" };

export type PlayOptions = {
  rate?: number;
  volume?: number;
  onSegmentStart?: (index: number) => void;
  onBoundary?: (index: number, charIndex: number) => void;
  onEnd?: () => void;
};

const TAKEOVER_EVENT = "tamixa:speech-takeover";

function isSupported(): boolean {
  return typeof window !== "undefined" && "speechSynthesis" in window && typeof window.SpeechSynthesisUtterance !== "undefined";
}

function findVoice(voices: SpeechSynthesisVoice[], prefixes: string[]): SpeechSynthesisVoice | undefined {
  for (const prefix of prefixes) {
    const match = voices.find((v) => v.lang.toLowerCase().replace("_", "-").startsWith(prefix));
    if (match) return match;
  }
  return undefined;
}

export function useSpeech(onInterrupted?: () => void) {
  const supported = isSupported();
  const ownerId = useId();
  const [voices, setVoices] = useState<SpeechSynthesisVoice[]>([]);
  const token = useRef(0);
  const active = useRef(false);
  const interruptedRef = useRef(onInterrupted);
  interruptedRef.current = onInterrupted;

  useEffect(() => {
    if (!supported) return;
    const synth = window.speechSynthesis;
    const load = () => setVoices(synth.getVoices());
    load();
    synth.addEventListener?.("voiceschanged", load);
    return () => synth.removeEventListener?.("voiceschanged", load);
  }, [supported]);

  useEffect(() => {
    const onTakeover = (event: Event) => {
      if ((event as CustomEvent<string>).detail === ownerId || !active.current) return;
      active.current = false;
      token.current++;
      interruptedRef.current?.();
    };
    window.addEventListener(TAKEOVER_EVENT, onTakeover);
    return () => window.removeEventListener(TAKEOVER_EVENT, onTakeover);
  }, [ownerId]);

  const tamilVoice = findVoice(voices, ["ta"]);
  const englishVoice = findVoice(voices, ["en-in", "en-gb", "en"]);

  const stop = useCallback(() => {
    token.current++;
    if (active.current && supported) window.speechSynthesis.cancel();
    active.current = false;
  }, [supported]);

  const play = useCallback(
    (segments: SpeechSegment[], startAt: number, options: PlayOptions = {}): boolean => {
      if (!supported) return false;
      window.dispatchEvent(new CustomEvent(TAKEOVER_EVENT, { detail: ownerId }));
      const synth = window.speechSynthesis;
      synth.cancel();
      const my = ++token.current;
      active.current = true;

      const speakAt = (index: number) => {
        if (my !== token.current) return;
        if (index >= segments.length) {
          active.current = false;
          options.onEnd?.();
          return;
        }
        const segment = segments[index];
        const voice = segment.lang === "ta" ? tamilVoice : englishVoice;
        if (segment.lang === "ta" && !tamilVoice) {
          // No Tamil voice on this device: skip rather than mispronounce with another language's voice.
          speakAt(index + 1);
          return;
        }
        const utterance = new SpeechSynthesisUtterance(segment.text);
        utterance.lang = voice?.lang ?? (segment.lang === "ta" ? "ta-IN" : "en-IN");
        if (voice) utterance.voice = voice;
        utterance.rate = options.rate ?? 1;
        utterance.volume = options.volume ?? 1;
        utterance.onstart = () => {
          if (my === token.current) options.onSegmentStart?.(index);
        };
        utterance.onboundary = (event) => {
          if (my === token.current && event.name !== "sentence") options.onBoundary?.(index, event.charIndex);
        };
        utterance.onend = () => speakAt(index + 1);
        utterance.onerror = (event) => {
          if (event.error === "interrupted" || event.error === "canceled") return;
          speakAt(index + 1);
        };
        synth.speak(utterance);
      };

      speakAt(startAt);
      return true;
    },
    [supported, ownerId, tamilVoice, englishVoice],
  );

  useEffect(() => () => stop(), [stop]);

  return {
    supported,
    voicesLoaded: voices.length > 0,
    hasTamilVoice: Boolean(tamilVoice),
    play,
    stop,
  };
}
