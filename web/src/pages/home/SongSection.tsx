import { useMemo, useState, type CSSProperties } from "react";
import { Pause, Play, RotateCcw, Volume1, Volume2, VolumeX } from "lucide-react";
import { Kili, Parai, Yazh } from "./art";
import { SONGS } from "./content";
import { recordActivity } from "./progress";
import { Reveal, SectionHead, VoiceNotice } from "./ui";
import { useSpeech } from "./useSpeech";

/** Character offset at which each word of a line starts. */
function wordStarts(line: string): number[] {
  const starts: number[] = [];
  let offset = 0;
  for (const word of line.split(" ")) {
    starts.push(offset);
    offset += word.length + 1;
  }
  return starts;
}

export function SongSection() {
  const [songId, setSongId] = useState(SONGS[0].id);
  const song = SONGS.find((s) => s.id === songId) ?? SONGS[0];
  const [line, setLine] = useState(0);
  const [part, setPart] = useState<"ta" | "en" | null>(null);
  const [word, setWord] = useState<number | null>(null);
  const [playing, setPlaying] = useState(false);
  const [volume, setVolume] = useState(0.9);
  const [beat, setBeat] = useState(0);
  const [done, setDone] = useState(false);
  const speech = useSpeech(() => {
    setPlaying(false);
    setPart(null);
    setWord(null);
  });

  const starts = useMemo(() => song.lines.map((l) => wordStarts(l.ta)), [song]);

  const start = (fromLine: number) => {
    setDone(false);
    const segments = song.lines.flatMap((l) => [
      { text: l.ta, lang: "ta" as const },
      { text: l.en, lang: "en" as const },
    ]);
    const ok = speech.play(segments, fromLine * 2, {
      rate: 0.82,
      volume,
      onSegmentStart: (i) => {
        setLine(Math.floor(i / 2));
        setPart(i % 2 === 0 ? "ta" : "en");
        setWord(null);
        setBeat((b) => b + 1);
      },
      onBoundary: (i, charIndex) => {
        if (i % 2 !== 0) return;
        const ws = starts[Math.floor(i / 2)];
        let w = 0;
        for (let k = 0; k < ws.length; k++) if (charIndex >= ws[k]) w = k;
        setWord(w);
        setBeat((b) => b + 1);
      },
      onEnd: () => {
        setPlaying(false);
        setPart(null);
        setWord(null);
        setDone(true);
        recordActivity("song", song.id);
      },
    });
    setPlaying(ok);
  };

  const toggle = () => {
    if (playing) {
      speech.stop();
      setPlaying(false);
      setPart(null);
      setWord(null);
    } else start(done ? 0 : line);
  };

  const replay = () => {
    setLine(0);
    start(0);
  };

  const pickLine = (i: number) => {
    setLine(i);
    if (playing) start(i);
  };

  const chooseSong = (id: string) => {
    speech.stop();
    setPlaying(false);
    setPart(null);
    setWord(null);
    setDone(false);
    setLine(0);
    setSongId(id);
  };

  const VolumeIcon = volume === 0 ? VolumeX : volume < 0.5 ? Volume1 : Volume2;

  return (
    <section id="songs" className={`tx-section tx-songs${playing ? " is-playing" : ""}`} aria-labelledby="tx-songs-title">
      <span className="tx-notes" aria-hidden>
        {["♪", "♫", "♪", "♬", "♫", "♪"].map((n, i) => (
          <span key={i} className="tx-note" style={{ "--n": i } as CSSProperties}>
            {n}
          </span>
        ))}
      </span>
      <SectionHead id="tx-songs-title" eyebrow="Sing-along" tamil="பாடி மகிழ்வோம்!" title="Sing, Learn & Shine!" />

      <div className="tx-song-layout">
        <Reveal className="tx-song-band" delay={0.05}>
          <div className={`tx-instrument tx-instrument--yazh${beat % 2 ? " is-beat-a" : " is-beat-b"}`}>
            <Yazh />
            <span className="tx-instrument-name">
              <span lang="ta">யாழ்</span> Yazh
            </span>
          </div>
          <div className={`tx-song-kili${playing ? " is-dancing" : ""}`} aria-hidden>
            <Kili />
          </div>
          <div className={`tx-instrument tx-instrument--parai${beat % 2 ? " is-beat-b" : " is-beat-a"}`}>
            <Parai />
            <span className="tx-instrument-name">
              <span lang="ta">பறை</span> Parai
            </span>
          </div>
        </Reveal>

        <Reveal className="tx-player" delay={0.1}>
          <div className="tx-song-picker" role="group" aria-label="Choose a song">
            {SONGS.map((s) => (
              <button key={s.id} type="button" className={`tx-chip-btn${s.id === songId ? " is-active" : ""}`} aria-pressed={s.id === songId} onClick={() => chooseSong(s.id)}>
                <span lang="ta">{s.tamil}</span>
              </button>
            ))}
          </div>
          <p className="tx-player-meta">
            {song.title} · {song.author}
          </p>

          <ol className="tx-lyrics">
            {song.lines.map((l, i) => {
              const isCurrent = i === line && (playing || part !== null);
              return (
                <li key={l.tr} className={`${i === line ? "is-current" : ""}${isCurrent ? " is-live" : ""}`}>
                  <button type="button" className="tx-lyric" onClick={() => pickLine(i)} aria-current={i === line ? "true" : undefined}>
                    <span className="tx-lyric-ta" lang="ta">
                      {l.ta.split(" ").map((w, k) => (
                        <span key={k} className={isCurrent && part === "ta" && word === k ? "is-word" : undefined}>
                          {w}{" "}
                        </span>
                      ))}
                    </span>
                    <span className="tx-lyric-tr">{l.tr}</span>
                    <span className={`tx-lyric-en${isCurrent && part === "en" ? " is-speaking" : ""}`}>{l.en}</span>
                  </button>
                </li>
              );
            })}
          </ol>

          <div className="tx-controls">
            <button type="button" className="tx-ctrl tx-ctrl--main" onClick={toggle} disabled={!speech.supported} aria-label={playing ? "Pause song" : "Play song"}>
              {playing ? <Pause size={26} aria-hidden /> : <Play size={26} aria-hidden />}
            </button>
            <button type="button" className="tx-ctrl" onClick={replay} disabled={!speech.supported} aria-label="Replay song">
              <RotateCcw size={20} aria-hidden />
            </button>
            <label className="tx-volume">
              <VolumeIcon size={20} aria-hidden />
              <span className="tx-visually-hidden">Volume</span>
              <input type="range" min={0} max={1} step={0.1} value={volume} onChange={(e) => setVolume(Number(e.target.value))} />
            </label>
          </div>
          {done && <p className="tx-story-done">Beautiful singing! A star bloomed in Song Garden 🌸</p>}
          <VoiceNotice supported={speech.supported} voicesLoaded={speech.voicesLoaded} hasTamilVoice={speech.hasTamilVoice} />
          <p className="tx-fineprint">
            Lines are read aloud by your device's voice and each word lights up as it is spoken. Recorded, sung versions
            aren't available yet. Volume changes apply from the next line.
          </p>
        </Reveal>
      </div>
    </section>
  );
}
