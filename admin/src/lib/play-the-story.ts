/**
 * "Play the story" (format "play_the_story", docs/specs/play-the-story.md): the extra fields on top of the
 * point-of-view graph that interactive-characters.ts edits.
 *
 *   graph:      facts[{id,label}], moments[{id,title}], endings[{id,title}]
 *   character:  appearance (English, for pictures), transformText, imageUrl (portrait), poses.thinking
 *   scene:      thought (decision bubble), moment, ending, branches[{when:{fact:bool}, nextSegmentId}]
 *   choice:     imageUrl (option card), sets{fact:bool}, requires{fact:bool}
 *
 * All functions are pure: graph JSON text in, new graph JSON text out. Unknown fields are always kept.
 */

type Json = Record<string, unknown>;

export type NamedItem = { id: string; label: string };
export type FactValue = true | false | undefined;

const str = (v: unknown): string => (typeof v === "string" ? v : "");
const isObj = (v: unknown): v is Json => v !== null && typeof v === "object" && !Array.isArray(v);

function parse(raw: string): Json | null {
  try {
    const v = JSON.parse(raw || "{}");
    return isObj(v) ? v : null;
  } catch {
    return null;
  }
}

const out = (g: Json) => JSON.stringify(g, null, 2);

function edit(raw: string, change: (g: Json) => void): string {
  const g = parse(raw);
  if (!g) return raw;
  change(g);
  return out(g);
}

function segments(g: Json): Record<string, Json> {
  if (!isObj(g.segments)) g.segments = {};
  return g.segments as Record<string, Json>;
}

function characters(g: Json): Json[] {
  return Array.isArray(g.characters) ? (g.characters.filter(isObj) as Json[]) : [];
}

/** True when the graph is a "Play the story" story (format play_the_story). */
export function isPlayTheStoryGraph(raw: string | null | undefined): boolean {
  const g = parse(raw ?? "");
  return !!g && str(g.format).trim() === "play_the_story";
}

// ── Lists: facts, moments, endings ──────────────────────────────────────────────────────────────────────────────

export type ListKey = "facts" | "moments" | "endings";
const labelKey = (k: ListKey) => (k === "facts" ? "label" : "title");

export function readList(raw: string, key: ListKey): NamedItem[] {
  const g = parse(raw);
  const list = g && Array.isArray(g[key]) ? (g[key] as unknown[]) : [];
  return list.filter(isObj).map((x) => ({ id: str(x.id), label: str(x[labelKey(key)]) }));
}

export function slugId(text: string, taken: Set<string>, fallback: string): string {
  const base =
    text
      .toLowerCase()
      .normalize("NFKD")
      .replace(/[^a-z0-9]+/g, "_")
      .replace(/^_+|_+$/g, "")
      .slice(0, 40) || fallback;
  let id = base;
  for (let i = 2; taken.has(id); i++) id = `${base}_${i}`;
  return id;
}

export function addListItem(raw: string, key: ListKey, label: string): string {
  return edit(raw, (g) => {
    const list = Array.isArray(g[key]) ? (g[key] as unknown[]).filter(isObj) : [];
    const id = slugId(label, new Set(list.map((x) => str(x.id))), key.slice(0, -1));
    g[key] = [...list, { id, [labelKey(key)]: label }];
  });
}

export function renameListItem(raw: string, key: ListKey, id: string, label: string): string {
  return edit(raw, (g) => {
    const list = Array.isArray(g[key]) ? (g[key] as unknown[]).filter(isObj) : [];
    g[key] = list.map((x) => (str(x.id) === id ? { ...x, [labelKey(key)]: label } : x));
  });
}

/** Removes the item and every use of it (fact sets / requires / branch conditions, scene moment / ending). */
export function removeListItem(raw: string, key: ListKey, id: string): string {
  return edit(raw, (g) => {
    const list = Array.isArray(g[key]) ? (g[key] as unknown[]).filter(isObj) : [];
    g[key] = list.filter((x) => str(x.id) !== id);
    for (const s of Object.values(segments(g))) {
      if (!isObj(s)) continue;
      if (key === "moments" && s.moment === id) delete s.moment;
      if (key === "endings" && s.ending === id) delete s.ending;
      if (key === "facts") {
        for (const c of Array.isArray(s.choices) ? s.choices.filter(isObj) : []) {
          for (const k of ["sets", "requires"] as const) {
            if (isObj(c[k])) {
              delete (c[k] as Json)[id];
              if (Object.keys(c[k] as Json).length === 0) delete c[k];
            }
          }
        }
        if (Array.isArray(s.branches)) {
          s.branches = (s.branches as unknown[]).filter((b) => !(isObj(b) && isObj(b.when) && id in (b.when as Json)));
          if ((s.branches as unknown[]).length === 0) delete s.branches;
        }
      }
    }
  });
}

// ── Characters ──────────────────────────────────────────────────────────────────────────────────────────────────

export type PlayCharacter = {
  id: string;
  name: string;
  about: string;
  appearance: string;
  transformText: string;
  imageUrl: string;
  thinkingUrl: string;
};

export function readPlayCharacters(raw: string): PlayCharacter[] {
  const g = parse(raw);
  if (!g) return [];
  return characters(g)
    .filter((c) => c.companion !== true && c.playable !== false)
    .map((c) => ({
      id: str(c.id),
      name: str(c.name),
      about: str(c.about),
      appearance: str(c.appearance),
      transformText: str(c.transformText),
      imageUrl: str(c.imageUrl),
      thinkingUrl: isObj(c.poses) ? str((c.poses as Json).thinking) : "",
    }));
}

export function setCharacterField(raw: string, characterId: string, field: "appearance" | "transformText", value: string): string {
  return edit(raw, (g) => {
    for (const c of characters(g)) {
      if (str(c.id) !== characterId) continue;
      if (value.trim()) c[field] = value;
      else delete c[field];
    }
  });
}

// ── Scenes and choices ──────────────────────────────────────────────────────────────────────────────────────────

export type PlayChoice = {
  id: string;
  label: string;
  nextSegmentId: string;
  imageUrl: string;
  sets: Record<string, boolean>;
  requires: Record<string, boolean>;
};

export type PlayScene = {
  id: string;
  characterId: string;
  text: string;
  thought: string;
  question: string;
  moment: string;
  ending: string;
  nextSegmentId: string;
  imageUrl: string;
  audioUrl: string;
  choices: PlayChoice[];
};

const boolRecord = (v: unknown): Record<string, boolean> =>
  isObj(v) ? Object.fromEntries(Object.entries(v).filter(([, b]) => typeof b === "boolean")) as Record<string, boolean> : {};

/** The story scenes (not helper segments) of [characterId], in JSON order. */
export function readPlayScenes(raw: string, characterId: string): PlayScene[] {
  const g = parse(raw);
  if (!g) return [];
  return Object.entries(segments(g))
    .filter(([, s]) => isObj(s) && s.characterId === characterId && !s.kind)
    .map(([id, s]) => ({
      id,
      characterId,
      text: str(s.text),
      thought: str(s.thought),
      question: str(s.question),
      moment: str(s.moment),
      ending: str(s.ending),
      nextSegmentId: str(s.nextSegmentId),
      imageUrl: str(s.imageUrl),
      audioUrl: str(s.audioUrl),
      choices: (Array.isArray(s.choices) ? s.choices.filter(isObj) : []).map((c) => ({
        id: str(c.id),
        label: str(c.label),
        nextSegmentId: str(c.nextSegmentId),
        imageUrl: str(c.imageUrl),
        sets: boolRecord(c.sets),
        requires: boolRecord(c.requires),
      })),
    }));
}

export function setSceneField(raw: string, sceneId: string, field: "thought" | "moment" | "ending", value: string): string {
  return edit(raw, (g) => {
    const s = segments(g)[sceneId];
    if (!isObj(s)) return;
    if (value.trim()) s[field] = value;
    else delete s[field];
  });
}

/** Sets (true / false) or clears (undefined) a fact in a choice's `sets` or `requires`. */
export function setChoiceFact(
  raw: string,
  sceneId: string,
  choiceId: string,
  kind: "sets" | "requires",
  factId: string,
  value: FactValue
): string {
  return edit(raw, (g) => {
    const s = segments(g)[sceneId];
    const c = isObj(s) && Array.isArray(s.choices) ? (s.choices.filter(isObj) as Json[]).find((x) => str(x.id) === choiceId) : undefined;
    if (!c) return;
    const rec = isObj(c[kind]) ? (c[kind] as Json) : {};
    if (value === undefined) delete rec[factId];
    else rec[factId] = value;
    if (Object.keys(rec).length) c[kind] = rec;
    else delete c[kind];
  });
}

// ── Pictures: merge what the backend generated into the editor's (maybe unsaved) graph ───────────────────────────

/**
 * The backend saves generated pictures to the stored story and returns that graph. The editor may have unsaved
 * changes, so only the picture fields are copied over: character imageUrl / poses, scene imageUrl and choice
 * imageUrl / area (by id).
 */
export function mergeGeneratedPictures(localRaw: string, generatedRaw: string): string {
  const local = parse(localRaw);
  const gen = parse(generatedRaw);
  if (!local || !gen) return localRaw;
  const genChars = new Map(characters(gen).map((c) => [str(c.id), c]));
  for (const c of characters(local)) {
    const from = genChars.get(str(c.id));
    if (!from) continue;
    if (str(from.imageUrl)) c.imageUrl = from.imageUrl;
    if (isObj(from.poses)) c.poses = { ...(isObj(c.poses) ? c.poses : {}), ...(from.poses as Json) };
  }
  const genSegs = segments(gen);
  for (const [id, s] of Object.entries(segments(local))) {
    const from = genSegs[id];
    if (!isObj(s) || !isObj(from)) continue;
    if (str(from.imageUrl)) s.imageUrl = from.imageUrl;
    const fromChoices = new Map((Array.isArray(from.choices) ? from.choices.filter(isObj) : []).map((c) => [str(c.id), c as Json]));
    for (const c of Array.isArray(s.choices) ? (s.choices.filter(isObj) as Json[]) : []) {
      const fc = fromChoices.get(str(c.id));
      if (!fc) continue;
      if (str(fc.imageUrl)) c.imageUrl = fc.imageUrl;
      if (isObj(fc.area)) c.area = fc.area;
    }
  }
  return out(local);
}

// ── Checks ──────────────────────────────────────────────────────────────────────────────────────────────────────

/** What still needs work before the story plays well (empty = ready). */
export function playTheStoryProblems(raw: string): string[] {
  const g = parse(raw);
  if (!g) return ["The graph JSON is not valid."];
  const problems: string[] = [];
  const chars = readPlayCharacters(raw);
  if (chars.length < 2) problems.push("Add at least 2 characters to play as.");
  const facts = new Set(readList(raw, "facts").map((f) => f.id));
  const endings = new Set(readList(raw, "endings").map((e) => e.id));
  const segs = segments(g);
  const momentOwners = new Map<string, Set<string>>();
  let factSet = false;
  for (const c of chars) {
    if (!c.appearance.trim()) problems.push(`${c.name || c.id}: describe how they look (Appearance), so every picture draws them the same.`);
    if (!c.imageUrl) problems.push(`${c.name || c.id}: no portrait yet (Generate portraits).`);
    if (!c.thinkingUrl) problems.push(`${c.name || c.id}: no thinking picture yet (Generate thinking poses).`);
    for (const s of readPlayScenes(raw, c.id)) {
      if (s.moment) momentOwners.set(s.moment, new Set([...(momentOwners.get(s.moment) ?? []), c.id]));
      if (s.choices.length) {
        if (s.choices.length < 2) problems.push(`${s.id}: a decision needs 2 options.`);
        if (!s.thought.trim() && !s.question.trim()) problems.push(`${s.id}: write the thought bubble (what ${c.name} wonders).`);
        for (const ch of s.choices) {
          if (!ch.label.trim()) problems.push(`${s.id}: an option has no text.`);
          if (!ch.imageUrl) problems.push(`${s.id}: option "${ch.label || ch.id}" has no picture (Generate option pictures).`);
          if (!segs[ch.nextSegmentId]) problems.push(`${s.id}: option "${ch.label || ch.id}" leads nowhere.`);
          for (const f of [...Object.keys(ch.sets), ...Object.keys(ch.requires)]) {
            if (!facts.has(f)) problems.push(`${s.id}: uses fact "${f}" that is not in the Facts list.`);
          }
          if (Object.keys(ch.sets).length) factSet = true;
        }
      } else if (!s.nextSegmentId && s.ending && !endings.has(s.ending)) {
        problems.push(`${s.id}: ending "${s.ending}" is not in the Endings list.`);
      }
      if (!s.audioUrl) problems.push(`${s.id}: no narration audio yet.`);
    }
  }
  if (chars.length >= 2 && ![...momentOwners.values()].some((o) => o.size >= 2)) {
    problems.push("No shared moment yet: mark the same event in 2 characters' scenes (Rashomon).");
  }
  if (chars.length >= 2 && !factSet) problems.push("No choice is remembered yet: add a fact to an option's \"Remembers\".");
  return problems;
}
