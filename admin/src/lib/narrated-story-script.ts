/**
 * Reads a narrated story pasted in the Tamixa story format and builds its interactive graph, so a non-coder can add
 * a கதை கேளு / எதிர் புதிர் / திரையாட்டம் story from the "Add a story" page. Same rules as the content team's
 * build_graph.py scripts (2026-11):
 *
 *   ## Summary (intro screen)
 *   > two or three lines shown before the story
 *
 *   ## Scenes
 *   **s01 · scene title**
 *   > narration (one paragraph, may span several "> " lines)
 *   **s02 · scene title**
 *   > …
 *
 * Scenes must be numbered s01, s02, … in order. The app plays them straight through (nextSegmentId) and shows the
 * ending card after the last one. Narration must be plain text (no markdown) and at most 4000 characters per scene,
 * the limit of the audio API.
 */

export type NarratedStyle = "kathai_kelu" | "rashomon" | "thiraiyattam";

export interface ParsedScene {
  id: string;
  title: string;
  text: string;
  words: number;
}

export interface ParseProblem {
  /** Scene id when the problem belongs to one scene. */
  sceneId?: string;
  message: string;
}

export interface ParsedNarratedStory {
  summary: string;
  scenes: ParsedScene[];
  problems: ParseProblem[];
  totalWords: number;
  /** Rough listening time at the narrator's pace (about 80 words a minute for spoken Tamil). */
  minutes: number;
}

export const MAX_SCENE_CHARS = 4000;
const WORDS_PER_MINUTE = 80;

const SCENE_HEADER = /^\*\*\s*(s\d{1,3})\s*[·•.\-:]\s*([^*]+?)\s*\*\*\s*$/;

function words(text: string): number {
  return text.split(/\s+/).filter(Boolean).length;
}

/** Reads the pasted text. Never throws: everything wrong is returned in `problems`. */
export function parseNarratedStory(raw: string): ParsedNarratedStory {
  const lines = raw.replace(/\r\n?/g, "\n").split("\n");
  const problems: ParseProblem[] = [];
  const scenes: ParsedScene[] = [];
  let summary = "";
  let inSummary = false;
  let current: { id: string; title: string; parts: string[] } | null = null;

  const flush = () => {
    if (!current) return;
    const text = current.parts.join(" ").replace(/\s+/g, " ").trim();
    scenes.push({ id: current.id, title: current.title, text, words: words(text) });
    current = null;
  };

  for (const line of lines) {
    const t = line.trim();
    if (/^#{1,3}\s*summary/i.test(t)) {
      flush();
      inSummary = true;
      continue;
    }
    if (/^#{1,3}\s/.test(t)) {
      flush();
      inSummary = false;
      continue;
    }
    const header = t.match(SCENE_HEADER);
    if (header) {
      flush();
      inSummary = false;
      const num = parseInt(header[1].slice(1), 10);
      current = { id: `s${String(num).padStart(2, "0")}`, title: header[2].trim(), parts: [] };
      continue;
    }
    if (t.startsWith(">")) {
      const body = t.replace(/^>\s?/, "").trim();
      if (current) current.parts.push(body);
      else if (inSummary && !summary) summary = body;
      else if (inSummary) summary = `${summary} ${body}`;
    }
  }
  flush();

  if (!summary) problems.push({ message: "No summary found. Add a '## Summary' heading with a '> ' line under it." });
  if (scenes.length === 0) {
    problems.push({ message: "No scenes found. Each scene starts with a line like **s01 · title** and then '> ' narration lines." });
  }
  scenes.forEach((s, i) => {
    const want = `s${String(i + 1).padStart(2, "0")}`;
    if (s.id !== want) problems.push({ sceneId: s.id, message: `Scene ${s.id} is out of order: expected ${want} here.` });
    if (!s.text) problems.push({ sceneId: s.id, message: `Scene ${s.id} has no narration. Add '> ' lines under its title.` });
    if (s.text.length > MAX_SCENE_CHARS) {
      problems.push({ sceneId: s.id, message: `Scene ${s.id} is too long (${s.text.length} characters, max ${MAX_SCENE_CHARS}). Split it into two scenes.` });
    }
    if (/[#*_`]/.test(s.text)) {
      problems.push({ sceneId: s.id, message: `Scene ${s.id} has markdown marks (# * _ \`). The narrator would read them; remove them.` });
    }
  });
  const ids = scenes.map((s) => s.id);
  ids.forEach((id, i) => {
    if (ids.indexOf(id) !== i) problems.push({ sceneId: id, message: `Scene ${id} appears twice.` });
  });

  const totalWords = scenes.reduce((n, s) => n + s.words, 0);
  return { summary, scenes, problems, totalWords, minutes: Math.max(1, Math.round(totalWords / WORDS_PER_MINUTE)) };
}

export interface NarratedGraphOptions {
  style: NarratedStyle;
  narratorVoice: string;
  /** Title of the ending card. */
  endingTitle?: string;
}

/** The play_the_story graph the app plays straight through, scene after scene. */
export function buildNarratedGraph(story: ParsedNarratedStory, opts: NarratedGraphOptions): Record<string, unknown> {
  const segments: Record<string, Record<string, unknown>> = {};
  story.scenes.forEach((s, i) => {
    const seg: Record<string, unknown> = { text: s.text, title: s.title, choices: [] };
    if (i + 1 < story.scenes.length) seg.nextSegmentId = story.scenes[i + 1].id;
    else seg.ending = "truth";
    segments[s.id] = seg;
  });
  return {
    format: "play_the_story",
    storyStyle: opts.style,
    narratorVoice: opts.narratorVoice,
    summary: story.summary,
    characters: [],
    endings: [{ id: "truth", title: opts.endingTitle ?? (opts.style === "rashomon" ? "முழு உண்மை" : "கதை முடிஞ்சுது") }],
    startSegmentId: story.scenes[0]?.id ?? "s01",
    segments,
  };
}

/** Keeps the audio (and pictures) already made when the same scene text is saved again. */
export function carryOverMedia(next: Record<string, unknown>, previous: Record<string, unknown> | null): Record<string, unknown> {
  const prevSegs = (previous?.segments ?? {}) as Record<string, Record<string, unknown>>;
  const segs = next.segments as Record<string, Record<string, unknown>>;
  for (const [id, seg] of Object.entries(segs)) {
    const old = prevSegs[id];
    if (!old || old.text !== seg.text) continue; // changed text needs a new recording
    for (const f of ["audioUrl", "pictures", "imageUrl"]) if (old[f]) seg[f] = old[f];
  }
  return next;
}

/** Scenes that still need a recording. */
export function scenesWithoutAudio(graph: Record<string, unknown>): string[] {
  const segs = (graph.segments ?? {}) as Record<string, Record<string, unknown>>;
  return Object.keys(segs)
    .sort()
    .filter((id) => !segs[id]?.audioUrl);
}
