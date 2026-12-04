/**
 * One subtitle line with the word being spoken lit up gold, as in the Android app's story player: the line's time is
 * shared evenly among its words (a small lead so the word lights as it is heard).
 */
export function SpokenLine({
  line,
  time,
  lang,
  lineKey,
}: {
  line: { start: number; end: number; text: string };
  /** Seconds into the recording the line belongs to. */
  time: number;
  lang?: string;
  lineKey: string;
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
    <p key={lineKey} className="rs-subtitle" lang={lang}>
      {words.map((word, i) => (
        <span key={i} className={i === now ? "cp-word is-now" : "cp-word"}>
          {word}
          {i < words.length - 1 ? " " : ""}
        </span>
      ))}
    </p>
  );
}
