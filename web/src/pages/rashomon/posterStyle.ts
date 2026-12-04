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
  "sathiya-manikkam": "epic", // சத்திய மாணிக்கம் — the site's own story now
  "89": "thriller", // the same story from the library
  "90": "epic", // சத்திய மாணிக்கம் — the legend of a magic gem
  "91": "playful", // பட்டம் அறுந்த நாள் — a village kite contest
  "96": "mystery", // கண்ணாமூச்சி — hide-and-seek one evening
  // கதையோடு விளையாடு (Learn with Tamixa) stories, also shown as posters.
  "75": "playful", // தாத்தாவுடன் வங்கிக்கு — a day at the bank with Thatha
  "79": "mystery", // நூலகத்தில் ஒரு சாகசம் — hunting for a book in the library
  "80": "epic", // விதையிலிருந்து உணவு வரை — a rice grain's long journey
  "81": "playful", // குட்டி நகரத்தின் பெரிய சாகசம் — a fun day in a little town
};

export function posterStyle(id: string | number, title: string): PosterStyle {
  const chosen = CHOSEN[String(id)];
  if (chosen) return chosen;
  let h = 0;
  for (const ch of `${id}${title}`)
    h = (h * 31 + (ch.codePointAt(0) ?? 0)) >>> 0;
  return STYLES[h % STYLES.length];
}
