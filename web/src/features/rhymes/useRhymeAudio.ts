/**
 * One narration audio stream — web counterpart of mobile `rememberRhymeAudioPlayer` (`RhymeAudioPlayer`).
 * The signed narration link is played directly by an `<audio>` element; if the browser cannot load it that way the
 * file is fetched once with the session token and played from memory.
 */
import { useEffect, useMemo, useRef, useState } from "react";
import { fetchStreamAsBlobUrl, getApiOrigin } from "../../lib/api";
import { logger } from "../../lib/logger";

export interface RhymeAudio {
  isReady: boolean;
  isPlaying: boolean;
  /** Reached the end (cleared by play / seek). */
  ended: boolean;
  error: boolean;
  positionMs: number;
  durationMs: number;
  play(): void;
  pause(): void;
  seekTo(ms: number): void;
  setSpeed(rate: number): void;
  setRepeat(on: boolean): void;
  /** Live values straight from the element (for timing loops between renders). */
  positionNow(): number;
  playingNow(): boolean;
  endedNow(): boolean;
  errorNow(): boolean;
}

const POSITION_TICK_MS = 100;

/** The session token is only ever sent to our own server, never to a storage / CDN host. */
function isOwnServer(url: string): boolean {
  try {
    const origin = new URL(url, window.location.href).origin;
    return origin === window.location.origin || origin === getApiOrigin().replace(/\/$/, "");
  } catch {
    return false;
  }
}

export function useRhymeAudio(url: string | null): RhymeAudio {
  const elRef = useRef<HTMLAudioElement | null>(null);
  const speedRef = useRef(1);
  const repeatRef = useRef(false);
  const errorRef = useRef(false);
  const [isReady, setReady] = useState(false);
  const [isPlaying, setPlaying] = useState(false);
  const [ended, setEnded] = useState(false);
  const [error, setError] = useState(false);
  const [positionMs, setPositionMs] = useState(0);
  const [durationMs, setDurationMs] = useState(0);

  useEffect(() => {
    setReady(false);
    setPlaying(false);
    setEnded(false);
    setError(false);
    setPositionMs(0);
    setDurationMs(0);
    errorRef.current = false;
    if (!url) {
      elRef.current = null;
      return;
    }
    const el = new Audio();
    el.preload = "auto";
    el.loop = repeatRef.current;
    elRef.current = el;
    let disposed = false;
    let blobUrl: string | null = null;
    let triedBlob = false;

    const applySpeed = () => {
      el.defaultPlaybackRate = speedRef.current;
      el.playbackRate = speedRef.current;
    };
    const syncPosition = () => setPositionMs(Math.round(el.currentTime * 1000));
    const onMeta = () => {
      if (Number.isFinite(el.duration) && el.duration > 0) setDurationMs(Math.round(el.duration * 1000));
    };
    const onReady = () => {
      onMeta();
      applySpeed();
      setReady(true);
    };
    const onPlay = () => {
      setPlaying(true);
      setEnded(false);
    };
    const onPause = () => {
      setPlaying(false);
      syncPosition();
    };
    const onEnded = () => {
      setPlaying(false);
      setEnded(true);
      syncPosition();
    };
    const onSeeked = () => {
      if (!el.ended) setEnded(false);
      syncPosition();
    };
    const fail = () => {
      errorRef.current = true;
      setError(true);
      setPlaying(false);
    };
    const onError = () => {
      if (disposed) return;
      if (triedBlob || !isOwnServer(url)) {
        logger.warn("rhymes", "narration audio failed", { code: el.error?.code ?? 0 });
        fail();
        return;
      }
      // Direct playback failed (e.g. cross-origin media): fetch it once with the session and play it from memory.
      triedBlob = true;
      fetchStreamAsBlobUrl(url)
        .then((b) => {
          if (disposed) {
            URL.revokeObjectURL(b);
            return;
          }
          blobUrl = b;
          el.src = b;
          el.load();
        })
        .catch((err: unknown) => {
          logger.warn("rhymes", "narration audio unavailable", { err: String(err) });
          if (!disposed) fail();
        });
    };

    el.addEventListener("loadedmetadata", onMeta);
    el.addEventListener("durationchange", onMeta);
    el.addEventListener("canplay", onReady);
    el.addEventListener("play", onPlay);
    el.addEventListener("pause", onPause);
    el.addEventListener("ended", onEnded);
    el.addEventListener("seeked", onSeeked);
    el.addEventListener("error", onError);
    el.src = url;
    el.load();
    const tick = window.setInterval(() => {
      if (!el.paused) syncPosition();
    }, POSITION_TICK_MS);

    return () => {
      disposed = true;
      window.clearInterval(tick);
      el.removeEventListener("loadedmetadata", onMeta);
      el.removeEventListener("durationchange", onMeta);
      el.removeEventListener("canplay", onReady);
      el.removeEventListener("play", onPlay);
      el.removeEventListener("pause", onPause);
      el.removeEventListener("ended", onEnded);
      el.removeEventListener("seeked", onSeeked);
      el.removeEventListener("error", onError);
      el.pause();
      el.removeAttribute("src");
      el.load();
      if (blobUrl) URL.revokeObjectURL(blobUrl);
      if (elRef.current === el) elRef.current = null;
    };
  }, [url]);

  const controls = useMemo(
    () => ({
      play() {
        const el = elRef.current;
        if (!el || errorRef.current) return;
        if (el.ended) el.currentTime = 0;
        el.play().catch((err: unknown) => {
          // Autoplay policy or an interrupted load: the child can press play again.
          logger.debug("rhymes", "play was not started", { name: err instanceof DOMException ? err.name : "Error" });
        });
      },
      pause() {
        elRef.current?.pause();
      },
      seekTo(ms: number) {
        const el = elRef.current;
        if (!el) return;
        try {
          el.currentTime = Math.max(0, ms) / 1000;
          setPositionMs(Math.max(0, Math.round(ms)));
          setEnded(false);
        } catch (err) {
          logger.debug("rhymes", "seek failed", { err: String(err) });
        }
      },
      setSpeed(rate: number) {
        speedRef.current = rate;
        const el = elRef.current;
        if (el) {
          el.defaultPlaybackRate = rate;
          el.playbackRate = rate;
        }
      },
      setRepeat(on: boolean) {
        repeatRef.current = on;
        if (elRef.current) elRef.current.loop = on;
      },
      positionNow: () => Math.round((elRef.current?.currentTime ?? 0) * 1000),
      playingNow: () => {
        const el = elRef.current;
        return el != null && !el.paused && !el.ended;
      },
      endedNow: () => elRef.current?.ended ?? false,
      errorNow: () => errorRef.current,
    }),
    [],
  );

  return useMemo(
    () => ({ isReady, isPlaying, ended, error, positionMs, durationMs, ...controls }),
    [isReady, isPlaying, ended, error, positionMs, durationMs, controls],
  );
}
