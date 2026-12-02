/**
 * The title on a poster card (எதிர் புதிர்), written at the bottom of the cover like a film's title, each story in
 * its own film-title style (font + finish) to suit its mood. Fonts are loaded in index.html; styling is in
 * rashomon.css (.rs-pt--<style>).
 *
 * Known stories have a chosen style; any other story gets one of the same styles, always the same one for it.
 * A cover with the title already painted on it (`painted`) gets no title of its own on screen; it is still there
 * for screen readers.
 */

import { posterStyle } from "./posterStyle";

export function PosterTitle({
  id,
  title,
  lang,
  painted = false,
}: {
  id: string | number;
  title: string;
  lang?: string;
  /** The cover already shows the title. */
  painted?: boolean;
}) {
  if (painted)
    return (
      <span className="visually-hidden" lang={lang}>
        {title}
      </span>
    );
  return (
    <span className="rs-card-text">
      <span
        className={`rs-card-title rs-pt rs-pt--${posterStyle(id, title)}`}
        lang={lang}
      >
        {title}
      </span>
    </span>
  );
}
