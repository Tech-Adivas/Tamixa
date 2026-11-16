import { useCallback, useEffect, useRef, useState, type CSSProperties, type PointerEvent } from "react";
import { Link } from "react-router-dom";
import { BookOpen, Square, Volume2, X } from "lucide-react";
import { CoverArt } from "./art";
import { TREASURES, type Treasure } from "./content";
import { recordActivity } from "./progress";
import { Reveal, SectionHead, VoiceNotice } from "./ui";
import { useSpeech } from "./useSpeech";

function TreasureBook({ treasure, index, onOpen }: { treasure: Treasure; index: number; onOpen: (t: Treasure) => void }) {
  const ref = useRef<HTMLDivElement>(null);

  const onMove = (e: PointerEvent<HTMLDivElement>) => {
    if (e.pointerType !== "mouse" || !ref.current) return;
    const r = ref.current.getBoundingClientRect();
    const x = (e.clientX - r.left) / r.width - 0.5;
    const y = (e.clientY - r.top) / r.height - 0.5;
    ref.current.style.setProperty("--tilt-y", `${x * 26}deg`);
    ref.current.style.setProperty("--tilt-x", `${-y * 14}deg`);
  };
  const onLeave = () => {
    ref.current?.style.setProperty("--tilt-y", "0deg");
    ref.current?.style.setProperty("--tilt-x", "0deg");
  };

  const style = {
    "--from": treasure.theme.from,
    "--to": treasure.theme.to,
    "--ink": treasure.theme.ink,
    "--accent": treasure.theme.accent,
    "--i": index,
  } as CSSProperties;

  return (
    <Reveal as="article" className="tx-treasure" delay={index * 0.06}>
      <div style={style} className="tx-treasure-inner">
        <div className="tx-tbook-stage" ref={ref} onPointerMove={onMove} onPointerLeave={onLeave} onClick={() => onOpen(treasure)} aria-hidden>
          <div className="tx-tbook">
            <div className="tx-tbook-face tx-tbook-front">
              <CoverArt id={treasure.id} from={treasure.theme.from} to={treasure.theme.to} />
              <span className="tx-tbook-title">
                <span lang="ta">{treasure.tamil}</span>
                <small>{treasure.title}</small>
              </span>
            </div>
            <div className="tx-tbook-face tx-tbook-back" />
            <div className="tx-tbook-face tx-tbook-spine" />
            <div className="tx-tbook-face tx-tbook-pages" />
            <div className="tx-tbook-face tx-tbook-top" />
          </div>
          <span className="tx-tbook-shadow" />
        </div>
        <div className="tx-treasure-text">
          <span className="tx-treasure-kind">{treasure.kind}</span>
          <h3 className="tx-treasure-title">
            <span lang="ta">{treasure.tamil}</span>
            <span className="tx-treasure-en">{treasure.title}</span>
          </h3>
          <p className="tx-treasure-blurb">{treasure.blurb}</p>
          <button type="button" className="tx-btn tx-btn--explore" onClick={() => onOpen(treasure)} aria-label={`Explore ${treasure.title}`}>
            <BookOpen size={18} aria-hidden /> Explore
          </button>
        </div>
      </div>
    </Reveal>
  );
}

function TreasurePreview({ treasure, onClose }: { treasure: Treasure | null; onClose: () => void }) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const [speakingLine, setSpeakingLine] = useState<number | null>(null);
  const speech = useSpeech(() => setSpeakingLine(null));
  const { stop } = speech;

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;
    if (treasure) {
      recordActivity("treasure", treasure.id);
      if (!dialog.open) {
        if (typeof dialog.showModal === "function") dialog.showModal();
        else dialog.setAttribute("open", "");
      }
    } else if (dialog.open) {
      if (typeof dialog.close === "function") dialog.close();
      else dialog.removeAttribute("open");
    }
  }, [treasure]);

  const close = useCallback(() => {
    stop();
    setSpeakingLine(null);
    onClose();
  }, [stop, onClose]);

  const listen = () => {
    if (!treasure) return;
    if (speakingLine !== null) {
      stop();
      setSpeakingLine(null);
      return;
    }
    const segments = treasure.verse.flatMap((v) => [
      { text: v.ta, lang: "ta" as const },
      { text: v.en, lang: "en" as const },
    ]);
    speech.play(segments, 0, {
      rate: 0.85,
      onSegmentStart: (i) => setSpeakingLine(Math.floor(i / 2)),
      onEnd: () => setSpeakingLine(null),
    });
  };

  return (
    <dialog
      ref={dialogRef}
      className="tx-preview"
      aria-labelledby="tx-preview-title"
      onClose={close}
      onCancel={(e) => {
        e.preventDefault();
        close();
      }}
      onClick={(e) => {
        if (e.target === e.currentTarget) close();
      }}
    >
      {treasure && (
        <div
          className="tx-preview-book"
          style={{ "--from": treasure.theme.from, "--to": treasure.theme.to, "--ink": treasure.theme.ink } as CSSProperties}
        >
          <button type="button" className="tx-preview-close" onClick={close} aria-label="Close preview">
            <X size={22} aria-hidden />
          </button>
          <div className="tx-preview-page tx-preview-page--left">
            <div className="tx-preview-cover">
              <CoverArt id={treasure.id} from={treasure.theme.from} to={treasure.theme.to} />
            </div>
            <h3 id="tx-preview-title" className="tx-preview-title">
              <span lang="ta">{treasure.tamil}</span>
              <span>{treasure.title}</span>
            </h3>
            <p className="tx-preview-meta">
              by {treasure.author} · {treasure.era}
            </p>
            <p className="tx-preview-about">{treasure.about}</p>
          </div>
          <div className="tx-preview-page tx-preview-page--right">
            <p className="tx-eyebrow">{treasure.verseLabel}</p>
            <div className="tx-preview-verse">
              {treasure.verse.map((line, i) => (
                <div key={line.tr} className={`tx-preview-line${speakingLine === i ? " is-speaking" : ""}`}>
                  <p className="tx-preview-ta" lang="ta">
                    {line.ta}
                  </p>
                  <p className="tx-preview-tr">{line.tr}</p>
                  <p className="tx-preview-en">{line.en}</p>
                </div>
              ))}
            </div>
            <div className="tx-preview-actions">
              <button type="button" className="tx-btn tx-btn--primary" onClick={listen} disabled={!speech.supported}>
                {speakingLine !== null ? <Square size={18} aria-hidden /> : <Volume2 size={18} aria-hidden />}
                {speakingLine !== null ? "Stop" : "Listen"}
              </button>
              <Link to="/register" className="tx-btn tx-btn--ghost">
                Save to my library
              </Link>
            </div>
            <VoiceNotice supported={speech.supported} voicesLoaded={speech.voicesLoaded} hasTamilVoice={speech.hasTamilVoice} />
          </div>
        </div>
      )}
    </dialog>
  );
}

export function TreasureLibrary() {
  const [open, setOpen] = useState<Treasure | null>(null);
  const handleClose = useCallback(() => setOpen(null), []);

  return (
    <section id="library" className="tx-section tx-library" aria-labelledby="tx-library-title">
      <SectionHead
        id="tx-library-title"
        eyebrow="The Tamil Treasure Library"
        tamil="அறிவுக் களஞ்சியம்"
        title="Open a book of ancient wisdom"
        sub="Six classics of Tamil literature. Tap a book to peek inside, hear a real verse and learn what it means."
      />
      <div className="tx-shelf">
        {TREASURES.map((t, i) => (
          <TreasureBook key={t.id} treasure={t} index={i} onOpen={setOpen} />
        ))}
      </div>
      <TreasurePreview treasure={open} onClose={handleClose} />
    </section>
  );
}
