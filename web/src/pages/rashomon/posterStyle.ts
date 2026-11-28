/**
 * Which film-title style a poster card's title uses (PosterTitle): known stories have a chosen style to suit their
 * mood; any other story gets one of the same styles, always the same one for it.
 */
/** The film-title styles. */
export const STYLES = [
  "moonlit",
  "thriller",
  "epic",
  "playful",
  "mystery",
] as const;
export type PosterStyle = (typeof STYLES)[number];

/** The style chosen for each known story (by its id). */
const CHOSEN: Record<string, PosterStyle> = {
  "the-night-the-moon-fell": "moonlit", // நிலா குளத்தில் விழுந்த இரவு — a moonlit fairy tale
  "kaanaamal-pona-panam": "thriller", // காணாமல் போன பணம் — a school mystery (the site's own story now)
  "89": "thriller", // the same story from the library
  "90": "epic", // சத்திய மாணிக்கம் — the legend of a magic gem
  "91": "playful", // பட்டம் அறுந்த நாள் — a village kite contest
  "96": "mystery", // கண்ணாமூச்சி — hide-and-seek one evening
};

export function posterStyle(id: string | number, title: string): PosterStyle {
  const chosen = CHOSEN[String(id)];
  if (chosen) return chosen;
  let h = 0;
  for (const ch of `${id}${title}`)
    h = (h * 31 + (ch.codePointAt(0) ?? 0)) >>> 0;
  return STYLES[h % STYLES.length];
}
