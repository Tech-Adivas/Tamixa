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

export type StoryCharacter = {
  id: string;
  name: string;
  about: string;
  imageUrl: string;
  startSegmentId: string;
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
};

/** Helper segments (explanation / reply) that are not story scenes. */
export const SEGMENT_KIND_LEARN = "learn";
export const SEGMENT_KIND_REPLY = "reply";

export const learnSegmentIdFor = (sceneId: string) => `${sceneId}__learn`;
export const replySegmentIdFor = (sceneId: string, choiceId: string) => `${sceneId}__reply_${choiceId}`;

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
      id: str(c.id),
      name: str(c.name),
      about: str(c.about),
      imageUrl: str(c.imageUrl),
      startSegmentId: str(c.startSegmentId),
    }));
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
      ...(str(s.learnSegmentId) ? { learnSegmentId: str(s.learnSegmentId) } : {}),
      choices: (Array.isArray(s.choices) ? s.choices : [])
        .filter((c): c is Json => c !== null && typeof c === "object")
        .map((c) => ({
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

export function readRewardMessage(graph: Json): string {
  const r = graph.reward;
  return r && typeof r === "object" && !Array.isArray(r) ? str((r as Json).message) : "";
}

/** True when any scene of the story is a learning question (then the stars / reward message apply). */
export function hasLearningQuestions(graph: Json): boolean {
  return Object.values(segmentsOf(graph)).some(
    (s) => s && !s.kind && Array.isArray(s.choices) && (s.choices as Json[]).some((c) => c?.correct === true)
  );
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

/** Graph-level start: keeps a valid existing start, else the first character's start (played by older apps). */
function syncDefaultStart(graph: Json) {
  const segs = segmentsOf(graph);
  const current = str(graph.startSegmentId);
  if (current && segs[current]) return;
  graph.startSegmentId = readCharacters(graph).find((c) => segs[c.startSegmentId])?.startSegmentId ?? "";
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
  g.characters = readCharacters(g).map((c) => (c.id === characterId ? { ...c, ...patch } : c));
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
  g.characters = readCharacters(g).filter((c) => c.id !== characterId);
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
  patch: Partial<Pick<CharacterScene, "text" | "question" | "choices">>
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

/** The character's spoken reply to one answer of a scene. Empty text removes it. */
export function setChoiceReply(raw: string, sceneId: string, choiceId: string, text: string): string {
  const p = parseGraph(raw);
  if (!p.ok) return raw;
  const g = clone(p.graph);
  const scene = segmentsOf(g)[sceneId];
  if (!scene || !Array.isArray(scene.choices)) return raw;
  const helperId = replySegmentIdFor(sceneId, choiceId);
  const exists = setHelper(g, helperId, str(scene.characterId), SEGMENT_KIND_REPLY, text);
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
      const { correct: _drop, ...rest } = c;
      return rest;
    }
    return typeof c.correct === "boolean" ? c : { ...c, correct: false };
  });
  scene.choices = choices;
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
    if (str(scene.learnSegmentId)) used.add(str(scene.learnSegmentId));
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
  }
  const remaining = readScenes(g, characterId);
  g.characters = readCharacters(g).map((c) =>
    c.startSegmentId === sceneId ? { ...c, startSegmentId: remaining[0]?.id ?? "" } : c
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
  }
  // Reachability from the start, and every reachable path must be able to reach an ending.
  const reachable = new Set<string>();
  const stack = [character.startSegmentId];
  while (stack.length) {
    const id = stack.pop()!;
    if (reachable.has(id) || !byId.has(id)) continue;
    reachable.add(id);
    byId.get(id)!.choices.forEach((c) => c.nextSegmentId && stack.push(c.nextSegmentId));
  }
  for (const s of scenes) if (!reachable.has(s.id)) problems.push(`${s.id}: no choice leads to this scene`);
  if (![...reachable].some((id) => byId.get(id)!.choices.length === 0)) {
    problems.push(`${name}: the story needs at least one ending (a scene with no choices)`);
  } else {
    const canEnd = new Set([...reachable].filter((id) => byId.get(id)!.choices.length === 0));
    let changed = true;
    while (changed) {
      changed = false;
      for (const id of reachable) {
        if (canEnd.has(id)) continue;
        if (byId.get(id)!.choices.some((c) => canEnd.has(c.nextSegmentId))) {
          canEnd.add(id);
          changed = true;
        }
      }
    }
    for (const id of reachable) if (!canEnd.has(id)) problems.push(`${id}: this path never reaches an ending (loop)`);
  }
  return problems;
}
