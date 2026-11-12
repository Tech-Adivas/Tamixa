/**
 * Point-of-view interactive stories: the admin writes a summary, the characters, and for each character its own
 * scenes (narration, question, choices → next scene). Everything lives inside the story's interactive graph JSON:
 *
 *   {
 *     "summary": "...",                       // shown to the child before choosing a character
 *     "characters": [{ "id", "name", "about", "imageUrl", "startSegmentId" }],
 *     "startSegmentId": "...",                // default start (first character) — older app versions play this
 *     "segments": { "<id>": { "characterId", "text", "question", "audioUrl", "choices": [...] } }
 *   }
 *
 * Segments without `characterId` (stories made before characters existed) are left untouched.
 * All functions are pure: they take graph JSON text and return new JSON text.
 */

import { activityType } from "./activity-registry";

export type StoryCharacter = {
  id: string;
  name: string;
  about: string;
  imageUrl: string;
  startSegmentId: string;
  /** False for a character the child talks to but cannot play as (e.g. the alien who asks questions). */
  playable: boolean;
  /** Tamixa, the companion who pops up with doubts and hints (never playable, has no scenes). */
  companion: boolean;
  /** Full-body cut-out (transparent PNG) for the companion's comic pop-up in the app; "" = use [imageUrl]. */
  popImageUrl: string;
  /** Voice for this character's lines (companion doubts / hints) in the segment audio studio; "" = narrator voice. */
  voiceProfile: string;
};

export type SceneChoice = {
  id: string;
  label: string;
  /** Empty for a wrong answer of a learning question (the question is asked again). */
  nextSegmentId: string;
  skillDeltas?: Record<string, number>;
  /** Learning question: true = right answer, false = wrong; undefined = ordinary story choice. */
  correct?: boolean;
  /** The character's reply to this answer: a helper segment (kind "reply") holding its text and audio. */
  replySegmentId?: string;
};

export type CharacterScene = {
  id: string;
  characterId: string;
  text: string;
  question: string;
  audioUrl: string;
  choices: SceneChoice[];
  /** "கற்றுக்கொள்ளலாம்" box before the question: a helper segment (kind "learn"). */
  learnSegmentId?: string;
  /** Button after the explanation, e.g. "இப்போது நீங்கள் ஏலியனுக்குச் சொல்லலாம்". */
  answerPrompt: string;
  /** Id of the character asking this scene's question (shown with their picture and name in the app). */
  askedBy: string;
  /** Scene without choices: the scene that follows by itself ("" = this scene is an ending). */
  nextSegmentId: string;
  /** Tamixa's doubt after this scene: her line (kind "doubt", Tamixa's voice) and the narrator's answer ("explain"). */
  doubtSegmentId?: string;
  explainSegmentId?: string;
  /** Learning question: Tamixa's hint after the second wrong answer (kind "hint", Tamixa's voice). */
  hintSegmentId?: string;
  /** Scene that continues by itself: the teaching activity after it (kind "activity"), e.g. filling grandpa's form. */
  activitySegmentId?: string;
};

/** One box of the activity's form as the admin writes it: its label, the right card's text and a hint. */
export type TeachField = { id: string; label: string; answer: string; hint: string };

/**
 * Teaching activity after a scene (after Tamixa's doubt, if any): Tamixa hands over ("can you teach grandpa?"), the
 * child drags cards into the form's boxes, Tamixa praises. Each field's [TeachField.answer] becomes its right card;
 * [distractors] are extra wrong cards.
 */
export type TeachActivity = {
  /** Tamixa's handoff line (her voice). */
  handoff: string;
  /** Heading on the form, e.g. "பணம் எடுக்கும் படிவம்". */
  title: string;
  fields: TeachField[];
  distractors: string[];
  /** Tamixa's praise when the form is done (her voice); "" = the app's default praise. */
  praise: string;
};

/** Helper segments that are not story scenes. */
export const SEGMENT_KIND_LEARN = "learn";
export const SEGMENT_KIND_REPLY = "reply";
export const SEGMENT_KIND_DOUBT = "doubt";
export const SEGMENT_KIND_EXPLAIN = "explain";
export const SEGMENT_KIND_HINT = "hint";
/** Teaching activity: Tamixa's handoff line holding the form, and her praise when it is done. */
export const SEGMENT_KIND_ACTIVITY = "activity";
export const SEGMENT_KIND_PRAISE = "praise";
/** Activity: Tamixa's encouragement after a wrong try, and her optional closing line. */
export const SEGMENT_KIND_RETRY = "retry";
export const SEGMENT_KIND_COMPLETION = "completion";
/** Helper kinds spoken by the companion (Tamixa) — generated with her voice. */
export const COMPANION_SPOKEN_KINDS = [
  SEGMENT_KIND_DOUBT,
  SEGMENT_KIND_HINT,
  SEGMENT_KIND_ACTIVITY,
  SEGMENT_KIND_PRAISE,
  SEGMENT_KIND_RETRY,
  SEGMENT_KIND_COMPLETION,
];
/** The only activity type the app plays so far. */
export const ACTIVITY_TYPE_FILL_FORM = "fill_form";

export const learnSegmentIdFor = (sceneId: string) => `${sceneId}__learn`;
export const replySegmentIdFor = (sceneId: string, choiceId: string) => `${sceneId}__reply_${choiceId}`;
export const doubtSegmentIdFor = (sceneId: string) => `${sceneId}__doubt`;
export const explainSegmentIdFor = (sceneId: string) => `${sceneId}__explain`;
export const hintSegmentIdFor = (sceneId: string) => `${sceneId}__hint`;
export const activitySegmentIdFor = (sceneId: string) => `${sceneId}__activity`;
export const praiseSegmentIdFor = (sceneId: string) => `${sceneId}__praise`;
export const retrySegmentIdFor = (sceneId: string) => `${sceneId}__retry`;
export const completionSegmentIdFor = (sceneId: string) => `${sceneId}__completion`;

/** A learning question: at least one answer is marked correct. */
export const isLearningQuestion = (scene: Pick<CharacterScene, "choices">) => scene.choices.some((c) => c.correct === true);

type Json = Record<string, unknown>;

export type ParsedGraph = { ok: true; graph: Json } | { ok: false; error: string };

export function parseGraph(raw: string | null | undefined): ParsedGraph {
  const t = (raw ?? "").trim();
  if (!t) return { ok: true, graph: { startSegmentId: "", segments: {} } };
  try {
    const v = JSON.parse(t);
    if (v === null || typeof v !== "object" || Array.isArray(v)) return { ok: false, error: "Root must be a JSON object" };
    const g = v as Json;
    if (g.segments === undefined) g.segments = {};
    if (g.segments === null || typeof g.segments !== "object" || Array.isArray(g.segments)) {
      return { ok: false, error: "segments must be an object" };
    }
    return { ok: true, graph: g };
  } catch (e) {
    return { ok: false, error: e instanceof Error ? e.message : String(e) };
  }
}

const str = (v: unknown): string => (typeof v === "string" ? v : "");

function segmentsOf(graph: Json): Record<string, Json> {
  return graph.segments as Record<string, Json>;
}

export function readSummary(graph: Json): string {
  return str(graph.summary);
}

export function readCharacters(graph: Json): StoryCharacter[] {
  const list = Array.isArray(graph.characters) ? graph.characters : [];
  return list
    .filter((c): c is Json => c !== null && typeof c === "object" && !Array.isArray(c))
    .map((c) => ({
      // Fields this editor doesn't know (appearance, poses, transformText, …) are carried through and saved back.
      ...c,
      id: str(c.id),
      name: str(c.name),
      about: str(c.about),
      imageUrl: str(c.imageUrl),
      startSegmentId: str(c.startSegmentId),
      playable: c.playable !== false && c.companion !== true,
      companion: c.companion === true,
      voiceProfile: str(c.voiceProfile),
      popImageUrl: str(c.popImageUrl),
    }));
}

/** The story's companion (Tamixa), if added. */
export function readCompanion(graph: Json): StoryCharacter | undefined {
  return readCharacters(graph).find((c) => c.companion);
}

/** Helper segments spoken by the companion (doubts, hints): the audio studio voices them with her voice. */
export function companionSpokenSegmentIds(graph: Json): string[] {
  return Object.entries(segmentsOf(graph))
    .filter(([, s]) => s && COMPANION_SPOKEN_KINDS.includes(str(s.kind)))
    .map(([id]) => id);
}

/** The character's scenes in the order they were added (JSON key order); explanation / reply helpers excluded. */
export function readScenes(graph: Json, characterId: string): CharacterScene[] {
  return Object.entries(segmentsOf(graph))
    .filter(([, s]) => s && typeof s === "object" && s.characterId === characterId && !s.kind)
    .map(([id, s]) => ({
      id,
      characterId,
      text: str(s.text),
      question: str(s.question),
      audioUrl: str(s.audioUrl),
      answerPrompt: str(s.answerPrompt),
      askedBy: str(s.askedBy),
      nextSegmentId: str(s.nextSegmentId),
      ...(str(s.learnSegmentId) ? { learnSegmentId: str(s.learnSegmentId) } : {}),
      ...(str(s.doubtSegmentId) ? { doubtSegmentId: str(s.doubtSegmentId) } : {}),
      ...(str(s.explainSegmentId) ? { explainSegmentId: str(s.explainSegmentId) } : {}),
      ...(str(s.hintSegmentId) ? { hintSegmentId: str(s.hintSegmentId) } : {}),
      ...(str(s.activitySegmentId) ? { activitySegmentId: str(s.activitySegmentId) } : {}),
      choices: (Array.isArray(s.choices) ? s.choices : [])
        .filter((c): c is Json => c !== null && typeof c === "object")
        .map((c) => ({
          // Unknown choice fields ("Play the story": imageUrl, area, sets, requires) are kept when choices are saved.
          ...c,
          id: str(c.id),
          label: str(c.label),
          nextSegmentId: str(c.nextSegmentId),
          ...(c.skillDeltas && typeof c.skillDeltas === "object" ? { skillDeltas: c.skillDeltas as Record<string, number> } : {}),
          ...(typeof c.correct === "boolean" ? { correct: c.correct } : {}),
          ...(str(c.replySegmentId) ? { replySegmentId: str(c.replySegmentId) } : {}),
        })),
    }));
}

/** Text, picture and audio of a helper segment (explanation or reply); empty when it doesn't exist. */
export function readHelper(graph: Json, segmentId: string | undefined): { text: string; imageUrl: string; audioUrl: string } {
  const s = segmentId ? segmentsOf(graph)[segmentId] : undefined;
  return { text: str(s?.text), imageUrl: str(s?.imageUrl), audioUrl: str(s?.audioUrl) };
}

/**
 * Where the app lists the story (graph `format`): "pov" = பார்வைக் கதைகள் (choose a character, the default) or
 * "learn_with_tamixa" = Tamixa உடன் கற்போம் (short story, Tamixa teaches one small skill; no character picker).
 */
export const STORY_FORMAT_POV = "pov";
export const STORY_FORMAT_LEARN_WITH_TAMIXA = "learn_with_tamixa";
/** கதையாக மாறு: the child becomes a character and decides at picture-card decisions (see play-the-story.ts). */
export const STORY_FORMAT_PLAY_THE_STORY = "play_the_story";
export type StoryFormat =
  | typeof STORY_FORMAT_POV
  | typeof STORY_FORMAT_LEARN_WITH_TAMIXA
  | typeof STORY_FORMAT_PLAY_THE_STORY;

export function readFormat(graph: Json): StoryFormat {
  const f = str(graph.format).trim();
  if (f === STORY_FORMAT_LEARN_WITH_TAMIXA || f === STORY_FORMAT_PLAY_THE_STORY) return f;
  return STORY_FORMAT_POV;
}

/** Sets where the app lists the story; point of view (the default) is stored as no `format` at all. */
export function setFormat(raw: string, format: StoryFormat): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  if (format === STORY_FORMAT_LEARN_WITH_TAMIXA || format === STORY_FORMAT_PLAY_THE_STORY) g.format = format;
  else delete g.format;
  return stringify(g);
}

export function readRewardMessage(graph: Json): string {
  const r = graph.reward;
  return r && typeof r === "object" && !Array.isArray(r) ? str((r as Json).message) : "";
}

/** True when any scene is a learning question or has a teaching activity (then the stars / reward message apply). */
export function hasLearningQuestions(graph: Json): boolean {
  return Object.values(segmentsOf(graph)).some(
    (s) =>
      s &&
      !s.kind &&
      ((Array.isArray(s.choices) && (s.choices as Json[]).some((c) => c?.correct === true)) || str(s.activitySegmentId))
  );
}

/** The teaching activity after [sceneId] as the editor shows it; undefined when the scene has none. */
export function readActivity(graph: Json, sceneId: string): TeachActivity | undefined {
  const segs = segmentsOf(graph);
  const activityId = str(segs[sceneId]?.activitySegmentId);
  const seg = activityId ? segs[activityId] : undefined;
  if (!seg) return undefined;
  const a = (seg.activity && typeof seg.activity === "object" ? seg.activity : {}) as Json;
  const cards = (Array.isArray(a.cards) ? a.cards : []).filter((c): c is Json => c !== null && typeof c === "object");
  const labelOf = new Map(cards.map((c) => [str(c.id), str(c.label)]));
  const fields = (Array.isArray(a.fields) ? a.fields : [])
    .filter((f): f is Json => f !== null && typeof f === "object")
    .map((f) => ({ id: str(f.id), label: str(f.label), answer: labelOf.get(str(f.answer)) ?? "", hint: str(f.hint) }));
  const answerIds = new Set((Array.isArray(a.fields) ? (a.fields as Json[]) : []).map((f) => str(f?.answer)));
  return {
    handoff: str(seg.text),
    title: str(a.title),
    fields,
    distractors: cards.filter((c) => !answerIds.has(str(c.id))).map((c) => str(c.label)),
    praise: readHelper(graph, str(a.doneSegmentId)).text,
  };
}

/** Next free field id in an activity ("f1", "f2", …). */
export function nextFieldId(fields: TeachField[]): string {
  const taken = new Set(fields.map((f) => f.id));
  for (let i = 1; ; i++) if (!taken.has(`f${i}`)) return `f${i}`;
}

/**
 * Writes the teaching activity after a scene (null removes it). Each field's answer becomes its right card
 * (`card_<fieldId>`), the distractors wrong cards (`wrong_<n>`). Changed handoff / praise text clears its old audio.
 */
export function setActivity(raw: string, sceneId: string, activity: TeachActivity | null): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const segs = segmentsOf(g);
  const scene = segs[sceneId];
  if (!scene) return raw;
  if (!activity) {
    delete scene.activitySegmentId;
    dropUnusedHelpers(g, sceneId);
    return stringify(g);
  }
  const owner = str(scene.characterId);
  const activityId = activitySegmentIdFor(sceneId);
  const praiseId = praiseSegmentIdFor(sceneId);
  const hasPraise = setHelper(g, praiseId, owner, SEGMENT_KIND_PRAISE, activity.praise);
  const existing = segs[activityId];
  const keepAudio = existing && str(existing.text) === activity.handoff;
  const distractors = activity.distractors.filter((d) => d.trim());
  segs[activityId] = {
    ...(existing ?? {}),
    characterId: owner,
    kind: SEGMENT_KIND_ACTIVITY,
    text: activity.handoff,
    audioUrl: keepAudio ? str(existing.audioUrl) : "",
    choices: [],
    activity: {
      type: ACTIVITY_TYPE_FILL_FORM,
      title: activity.title,
      fields: activity.fields.map((f) => ({
        id: f.id,
        label: f.label,
        answer: `card_${f.id}`,
        ...(f.hint.trim() ? { hint: f.hint } : {}),
      })),
      cards: [
        ...activity.fields.map((f) => ({ id: `card_${f.id}`, label: f.answer })),
        ...distractors.map((label, i) => ({ id: `wrong_${i + 1}`, label })),
      ],
      ...(hasPraise ? { doneSegmentId: praiseId } : {}),
    },
  };
  scene.activitySegmentId = activityId;
  dropUnusedHelpers(g, sceneId);
  return stringify(g);
}

/** Problems that would make the app skip the activity, or confuse the child. Empty when it is ready. */
export function activityProblems(sceneId: string, a: TeachActivity): string[] {
  const problems: string[] = [];
  if (!a.handoff.trim()) problems.push(`${sceneId}: write Tamixa's "can you teach …?" line`);
  if (a.fields.length === 0) problems.push(`${sceneId}: the activity needs at least one form box`);
  a.fields.forEach((f, i) => {
    if (!f.label.trim()) problems.push(`${sceneId}: form box ${i + 1} needs a label`);
    if (!f.answer.trim()) problems.push(`${sceneId}: form box ${i + 1} needs its right card`);
  });
  const cards = [...a.fields.map((f) => f.answer.trim()), ...a.distractors.map((d) => d.trim())].filter(Boolean);
  if (new Set(cards).size !== cards.length) problems.push(`${sceneId}: two cards have the same text`);
  return problems;
}

const stringify = (graph: Json) => JSON.stringify(graph, null, 2);

/** Same-shape copy so edits never mutate the caller's object. */
const clone = (graph: Json): Json => JSON.parse(JSON.stringify(graph));

/** "Little Monkey" → "little_monkey"; non-Latin names (Tamil) fall back to "character". */
export function slug(name: string, fallback = "character"): string {
  const s = name.toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "").slice(0, 24);
  return s || fallback;
}

function uniqueId(base: string, taken: Set<string>): string {
  if (!taken.has(base)) return base;
  for (let i = 2; ; i++) if (!taken.has(`${base}_${i}`)) return `${base}_${i}`;
}

/** Characters as stored: `playable` only when false, `companion` / `voiceProfile` only when set. */
function storedCharacters(chars: StoryCharacter[]): Json[] {
  return chars.map(({ playable, companion, voiceProfile, popImageUrl, ...rest }) => ({
    ...rest,
    ...(playable ? {} : { playable: false }),
    ...(companion ? { companion: true } : {}),
    ...(voiceProfile.trim() ? { voiceProfile } : {}),
    ...(popImageUrl.trim() ? { popImageUrl } : {}),
  }));
}

/** Tamixa's 2D pictures (storybook style): round badge and the full-body cut-out for her comic pop-up. */
export const TAMIXA_AVATAR_URL = "/api/v1/covers/interactive_images/tamixa/2d/avatar.png";
export const TAMIXA_POP_IMAGE_URL = "/api/v1/covers/interactive_images/tamixa/2d/pop_waving.png";

/**
 * Adds Tamixa, the companion (not playable, no scenes), with her standard 2D pictures. Returns the JSON unchanged
 * when she is already there.
 */
export function addCompanion(raw: string, name = "Tamixa"): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const chars = readCharacters(g);
  if (chars.some((c) => c.companion)) return raw;
  const id = uniqueId("tamixa", new Set(chars.map((c) => c.id)));
  g.characters = storedCharacters([
    ...chars,
    {
      id,
      name,
      about: "",
      imageUrl: TAMIXA_AVATAR_URL,
      startSegmentId: "",
      playable: false,
      companion: true,
      voiceProfile: "",
      popImageUrl: TAMIXA_POP_IMAGE_URL,
    },
  ]);
  return stringify(g);
}

/**
 * Graph-level start: keeps a valid existing start that is not a non-playable character's, else the first playable
 * character's start (played by older apps).
 */
function syncDefaultStart(graph: Json) {
  const segs = segmentsOf(graph);
  const current = str(graph.startSegmentId);
  const nonPlayableStarts = new Set(readCharacters(graph).filter((c) => !c.playable).map((c) => c.startSegmentId));
  if (current && segs[current] && !nonPlayableStarts.has(current)) return;
  graph.startSegmentId = readCharacters(graph).find((c) => c.playable && segs[c.startSegmentId])?.startSegmentId ?? "";
}

export function setSummary(raw: string, summary: string): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  if (summary.trim()) g.summary = summary;
  else delete g.summary;
  return stringify(g);
}

/** Adds a character with one empty starting scene. Returns the new JSON and the character's id. */
export function addCharacter(raw: string, name: string): { json: string; characterId: string } {
  const p = parseGraph(raw);
  if (!p.ok) return { json: raw, characterId: "" };
  const g = clone(p.graph);
  const chars = readCharacters(g);
  const id = uniqueId(slug(name, `character_${chars.length + 1}`), new Set(chars.map((c) => c.id)));
  const sceneId = uniqueId(`${id}_scene_1`, new Set(Object.keys(segmentsOf(g))));
  segmentsOf(g)[sceneId] = { characterId: id, text: "", audioUrl: "", choices: [] };
  g.characters = [...((g.characters as unknown[]) ?? []), { id, name, about: "", imageUrl: "", startSegmentId: sceneId }];
  syncDefaultStart(g);
  return { json: stringify(g), characterId: id };
}

export function updateCharacter(raw: string, characterId: string, patch: Partial<Omit<StoryCharacter, "id">>): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  g.characters = storedCharacters(readCharacters(g).map((c) => (c.id === characterId ? { ...c, ...patch } : c)));
  syncDefaultStart(g);
  return stringify(g);
}

/** Removes the character and all of its scenes (choices of other characters never point at them). */
export function removeCharacter(raw: string, characterId: string): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const segs = segmentsOf(g);
  for (const [id, s] of Object.entries(segs)) if (s?.characterId === characterId) delete segs[id];
  g.characters = storedCharacters(readCharacters(g).filter((c) => c.id !== characterId));
  // Questions this character asked now have no asker.
  for (const s of Object.values(segs)) if (s?.askedBy === characterId) delete s.askedBy;
  if (!str(g.startSegmentId) || !segs[str(g.startSegmentId)]) g.startSegmentId = "";
  syncDefaultStart(g);
  if ((g.characters as unknown[]).length === 0) delete g.characters;
  return stringify(g);
}

/** Adds an empty scene to the character. Returns the new JSON and the scene id. */
export function addScene(raw: string, characterId: string): { json: string; sceneId: string } {
  const p = parseGraph(raw);
  if (!p.ok) return { json: raw, sceneId: "" };
  const g = clone(p.graph);
  const n = readScenes(g, characterId).length + 1;
  const sceneId = uniqueId(`${characterId}_scene_${n}`, new Set(Object.keys(segmentsOf(g))));
  segmentsOf(g)[sceneId] = { characterId, text: "", audioUrl: "", choices: [] };
  return { json: stringify(g), sceneId };
}

/**
 * Updates a scene's narration, question or choices. Unknown fields (imageUrl, …) are kept. Changing the narration
 * clears its audio, since that audio no longer matches what is written.
 */
export function updateScene(
  raw: string,
  sceneId: string,
  patch: Partial<Pick<CharacterScene, "text" | "question" | "choices" | "askedBy">>
): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const seg = segmentsOf(g)[sceneId];
  if (!seg) return raw;
  if (patch.text !== undefined) {
    if (patch.text !== str(seg.text)) seg.audioUrl = "";
    seg.text = patch.text;
  }
  if (patch.question !== undefined) {
    if (patch.question.trim()) seg.question = patch.question;
    else delete seg.question;
  }
  if (patch.choices !== undefined) {
    seg.choices = patch.choices;
    dropUnusedHelpers(g, sceneId);
  }
  if (patch.askedBy !== undefined) {
    if (patch.askedBy) seg.askedBy = patch.askedBy;
    else delete seg.askedBy;
  }
  return stringify(g);
}

/** Creates, updates or (all fields empty) removes a helper segment; changed text clears its old audio. */
function setHelper(g: Json, segmentId: string, characterId: string, kind: string, text: string, imageUrl?: string): boolean {
  const segs = segmentsOf(g);
  if (!text.trim() && !(imageUrl ?? "").trim()) {
    delete segs[segmentId];
    return false;
  }
  const existing = segs[segmentId];
  const textChanged = str(existing?.text) !== text;
  segs[segmentId] = {
    ...(existing ?? {}),
    characterId,
    kind,
    text,
    audioUrl: existing && !textChanged ? str(existing.audioUrl) : "",
    choices: [],
    ...(imageUrl !== undefined ? (imageUrl.trim() ? { imageUrl } : {}) : {}),
  };
  if (imageUrl !== undefined && !imageUrl.trim()) delete segs[segmentId].imageUrl;
  return true;
}

/**
 * The scene's "கற்றுக்கொள்ளலாம்" box: [text] read by the narrator, optional [imageUrl], and [answerPrompt] on the
 * button that opens the answers. Empty text and picture removes the box.
 */
export function setLearn(raw: string, sceneId: string, learn: { text: string; imageUrl: string; answerPrompt: string }): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const scene = segmentsOf(g)[sceneId];
  if (!scene) return raw;
  const helperId = learnSegmentIdFor(sceneId);
  if (setHelper(g, helperId, str(scene.characterId), SEGMENT_KIND_LEARN, learn.text, learn.imageUrl)) {
    scene.learnSegmentId = helperId;
  } else {
    delete scene.learnSegmentId;
  }
  if (learn.answerPrompt.trim()) scene.answerPrompt = learn.answerPrompt;
  else delete scene.answerPrompt;
  return stringify(g);
}

/**
 * The character's spoken reply to one answer of a scene. For a wrong answer this is the "danger scene" (what goes
 * wrong and why), with an optional [imageUrl]. Empty text and picture removes it.
 */
export function setChoiceReply(raw: string, sceneId: string, choiceId: string, text: string, imageUrl?: string): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const scene = segmentsOf(g)[sceneId];
  if (!scene || !Array.isArray(scene.choices)) return raw;
  const helperId = replySegmentIdFor(sceneId, choiceId);
  const exists = setHelper(g, helperId, str(scene.characterId), SEGMENT_KIND_REPLY, text, imageUrl);
  scene.choices = (scene.choices as Json[]).map((c) => {
    if (c?.id !== choiceId) return c;
    const next = { ...c };
    if (exists) next.replySegmentId = helperId;
    else delete next.replySegmentId;
    return next;
  });
  return stringify(g);
}

/**
 * Marks [choiceId] as a right (true) or wrong (false) answer. The first answer marked right turns the scene into a
 * learning question (its other answers become wrong); unmarking the last right answer turns it back into an ordinary
 * story choice.
 */
export function setChoiceCorrect(raw: string, sceneId: string, choiceId: string, correct: boolean): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const scene = segmentsOf(g)[sceneId];
  if (!scene || !Array.isArray(scene.choices)) return raw;
  let choices = (scene.choices as Json[]).map((c) => (c?.id === choiceId ? { ...c, correct } : { ...c }));
  const anyCorrect = choices.some((c) => c.correct === true);
  choices = choices.map((c) => {
    if (!anyCorrect) {
      const rest = { ...c };
      delete rest.correct;
      return rest;
    }
    return typeof c.correct === "boolean" ? c : { ...c, correct: false };
  });
  scene.choices = choices;
  return stringify(g);
}

/** A scene without choices continues by itself with [nextSegmentId] ("" = the scene is an ending). */
export function setSceneNext(raw: string, sceneId: string, nextSegmentId: string): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const scene = segmentsOf(g)[sceneId];
  if (!scene) return raw;
  if (nextSegmentId) scene.nextSegmentId = nextSegmentId;
  else {
    delete scene.nextSegmentId;
    // An ending has no "after this scene" doubt (an activity may still follow the last scene).
    delete scene.doubtSegmentId;
    delete scene.explainSegmentId;
    dropUnusedHelpers(g, sceneId);
  }
  return stringify(g);
}

/**
 * Tamixa's doubt after a scene: [question] is her line (her voice), [explanation] the narrator's answer. Both empty
 * removes the doubt.
 */
export function setDoubt(raw: string, sceneId: string, doubt: { question: string; explanation: string }): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const scene = segmentsOf(g)[sceneId];
  if (!scene) return raw;
  const owner = str(scene.characterId);
  const hasAny = Boolean(doubt.question.trim() || doubt.explanation.trim());
  if (hasAny) {
    // Both parts stay while either is written (the editor shows both boxes); changed text clears its old audio.
    const segs = segmentsOf(g);
    const write = (id: string, kind: string, text: string) => {
      const existing = segs[id];
      const keepAudio = existing && str(existing.text) === text;
      segs[id] = { ...(existing ?? {}), characterId: owner, kind, text, audioUrl: keepAudio ? str(existing.audioUrl) : "", choices: [] };
    };
    write(doubtSegmentIdFor(sceneId), SEGMENT_KIND_DOUBT, doubt.question);
    write(explainSegmentIdFor(sceneId), SEGMENT_KIND_EXPLAIN, doubt.explanation);
    scene.doubtSegmentId = doubtSegmentIdFor(sceneId);
    scene.explainSegmentId = explainSegmentIdFor(sceneId);
  } else {
    delete scene.doubtSegmentId;
    delete scene.explainSegmentId;
  }
  dropUnusedHelpers(g, sceneId);
  return stringify(g);
}

/** Learning question: Tamixa's hint after the second wrong answer. Empty removes it. */
export function setHint(raw: string, sceneId: string, text: string): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const scene = segmentsOf(g)[sceneId];
  if (!scene) return raw;
  if (setHelper(g, hintSegmentIdFor(sceneId), str(scene.characterId), SEGMENT_KIND_HINT, text)) {
    scene.hintSegmentId = hintSegmentIdFor(sceneId);
  } else {
    delete scene.hintSegmentId;
  }
  return stringify(g);
}

/** Message with the stars at the end, e.g. "நீ ஏலியனுக்கு {count} விஷயங்கள் கற்றுக் கொடுத்தாய்!". Empty removes it. */
export function setRewardMessage(raw: string, message: string): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  if (message.trim()) g.reward = { message };
  else delete g.reward;
  return stringify(g);
}

/** Removes helper segments of [sceneId] that nothing points at any more (e.g. the reply of a deleted answer). */
function dropUnusedHelpers(g: Json, sceneId: string) {
  const segs = segmentsOf(g);
  const scene = segs[sceneId];
  const used = new Set<string>();
  if (scene) {
    for (const key of ["learnSegmentId", "doubtSegmentId", "explainSegmentId", "hintSegmentId", "activitySegmentId"]) {
      if (str(scene[key])) used.add(str(scene[key]));
    }
    // The activity's praise / retry / closing lines hang off the activity segment, not the scene.
    const activity = segs[str(scene.activitySegmentId)]?.activity as Json | undefined;
    for (const key of ["doneSegmentId", "retrySegmentId", "completionSegmentId"]) {
      if (activity && str(activity[key])) used.add(str(activity[key]));
    }
    for (const c of (Array.isArray(scene.choices) ? scene.choices : []) as Json[]) if (str(c?.replySegmentId)) used.add(str(c.replySegmentId));
  }
  for (const id of Object.keys(segs)) {
    if (id.startsWith(`${sceneId}__`) && segs[id]?.kind && !used.has(id)) delete segs[id];
  }
}

/** Removes a scene and every choice that led to it; a character starting there moves to its next scene. */
export function removeScene(raw: string, sceneId: string): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const segs = segmentsOf(g);
  const characterId = str(segs[sceneId]?.characterId);
  delete segs[sceneId];
  dropUnusedHelpers(g, sceneId);
  for (const s of Object.values(segs)) {
    if (Array.isArray(s?.choices)) s.choices = (s.choices as Json[]).filter((c) => c?.nextSegmentId !== sceneId);
    if (s?.nextSegmentId === sceneId) delete s.nextSegmentId;
  }
  const remaining = readScenes(g, characterId);
  g.characters = storedCharacters(
    readCharacters(g).map((c) => (c.startSegmentId === sceneId ? { ...c, startSegmentId: remaining[0]?.id ?? "" } : c))
  );
  if (str(g.startSegmentId) === sceneId) g.startSegmentId = "";
  syncDefaultStart(g);
  return stringify(g);
}

/** Next free choice id in a scene ("c1", "c2", …). */
export function nextChoiceId(choices: SceneChoice[]): string {
  const taken = new Set(choices.map((c) => c.id));
  for (let i = 1; ; i++) if (!taken.has(`c${i}`)) return `c${i}`;
}

/**
 * Problems in one character's story that would break or dead-end it in the app. Empty when it is ready.
 * (Missing audio is reported by the segment audio checks, not here.)
 */
export function characterProblems(graph: Json, character: StoryCharacter): string[] {
  const problems: string[] = [];
  const name = character.name.trim() || character.id;
  if (!character.name.trim()) problems.push("Character needs a name");
  // A character the child only talks to has no story of its own to check.
  if (!character.playable) return problems;
  const scenes = readScenes(graph, character.id);
  const byId = new Map(scenes.map((s) => [s.id, s]));
  if (!byId.has(character.startSegmentId)) {
    problems.push(`${name}: choose a starting scene`);
    return problems;
  }
  for (const s of scenes) {
    if (!s.text.trim()) problems.push(`${s.id}: narration is empty`);
    const learning = isLearningQuestion(s);
    s.choices.forEach((c, i) => {
      if (!c.label.trim()) problems.push(`${s.id}: choice ${i + 1} needs a label`);
      // A wrong answer of a learning question asks the question again, so it needs no next scene.
      const needsNext = !learning || c.correct === true;
      if (!c.nextSegmentId) {
        if (needsNext) problems.push(`${s.id}: choice ${i + 1} must lead to a scene`);
      } else if (!byId.has(c.nextSegmentId)) {
        problems.push(`${s.id}: choice ${i + 1} leads to a scene that doesn't exist`);
      }
      if (learning && !c.replySegmentId) problems.push(`${s.id}: write the character's reply to answer ${i + 1}`);
    });
    if (s.choices.length > 0 && !s.question.trim()) problems.push(`${s.id}: add the question the child answers`);
    if (s.choices.length === 1) problems.push(`${s.id}: a question needs at least 2 choices`);
    if (learning && s.choices.filter((c) => c.correct === true).length > 1) {
      problems.push(`${s.id}: mark only one answer as correct`);
    }
    if (s.choices.length === 0 && s.nextSegmentId && !byId.has(s.nextSegmentId)) {
      problems.push(`${s.id}: the next scene doesn't exist`);
    }
    if (s.doubtSegmentId) {
      const doubt = readHelper(graph, s.doubtSegmentId).text.trim();
      const explain = readHelper(graph, s.explainSegmentId).text.trim();
      if (!doubt) problems.push(`${s.id}: write Tamixa's doubt`);
      if (!explain) problems.push(`${s.id}: write the narrator's explanation of Tamixa's doubt`);
      if (!readCompanion(graph)) problems.push(`${s.id}: add Tamixa (companion) so she can ask her doubt`);
    }
    const activity = s.activitySegmentId ? readStoryActivity(graph, s.id) : undefined;
    if (activity) {
      problems.push(...storyActivityProblems(s.id, activity));
      if (!readCompanion(graph)) problems.push(`${s.id}: add Tamixa (companion) so she can introduce the activity`);
    }
  }
  /** Scenes that can follow [s]: its answers, or (no answers) the scene that follows by itself. */
  const successors = (s: CharacterScene): string[] =>
    s.choices.length > 0 ? s.choices.map((c) => c.nextSegmentId).filter(Boolean) : s.nextSegmentId ? [s.nextSegmentId] : [];
  const isEnding = (s: CharacterScene) => s.choices.length === 0 && !s.nextSegmentId;
  // Reachability from the start, and every reachable path must be able to reach an ending.
  const reachable = new Set<string>();
  const stack = [character.startSegmentId];
  while (stack.length) {
    const id = stack.pop()!;
    if (reachable.has(id) || !byId.has(id)) continue;
    reachable.add(id);
    successors(byId.get(id)!).forEach((n) => stack.push(n));
  }
  for (const s of scenes) if (!reachable.has(s.id)) problems.push(`${s.id}: no choice leads to this scene`);
  if (![...reachable].some((id) => isEnding(byId.get(id)!))) {
    problems.push(`${name}: the story needs at least one ending (a scene with no choices)`);
  } else {
    const canEnd = new Set([...reachable].filter((id) => isEnding(byId.get(id)!)));
    let changed = true;
    while (changed) {
      changed = false;
      for (const id of reachable) {
        if (canEnd.has(id)) continue;
        if (successors(byId.get(id)!).some((n) => canEnd.has(n))) {
          canEnd.add(id);
          changed = true;
        }
      }
    }
    for (const id of reachable) if (!canEnd.has(id)) problems.push(`${id}: this path never reaches an ending (loop)`);
  }
  return problems;
}

/** Ids of every story scene with narration (no explanation / reply / Tamixa helper segments): picture-book pictures. */
export function storySceneIds(raw: string | null | undefined): string[] {
  const p = parseGraph(raw);
  if (!p.ok) return [];
  return Object.entries(segmentsOf(p.graph))
    .filter(([, s]) => s && typeof s === "object" && !s.kind && str(s.text).trim())
    .map(([id]) => id);
}

/**
 * Admin switch for the point-of-view features (Characters editor, Tamixa, learning questions, scene pictures).
 * Keep in step with the app's switches (mobile `InteractiveFeatures`).
 */
export const CHARACTER_FEATURES_ENABLED = true;

// ---------------------------------------------------------------------------------------------------------------
// Story activities (any game type): the generic editor's view of the activity after a scene.

/** One activity as Admin edits it: its game type and settings, Tamixa's lines, and how strict it is. */
export type StoryActivityEdit = {
  type: string;
  title: string;
  /** Shown above the game; "" = the game's default instruction. */
  instructions: string;
  /** Start button after Tamixa's introduction; "" = default. */
  startLabel: string;
  required: boolean;
  /** Wrong tries before an optional activity can be skipped (0 = never). */
  maxTries: number;
  imageUrl: string;
  showTamixa: boolean;
  /** Settings of the game type (see activity-registry.ts); unused by fill_form. */
  config: Record<string, unknown>;
  /** Tamixa's lines (her voice): introduction, praise, encouragement after a wrong try, optional closing line. */
  intro: string;
  success: string;
  retry: string;
  completion: string;
  /** fill_form only: its boxes and wrong cards. */
  form: { title: string; fields: TeachField[]; distractors: string[] };
};

export function emptyStoryActivity(type: string): StoryActivityEdit {
  return {
    type,
    title: "",
    instructions: "",
    startLabel: "",
    required: true,
    maxTries: 0,
    imageUrl: "",
    showTamixa: true,
    config: activityType(type)?.defaultConfig() ?? {},
    intro: "",
    success: "",
    retry: "",
    completion: "",
    form: { title: "", fields: type === "fill_form" ? [{ id: "f1", label: "", answer: "", hint: "" }] : [], distractors: [] },
  };
}

/** Changes the game type: Tamixa's lines and strictness stay, the settings start from the new type's defaults. */
export function changeActivityType(a: StoryActivityEdit, type: string): StoryActivityEdit {
  if (a.type === type) return a;
  const fresh = emptyStoryActivity(type);
  return { ...a, type, config: fresh.config, form: type === "fill_form" && a.form.fields.length === 0 ? fresh.form : a.form };
}

/** The activity after [sceneId] in the generic shape; undefined when the scene has none. */
export function readStoryActivity(graph: Json, sceneId: string): StoryActivityEdit | undefined {
  const segs = segmentsOf(graph);
  const seg = segs[str(segs[sceneId]?.activitySegmentId)];
  if (!seg) return undefined;
  const a = (seg.activity && typeof seg.activity === "object" ? seg.activity : {}) as Json;
  const type = str(a.type) || "fill_form";
  const form = readActivity(graph, sceneId);
  return {
    type,
    title: str(a.title),
    instructions: str(a.instructions),
    startLabel: str(a.startLabel),
    required: a.required !== false,
    maxTries: typeof a.maxTries === "number" ? a.maxTries : 0,
    imageUrl: str(a.imageUrl),
    showTamixa: a.showTamixa !== false,
    config: a.config && typeof a.config === "object" && !Array.isArray(a.config) ? (a.config as Record<string, unknown>) : {},
    intro: str(seg.text),
    success: readHelper(graph, str(a.doneSegmentId)).text,
    retry: readHelper(graph, str(a.retrySegmentId)).text,
    completion: readHelper(graph, str(a.completionSegmentId)).text,
    form: { title: form?.title ?? "", fields: form?.fields ?? [], distractors: form?.distractors ?? [] },
  };
}

/**
 * Writes the activity after a scene (null removes it). Tamixa's lines become helper segments in her voice; changed
 * text clears that line's old audio. fill_form keeps its boxes and cards as before; other types store `config`.
 */
export function setStoryActivity(raw: string, sceneId: string, a: StoryActivityEdit | null): string {
  if (!a) return setActivity(raw, sceneId, null);
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const segs = segmentsOf(g);
  const scene = segs[sceneId];
  if (!scene) return raw;
  const owner = str(scene.characterId);
  const helper = (id: string, kind: string, text: string) => (setHelper(g, id, owner, kind, text) ? id : undefined);
  const done = helper(praiseSegmentIdFor(sceneId), SEGMENT_KIND_PRAISE, a.success);
  const retry = helper(retrySegmentIdFor(sceneId), SEGMENT_KIND_RETRY, a.retry);
  const completion = helper(completionSegmentIdFor(sceneId), SEGMENT_KIND_COMPLETION, a.completion);
  const activityId = activitySegmentIdFor(sceneId);
  const existing = segs[activityId];
  const keepAudio = existing && str(existing.text) === a.intro;
  const isForm = a.type === "fill_form";
  const distractors = a.form.distractors.filter((d) => d.trim());
  segs[activityId] = {
    ...(existing ?? {}),
    characterId: owner,
    kind: SEGMENT_KIND_ACTIVITY,
    text: a.intro,
    audioUrl: keepAudio ? str(existing.audioUrl) : "",
    choices: [],
    activity: {
      type: a.type,
      title: isForm ? a.form.title || a.title : a.title,
      ...(a.instructions.trim() ? { instructions: a.instructions } : {}),
      ...(a.startLabel.trim() ? { startLabel: a.startLabel } : {}),
      ...(a.required ? {} : { required: false }),
      ...(a.maxTries > 0 ? { maxTries: Math.floor(a.maxTries) } : {}),
      ...(a.imageUrl.trim() ? { imageUrl: a.imageUrl.trim() } : {}),
      ...(a.showTamixa ? {} : { showTamixa: false }),
      ...(isForm
        ? {
            fields: a.form.fields.map((f) => ({ id: f.id, label: f.label, answer: `card_${f.id}`, ...(f.hint.trim() ? { hint: f.hint } : {}) })),
            cards: [
              ...a.form.fields.map((f) => ({ id: `card_${f.id}`, label: f.answer })),
              ...distractors.map((label, i) => ({ id: `wrong_${i + 1}`, label })),
            ],
          }
        : { config: a.config }),
      ...(done ? { doneSegmentId: done } : {}),
      ...(retry ? { retrySegmentId: retry } : {}),
      ...(completion ? { completionSegmentId: completion } : {}),
    },
  };
  scene.activitySegmentId = activityId;
  dropUnusedHelpers(g, sceneId);
  return stringify(g);
}

/** Problems that would make the app skip the activity or confuse the child. Empty when it is ready. */
export function storyActivityProblems(sceneId: string, a: StoryActivityEdit): string[] {
  const def = activityType(a.type);
  if (!def) return [`${sceneId}: unknown activity type "${a.type}"`];
  const out: string[] = [];
  if (!a.intro.trim()) out.push(`${sceneId}: write Tamixa's introduction of the activity`);
  if (a.type === "fill_form") {
    out.push(...activityProblems(sceneId, { handoff: a.intro, title: a.form.title, fields: a.form.fields, distractors: a.form.distractors, praise: a.success }).filter((p) => !p.includes("can you teach")));
  } else {
    out.push(...def.validate(a.config, a.imageUrl).map((p) => `${sceneId}: ${p}`));
  }
  if (!a.required && a.maxTries < 0) out.push(`${sceneId}: tries before skip can't be negative`);
  return out;
}
