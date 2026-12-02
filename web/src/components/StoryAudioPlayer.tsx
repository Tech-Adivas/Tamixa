/**
 * Story player. Opens as a centred pop-up (Spotify-style "now playing": big cover, title, seek bar,
 * large play button, ±10 s skip) with Minimize and Close. Minimized, it becomes a slim bar at the bottom
 * of the page that keeps playing; clicking it opens the pop-up again. Close stops playback.
 *
 * Uses a single <audio> element in the DOM so playback works reliably (parent sets src and calls play()
 * on the ref). When avatarVideoUrl is provided, shows the avatar video and uses it for playback.
 */
import { useEffect, useLayoutEffect, useMemo, useRef, useState } from "react";
import { ChevronDown, Loader2, Maximize2, Music2, Pause, Play, RotateCcw, RotateCw, X } from "lucide-react";
import SleepTimer from "./SleepTimer";

export interface StoryAudioPlayerProps {
  audioRef: React.RefObject<HTMLAudioElement | null>;
  /** When set, playback is from this video (talking-head avatar); video ref is used for time/seek. */
  videoRef?: React.RefObject<HTMLVideoElement | null>;
  /** Resolved URL for avatar video; when set, player shows video and uses it for playback. */
  avatarVideoUrl?: string | null;
  /** Optional muted loop alongside audio-only playback (Phase 4 host clip). */
  hostClipUrl?: string | null;
  /** Browser SpeechSynthesis fallback (no scrub timeline). */
  isBrowserTts?: boolean;
  /** Scene boundaries as fractions of duration (0–1), e.g. from stream narrativeScenes. */
  chapterFractions?: number[] | null;
  /** Brief on-screen cue when the scene advances (Learn stories). */
  enableSceneReflectionCue?: boolean;
  isPlaying: boolean;
  isLoading: boolean;
  title: string | null;
  /** Optional line under the title (e.g. Learn focus or theme while listening). */
  subtitle?: string | null;
  /** Story cover shown as the "album art" (resolved URL). */
  coverUrl?: string | null;
  /** Changes when a different story starts; the pop-up opens again (un-minimizes) for each new story. */
  storyKey?: number | string | null;
  /** Library interactive episode — parent-facing cue (pauses / choices). */
  practiceStoryChip?: boolean;
  /** Extra controls (e.g. per-story voice and play mode) rendered in the pop-up under the controls. */
  extras?: React.ReactNode;
  currentTime: number;
  duration: number;
  onPlayPause: () => void;
  /** Stop playback and close the player. */
  onClose?: () => void;
  onTimeUpdate: (currentTime: number) => void;
  onDurationChange: (duration: number) => void;
  onSeek: (seconds: number) => void;
}

const SKIP_SECONDS = 10;

function formatTime(seconds: number): string {
  if (!Number.isFinite(seconds) || seconds < 0) return "0:00";
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s.toString().padStart(2, "0")}`;
}

export default function StoryAudioPlayer({
  audioRef,
  videoRef,
  avatarVideoUrl,
  hostClipUrl,
  isBrowserTts = false,
  chapterFractions = null,
  enableSceneReflectionCue = false,
  isPlaying,
  isLoading,
  title,
  subtitle,
  coverUrl,
  storyKey,
  practiceStoryChip = false,
  extras,
  currentTime,
  duration,
  onPlayPause,
  onClose,
  onTimeUpdate,
  onDurationChange,
  onSeek,
}: StoryAudioPlayerProps) {
  const hostClipRef = useRef<HTMLVideoElement | null>(null);
  const dialogRef = useRef<HTMLDivElement | null>(null);
  const [reflectionCue, setReflectionCue] = useState(false);
  const [minimized, setMinimized] = useState(false);
  const [coverFailed, setCoverFailed] = useState(false);
  const prevSceneIdxRef = useRef<number | null>(null);
  const cueTimeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const visible = !(title == null && !isLoading);
  const expanded = visible && !minimized;

  // Each new story opens the pop-up again.
  useEffect(() => {
    setMinimized(false);
    setCoverFailed(false);
  }, [storyKey]);

  useEffect(() => {
    setCoverFailed(false);
  }, [coverUrl]);

  // While the pop-up is open: Escape minimizes, the page behind does not scroll, focus moves into it.
  useEffect(() => {
    if (!expanded || typeof document === "undefined") return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setMinimized(true);
    };
    document.addEventListener("keydown", onKey);
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    dialogRef.current?.focus();
    return () => {
      document.removeEventListener("keydown", onKey);
      document.body.style.overflow = prevOverflow;
    };
  }, [expanded]);

  const sortedChapters = useMemo(
    () =>
      chapterFractions?.length
        ? [...new Set(chapterFractions.filter((t) => t > 0.02 && t < 0.98))].sort((a, b) => a - b)
        : [],
    [chapterFractions]
  );

  useEffect(() => {
    if (!enableSceneReflectionCue || sortedChapters.length < 1 || duration <= 0 || isBrowserTts) {
      prevSceneIdxRef.current = null;
      return;
    }
    const frac = currentTime / duration;
    let idx = 0;
    for (const b of sortedChapters) {
      if (frac + 1e-6 >= b) idx++;
    }
    const prev = prevSceneIdxRef.current;
    if (prev !== null && idx !== prev) {
      if (cueTimeoutRef.current) clearTimeout(cueTimeoutRef.current);
      setReflectionCue(true);
      cueTimeoutRef.current = setTimeout(() => setReflectionCue(false), 4200);
    }
    prevSceneIdxRef.current = idx;
    return () => {
      if (cueTimeoutRef.current) clearTimeout(cueTimeoutRef.current);
    };
  }, [currentTime, duration, enableSceneReflectionCue, isBrowserTts, sortedChapters]);

  useEffect(() => {
    const clip = hostClipRef.current;
    if (!clip || !hostClipUrl || avatarVideoUrl) return;
    clip.muted = true;
    clip.loop = true;
    clip.playsInline = true;
    if (isPlaying) {
      clip.play().catch(() => {});
    } else {
      clip.pause();
    }
  }, [hostClipUrl, avatarVideoUrl, isPlaying, minimized]);

  useEffect(() => {
    if (!hostClipUrl || avatarVideoUrl || typeof document === "undefined") return;
    const onVisibility = () => {
      const clip = hostClipRef.current;
      if (!clip) return;
      if (document.hidden) {
        clip.pause();
      } else if (isPlaying) {
        clip.play().catch(() => {});
      }
    };
    document.addEventListener("visibilitychange", onVisibility);
    return () => document.removeEventListener("visibilitychange", onVisibility);
  }, [hostClipUrl, avatarVideoUrl, isPlaying]);

  useEffect(() => {
    if (avatarVideoUrl && videoRef?.current) return;
    const el = audioRef.current;
    if (!el) return;
    const onTimeUpdateEv = () => onTimeUpdate(el.currentTime);
    const onDurationChangeEv = () => onDurationChange(el.duration);
    el.addEventListener("timeupdate", onTimeUpdateEv);
    el.addEventListener("durationchange", onDurationChangeEv);
    return () => {
      el.removeEventListener("timeupdate", onTimeUpdateEv);
      el.removeEventListener("durationchange", onDurationChangeEv);
    };
  }, [audioRef, avatarVideoUrl, videoRef, onTimeUpdate, onDurationChange]);

  useLayoutEffect(() => {
    if (!avatarVideoUrl || !videoRef?.current) return;
    const el = videoRef.current;
    const onTimeUpdateEv = () => onTimeUpdate(el.currentTime);
    const onDurationChangeEv = () => onDurationChange(el.duration);
    el.addEventListener("timeupdate", onTimeUpdateEv);
    el.addEventListener("durationchange", onDurationChangeEv);
    return () => {
      el.removeEventListener("timeupdate", onTimeUpdateEv);
      el.removeEventListener("durationchange", onDurationChangeEv);
    };
  }, [avatarVideoUrl, videoRef, onTimeUpdate, onDurationChange]);

  const seekTo = (seconds: number) => {
    if (!Number.isFinite(seconds)) return;
    const max = Number.isFinite(duration) && duration > 0 ? duration : seconds;
    const v = Math.min(Math.max(0, seconds), max);
    onSeek(v);
    if (avatarVideoUrl && videoRef?.current) videoRef.current.currentTime = v;
    else if (audioRef.current) audioRef.current.currentTime = v;
  };

  const progressPct = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;
  const canScrub = !isBrowserTts && !isLoading && duration > 0;
  const displayTitle = title ?? "Loading…";
  const showCover = Boolean(coverUrl) && !coverFailed;

  const playIcon = isLoading ? (
    <Loader2 className="sap-spin" aria-hidden />
  ) : isPlaying ? (
    <Pause aria-hidden fill="currentColor" />
  ) : (
    <Play aria-hidden fill="currentColor" />
  );

  const art = (size: "lg" | "sm") => (
    <div className={`sap-art sap-art--${size}`}>
      {showCover ? (
        <img src={coverUrl ?? undefined} alt="" onError={() => setCoverFailed(true)} />
      ) : (
        <div className="sap-art__fallback" aria-hidden>
          <Music2 />
        </div>
      )}
    </div>
  );

  return (
    <>
      <audio ref={audioRef as React.RefObject<HTMLAudioElement>} preload="metadata" style={{ display: "none" }} />
      {!visible ? null : (
        <>
          {/* ---------- Pop-up (now playing) ---------- */}
          <div className={`sap-overlay${expanded ? "" : " sap-overlay--hidden"}`} aria-hidden={!expanded}>
            <div className="sap-backdrop" onClick={() => setMinimized(true)} />
            <div
              ref={dialogRef}
              className="sap-dialog"
              role="dialog"
              aria-modal="true"
              aria-label={`Now playing: ${displayTitle}`}
              tabIndex={-1}
            >
              {showCover ? (
                <div className="sap-dialog__glow" style={{ backgroundImage: `url(${coverUrl})` }} aria-hidden />
              ) : null}
              <div className="sap-dialog__top">
                <button
                  type="button"
                  className="sap-icon-btn"
                  onClick={() => setMinimized(true)}
                  aria-label="Minimize player"
                  title="Minimize"
                >
                  <ChevronDown aria-hidden />
                </button>
                <span className="sap-dialog__eyebrow">Now playing</span>
                {onClose ? (
                  <button type="button" className="sap-icon-btn" onClick={onClose} aria-label="Close player" title="Close">
                    <X aria-hidden />
                  </button>
                ) : (
                  <span className="sap-icon-btn sap-icon-btn--placeholder" aria-hidden />
                )}
              </div>

              <div className="sap-dialog__scroll">
                {avatarVideoUrl && videoRef ? (
                  <div className="sap-media">
                    <video
                      ref={videoRef as React.RefObject<HTMLVideoElement>}
                      src={avatarVideoUrl}
                      playsInline
                      aria-hidden
                    />
                  </div>
                ) : hostClipUrl ? (
                  <div className="sap-media sap-media--wide">
                    <video ref={hostClipRef} src={hostClipUrl} muted loop playsInline preload="metadata" aria-hidden />
                  </div>
                ) : (
                  art("lg")
                )}

                <div className="sap-meta">
                  <h2 className="sap-title">{displayTitle}</h2>
                  {subtitle ? <p className="sap-subtitle">{subtitle}</p> : null}
                  {practiceStoryChip ? (
                    <p className="sap-chip" role="status">
                      Practice story · choices
                    </p>
                  ) : null}
                </div>

                {isBrowserTts ? (
                  <p className="sap-hint">Read-aloud mode: pause stops playback (play again starts from the beginning).</p>
                ) : (
                  <div className="sap-seek">
                    <div className="sap-seek__track">
                      {sortedChapters.map((t, i) => (
                        <span key={i} className="sap-seek__tick" style={{ left: `${t * 100}%` }} aria-hidden />
                      ))}
                      <input
                        type="range"
                        className="sap-seek__range"
                        min={0}
                        max={duration || 100}
                        step={1}
                        value={currentTime}
                        disabled={!canScrub}
                        onChange={(e) => seekTo(parseFloat(e.target.value))}
                        aria-label="Playback position"
                        aria-valuetext={`${formatTime(currentTime)} of ${formatTime(duration)}`}
                        style={{ ["--sap-progress" as string]: `${progressPct}%` }}
                      />
                    </div>
                    <div className="sap-seek__times">
                      <span>{formatTime(currentTime)}</span>
                      <span>{formatTime(duration)}</span>
                    </div>
                  </div>
                )}

                <div className="sap-controls">
                  <button
                    type="button"
                    className="sap-icon-btn sap-icon-btn--skip"
                    onClick={() => seekTo(currentTime - SKIP_SECONDS)}
                    disabled={!canScrub}
                    aria-label={`Back ${SKIP_SECONDS} seconds`}
                    title={`Back ${SKIP_SECONDS} s`}
                  >
                    <RotateCcw aria-hidden />
                    <span className="sap-skip-num">{SKIP_SECONDS}</span>
                  </button>
                  <button
                    type="button"
                    className="sap-play"
                    onClick={onPlayPause}
                    disabled={isLoading}
                    aria-label={isLoading ? "Loading" : isPlaying ? "Pause" : "Play"}
                  >
                    {playIcon}
                  </button>
                  <button
                    type="button"
                    className="sap-icon-btn sap-icon-btn--skip"
                    onClick={() => seekTo(currentTime + SKIP_SECONDS)}
                    disabled={!canScrub}
                    aria-label={`Forward ${SKIP_SECONDS} seconds`}
                    title={`Forward ${SKIP_SECONDS} s`}
                  >
                    <RotateCw aria-hidden />
                    <span className="sap-skip-num">{SKIP_SECONDS}</span>
                  </button>
                </div>

                {reflectionCue ? (
                  <p className="sap-hint sap-hint--cue">New scene: pause if you&apos;d like to chat together for a moment.</p>
                ) : null}

                <div className="sap-sleep">
                  <SleepTimer isPlaying={isPlaying} onPause={onPlayPause} />
                </div>

                {extras != null ? <div className="sap-extras">{extras}</div> : null}
              </div>
            </div>
          </div>

          {/* ---------- Mini player (minimized) ---------- */}
          {minimized ? (
            <div className="sap-mini" role="region" aria-label="Story playback">
              <div className="sap-mini__progress" style={{ width: `${progressPct}%` }} aria-hidden />
              <button
                type="button"
                className="sap-mini__open"
                onClick={() => setMinimized(false)}
                aria-label={`Open player: ${displayTitle}`}
              >
                {art("sm")}
                <span className="sap-mini__text">
                  <span className="sap-mini__title">{displayTitle}</span>
                  {subtitle ? <span className="sap-mini__subtitle">{subtitle}</span> : null}
                </span>
              </button>
              <span className="sap-mini__time" aria-hidden>
                {formatTime(currentTime)} / {formatTime(duration)}
              </span>
              <button
                type="button"
                className="sap-play sap-play--sm"
                onClick={onPlayPause}
                disabled={isLoading}
                aria-label={isLoading ? "Loading" : isPlaying ? "Pause" : "Play"}
              >
                {playIcon}
              </button>
              <button
                type="button"
                className="sap-icon-btn"
                onClick={() => setMinimized(false)}
                aria-label="Open full player"
                title="Open player"
              >
                <Maximize2 aria-hidden />
              </button>
              {onClose ? (
                <button type="button" className="sap-icon-btn" onClick={onClose} aria-label="Close player" title="Close">
                  <X aria-hidden />
                </button>
              ) : null}
            </div>
          ) : null}
        </>
      )}
    </>
  );
}
