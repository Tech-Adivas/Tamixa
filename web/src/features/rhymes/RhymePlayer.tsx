/**
 * One rhyme: lyrics with an approximate read-along highlight, voice choice and playback controls — port of mobile
 * `RhymePlayerScreen`. Narration comes from POST /rhymes/{id}/narration (narrator or a parent's saved voice).
 */
import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { getVoiceProfiles, resolveLibraryAudioUrl, type VoiceProfile } from "../../lib/api";
import { logger } from "../../lib/logger";
import { useLanguage } from "../../kid/i18n";
import { Chip, Page, PrimaryButton, ScreenHeader } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { httpStatusOf, RhymeApi, type RhymeDetail, type RhymeNarration } from "./api";
import { RhymeArt } from "./art";
import { clock, lineIndexAt } from "./lineTiming";
import { parseRhymeId } from "./paths";
import { RhymeStrings } from "./strings";
import { useRhymeAudio } from "./useRhymeAudio";
import "./rhymes.css";

const SPEEDS = [0.75, 1, 1.25];
/** Key for the narrator (no saved voice). */
const NARRATOR = -1;

export default function RhymePlayerRoute() {
  const { id } = useParams();
  const rhymeId = parseRhymeId(id);
  const navigate = useNavigate();
  if (rhymeId == null) {
    return (
      <Page className="rh-screen">
        <ScreenHeader title={RhymeStrings.title()} onBack={() => navigate(-1)} />
        <div className="k-card rh-message">
          <p style={{ margin: 0, fontWeight: 700 }}>{RhymeStrings.empty()}</p>
        </div>
      </Page>
    );
  }
  return <RhymePlayer key={rhymeId} rhymeId={rhymeId} />;
}

function RhymePlayer({ rhymeId }: { rhymeId: number }) {
  useLanguage();
  const navigate = useNavigate();
  const [rhyme, setRhyme] = useState<RhymeDetail | null>(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [reload, setReload] = useState(0);
  const [voices, setVoices] = useState<VoiceProfile[]>([]);
  /** NARRATOR or a saved voice id; defaults to the parent's first saved voice once voices load. */
  const [selectedVoice, setSelectedVoice] = useState<number | null>(null);
  const [narrations, setNarrations] = useState<Record<number, RhymeNarration>>({});
  const [preparing, setPreparing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const autoPlayRef = useRef(false);
  const [repeat, setRepeat] = useState(false);
  const [speed, setSpeed] = useState(1);
  const alive = useRef(true);

  useEffect(() => {
    alive.current = true;
    return () => {
      alive.current = false;
    };
  }, []);

  useEffect(() => {
    let cancelled = false;
    setLoadFailed(false);
    setRhyme(null);
    RhymeApi.get(rhymeId)
      .then((r) => {
        if (!cancelled) setRhyme(r);
      })
      .catch((err: unknown) => {
        logger.warn("rhymes", "rhyme load failed", { rhymeId, status: httpStatusOf(err) });
        if (!cancelled) setLoadFailed(true);
      });
    return () => {
      cancelled = true;
    };
  }, [rhymeId, reload]);

  useEffect(() => {
    let cancelled = false;
    getVoiceProfiles()
      .catch((err: unknown) => {
        logger.info("rhymes", "voice profiles unavailable", { err: String(err) });
        return [] as VoiceProfile[];
      })
      .then((v) => {
        if (cancelled) return;
        setVoices(v);
        setSelectedVoice((cur) => cur ?? v[0]?.id ?? NARRATOR);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const voiceKey = selectedVoice ?? NARRATOR;
  const narration = narrations[voiceKey] ?? null;
  const player = useRhymeAudio(narration ? resolveLibraryAudioUrl(narration.audioUrl) : null);

  const { setRepeat: setAudioRepeat, setSpeed: setAudioSpeed, play: playAudio, isReady } = player;
  useEffect(() => setAudioRepeat(repeat), [repeat, setAudioRepeat]);
  useEffect(() => setAudioSpeed(speed), [speed, isReady, setAudioSpeed]);
  useEffect(() => {
    if (isReady && autoPlayRef.current) {
      autoPlayRef.current = false;
      playAudio();
    }
  }, [isReady, narration?.audioUrl, playAudio]);
  useEffect(() => {
    if (player.error) setError(RhymeStrings.narrationFailed());
  }, [player.error]);

  function requestAndPlay() {
    const key = voiceKey;
    setError(null);
    if (narrations[key]) {
      if (player.isPlaying) player.pause();
      else player.play();
      return;
    }
    setPreparing(true);
    RhymeApi.narration(rhymeId, key === NARRATOR ? null : key)
      .then((n) => {
        if (!alive.current) return;
        autoPlayRef.current = true;
        setNarrations((m) => ({ ...m, [key]: n }));
      })
      .catch((err: unknown) => {
        const status = httpStatusOf(err);
        logger.warn("rhymes", "narration request failed", { rhymeId, status });
        if (!alive.current) return;
        if (status === 402 || status === 403) setError(RhymeStrings.upgradeNeeded());
        else if (status === 422 && err instanceof Error && err.message) setError(err.message);
        else setError(RhymeStrings.narrationFailed());
      })
      .finally(() => {
        if (alive.current) setPreparing(false);
      });
  }

  function selectVoice(v: number) {
    if (v === voiceKey) return;
    player.pause();
    setSelectedVoice(v);
    setError(null);
  }

  const positionMs = narration ? player.positionMs : 0;
  const durationMs = narration ? (player.durationMs > 0 ? player.durationMs : narration.durationSeconds * 1000) : 0;

  return (
    <Page className="rh-screen">
      <ScreenHeader
        title={RhymeStrings.title()}
        onBack={() => {
          player.pause();
          navigate(-1);
        }}
      />
      {rhyme == null && !loadFailed ? (
        <div className="rh-center" style={{ padding: 40 }} aria-busy="true">
          <span className="rh-spinner" style={{ display: "inline-block", width: 36, height: 36 }} aria-label={RhymeStrings.preparing()} />
        </div>
      ) : rhyme == null ? (
        <div className="k-card rh-message">
          <p style={{ margin: 0, fontWeight: 700 }}>{RhymeStrings.loadFailed()}</p>
          <PrimaryButton onClick={() => setReload((n) => n + 1)}>
            <Icons.Refresh size={20} /> {RhymeStrings.retry()}
          </PrimaryButton>
        </div>
      ) : (
        <PlayerContent
          rhyme={rhyme}
          voices={voices}
          selectedVoice={voiceKey}
          onSelectVoice={selectVoice}
          isPlaying={player.isPlaying}
          preparing={preparing}
          error={error}
          positionMs={positionMs}
          durationMs={durationMs}
          repeat={repeat}
          speed={speed}
          onPlayPause={requestAndPlay}
          onReplay={() => {
            if (narrations[voiceKey]) {
              player.seekTo(0);
              player.play();
            } else requestAndPlay();
          }}
          onToggleRepeat={() => setRepeat((r) => !r)}
          onSpeed={setSpeed}
          onSeek={(ms) => player.seekTo(ms)}
        />
      )}
    </Page>
  );
}

function PlayerContent(props: {
  rhyme: RhymeDetail;
  voices: VoiceProfile[];
  selectedVoice: number;
  onSelectVoice: (v: number) => void;
  isPlaying: boolean;
  preparing: boolean;
  error: string | null;
  positionMs: number;
  durationMs: number;
  repeat: boolean;
  speed: number;
  onPlayPause: () => void;
  onReplay: () => void;
  onToggleRepeat: () => void;
  onSpeed: (s: number) => void;
  onSeek: (ms: number) => void;
}) {
  const { rhyme, voices, selectedVoice, isPlaying, preparing, error, positionMs, durationMs } = props;
  const current = lineIndexAt(rhyme.lines, positionMs, durationMs);
  const boxRef = useRef<HTMLDivElement | null>(null);
  const lineRefs = useRef<(HTMLParagraphElement | null)[]>([]);

  // Keep the spoken line in view (two lines of context above), like the mobile list scroll.
  useEffect(() => {
    const box = boxRef.current;
    const target = lineRefs.current[Math.max(0, current - 2)];
    if (!box || !target || current < 2) return;
    box.scrollTo({ top: target.offsetTop - 8, behavior: "smooth" });
  }, [current]);

  return (
    <div className="rh-player">
      <div className="rh-player__head">
        <RhymeArt category={rhyme.category} coverUrl={rhyme.coverImageUrl} className={`rh-player__art ${isPlaying ? "rh-player__art--playing" : ""}`} iconSize={40} animate={isPlaying} />
        <div style={{ flex: 1, minWidth: 0 }}>
          <h2>{rhyme.title}</h2>
          <p>
            {RhymeStrings.category(rhyme.category)} · {RhymeStrings.ages(rhyme.ageMin, rhyme.ageMax)}
          </p>
          <p className="rh-note">{RhymeStrings.spokenNote()}</p>
        </div>
      </div>

      <div className="rh-chips" role="group" aria-label={RhymeStrings.voice()}>
        <Chip selected={selectedVoice === NARRATOR} onClick={() => props.onSelectVoice(NARRATOR)}>
          {RhymeStrings.narrator()}
        </Chip>
        {voices.map((v, i) => (
          <Chip key={v.id} selected={selectedVoice === v.id} onClick={() => props.onSelectVoice(v.id)}>
            {RhymeStrings.myVoice(i + 1, voices.length)}
          </Chip>
        ))}
      </div>

      <div className="rh-lyrics" ref={boxRef} style={{ position: "relative" }} aria-label={RhymeStrings.lyrics()} role="region" tabIndex={0}>
        {rhyme.lines.map((line, i) => {
          const verseGap = i > 0 && rhyme.lines[i - 1].verse !== line.verse;
          return (
            <p
              key={i}
              ref={(el) => {
                lineRefs.current[i] = el;
              }}
              className={`rh-lyric ${verseGap ? "rh-lyric--gap" : ""} ${i === current ? "rh-lyric--active" : ""}`}
              aria-current={i === current ? "true" : undefined}
            >
              {line.text}
            </p>
          );
        })}
        {rhyme.copyrightSource ? (
          <p className="rh-source">
            {RhymeStrings.source()}: {rhyme.copyrightSource}
          </p>
        ) : null}
      </div>

      {preparing ? (
        <p className="rh-status" role="status">
          <span className="rh-spinner" aria-hidden />
          {RhymeStrings.preparing()}
        </p>
      ) : error ? (
        <p className="rh-status" role="alert">
          {error}
        </p>
      ) : null}

      <div className="rh-seek">
        <input
          type="range"
          min={0}
          max={Math.max(1, durationMs)}
          step={100}
          value={Math.min(positionMs, Math.max(1, durationMs))}
          disabled={durationMs <= 0}
          onChange={(e) => props.onSeek(Number(e.target.value))}
          aria-label={rhyme.title}
          aria-valuetext={`${clock(positionMs)} / ${clock(durationMs)}`}
        />
        <div className="rh-seek__times">
          <span>{clock(positionMs)}</span>
          <span>{clock(durationMs)}</span>
        </div>
      </div>

      <div className="rh-controls">
        <button type="button" className="k-btn k-btn--secondary" onClick={props.onReplay} disabled={preparing}>
          <Icons.Refresh size={20} />
          <span>{RhymeStrings.replay()}</span>
        </button>
        <button type="button" className="k-btn" onClick={props.onPlayPause} disabled={preparing}>
          {isPlaying ? <Icons.Pause size={22} /> : <Icons.Play size={22} />}
          <span>{isPlaying ? RhymeStrings.pause() : RhymeStrings.play()}</span>
        </button>
        <button type="button" className={`k-btn k-btn--secondary ${props.repeat ? "rh-active-toggle" : ""}`} onClick={props.onToggleRepeat} aria-pressed={props.repeat}>
          <span aria-hidden>{props.repeat ? "🔂" : "🔁"}</span>
          <span>{RhymeStrings.repeat()}</span>
        </button>
      </div>

      <div className="rh-speed" role="group" aria-label={RhymeStrings.speed()}>
        <span>{RhymeStrings.speed()}</span>
        {SPEEDS.map((s) => (
          <Chip key={s} selected={props.speed === s} onClick={() => props.onSpeed(s)}>
            {`${s}x`}
          </Chip>
        ))}
      </div>
    </div>
  );
}
