/**
 * The Rashomon stories of Ethir Puthir (/kadhaikalam/ethir-puthir): one event, told by several people, each
 * from where they stood. A section of its own, separate from the Marutham game. The page shows each story as
 * a card; a card opens a pop-up that first introduces the characters, then plays the whole story once: the
 * opening, every character's side in turn, then the ending (one recording, with pictures that change as the
 * story goes and subtitles). /kadhaikalam/ethir-puthir/<id> shows the same story as a page.
 *
 * Each story lives in its own file in ./stories (JSON, so the voice and picture generator reads the same
 * text). Fields:
 * - `id`: short, lower-case, words joined by "-" (it becomes part of the address and the folder in
 *   /public/rashomon that holds its pictures and recordings), e.g. "the-night-the-moon-fell".
 * - `lang`: the story's language ("ta" for Tamil), so screen readers and fonts treat it right.
 * - `poster`: the card's cover, portrait (2:3), with the title already painted on it (then the card shows no
 *   title of its own, only for screen readers);
 * - `image`: the story's picture; `audio`: the whole story read once (without it the words are shown and
 *   the recording is "coming soon").
 * - `opening` / `ending`: the parts before and after the characters' sides.
 * - `characters`: who tells it, in the order their sides are told. For each:
 *   - `id`: short, lower-case, e.g. "muyal";
 *   - `heading`: the title of their side, e.g. "முயல் சொன்ன கதை";
 *   - `intro`: a line or two introducing them;
 *   - `image`: their portrait; `figure`: their full-body picture (the portrait without one);
 *   - `text`: their side, in their own voice; separate paragraphs with a blank line;
 *   - `scenes`: the pictures shown in turn during their side; each from the paragraph containing `at`.
 * - `openingScenes` / `endingScenes`: the same for the opening and ending.
 * - `timeline` (built by the media generator into <id>.timeline.json): for the whole-story recording
 *   (`full`), when each paragraph and sentence is spoken (the subtitles) and when each scene starts.
 *   Paragraph ids: o<n> (opening), <character id>-heading and <character id>-s<n> (their side), e<n> (ending).
 */
import theNightTheMoonFell from "./stories/the-night-the-moon-fell.json";
import theNightTheMoonFellTimeline from "./stories/the-night-the-moon-fell.timeline.json";
import kaanaamalPonaPanam from "./stories/kaanaamal-pona-panam.json";
import kaanaamalPonaPanamTimeline from "./stories/kaanaamal-pona-panam.timeline.json";
import sathiyaManikkam from "./stories/sathiya-manikkam.json";
import sathiyaManikkamTimeline from "./stories/sathiya-manikkam.timeline.json";

/** A picture shown from the paragraph that contains `at` (or from the start). */
export type RashomonScene = { image: string; at?: string };

/** A stretch of a paragraph (a sentence) and when it is spoken. */
export type RashomonCuePart = { start: number; end: number; text: string };

/** A paragraph and when it is spoken (seconds into the recording), with its sentences (`parts`) timed.
 * `id` matches the text panel. */
export type RashomonCue = {
  id: string;
  start: number;
  end: number;
  text: string;
  parts?: RashomonCuePart[];
};

/** When things happen in a recording. */
export type RashomonTimeline = {
  duration: number;
  cues: RashomonCue[];
  scenes: { start: number; image: string }[];
};

export type RashomonCharacter = {
  id: string;
  name: string;
  /** Who they are in the story, e.g. "the potter". */
  role: string;
  heading?: string;
  intro: string;
  image?: string;
  figure?: string;
  scene?: string;
  text: string;
  scenes?: RashomonScene[];
};

export type RashomonStory = {
  id: string;
  lang?: string;
  title: string;
  /** One or two sentences about the event everyone is telling. */
  summary: string;
  /** The card's cover (portrait 2:3) with the title painted on it. */
  poster?: string;
  /** The cover has no title painted on it: the card writes the title at its bottom. */
  posterTitle?: boolean;
  image?: string;
  /** The whole story read once. */
  audio?: string;
  opening?: string;
  ending?: string;
  openingScenes?: RashomonScene[];
  endingScenes?: RashomonScene[];
  /** `full`: the whole-story recording. */
  timeline?: Record<string, RashomonTimeline>;
  characters: RashomonCharacter[];
  /** Optional question to leave the reader with; a general one is used without it. */
  question?: string;
};

export const RASHOMON_STORIES: RashomonStory[] = [
  {
    ...(theNightTheMoonFell as RashomonStory),
    timeline: theNightTheMoonFellTimeline as Record<string, RashomonTimeline>,
  },
  {
    ...(kaanaamalPonaPanam as RashomonStory),
    timeline: kaanaamalPonaPanamTimeline as Record<string, RashomonTimeline>,
  },
  {
    ...(sathiyaManikkam as RashomonStory),
    timeline: sathiyaManikkamTimeline as Record<string, RashomonTimeline>,
  },
];
