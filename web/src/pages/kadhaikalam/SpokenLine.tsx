/**
 * One subtitle line with the word being spoken lit up gold, as in the Android app's story player: the line's time is
 * shared evenly among its words (a small lead so the word lights as it is heard). Animated (rashomon.css): the line
 * glides up out of a soft blur, its words rise in one after another, the word being spoken lifts and glows, the words
 * already said stay bright and the ones still to come wait a little dimmer.
 */
export function SpokenLine({
  line,
  time,
  lang,
  lineKey,
  hidden = false,
}: {
  line: { start: number; end: number; text: string };
  /** Seconds into the recording the line belongs to. */
  time: number;
  lang?: string;
  lineKey: string;
  /** Hide it from screen readers (the words are also in the text beside the picture). */
  hidden?: boolean;
}) {
  const words = line.text.split(" ");
  const now = Math.min(
    words.length - 1,
    Math.floor(
      ((time + 0.08 - line.start) / Math.max(line.end - line.start, 0.01)) *
        words.length,
    ),
  );
  return (
    <p
      key={lineKey}
      className="rs-subtitle"
      lang={lang}
      aria-hidden={hidden || undefined}
    >
      {words.map((word, i) => (
        <span key={i}>
          <span
            className={`cp-word ${i === now ? "is-now" : i < now ? "is-said" : "is-coming"}`}
            style={{ "--i": i } as React.CSSProperties}
          >
            {word}
          </span>
          {i < words.length - 1 ? " " : ""}
        </span>
      ))}
    </p>
  );
}
