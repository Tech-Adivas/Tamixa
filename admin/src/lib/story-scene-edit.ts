/**
 * Simple scene edits for stories that just play scene after scene with activities in between (கதையோடு விளையாடு,
 * admin "Story & activities", 2026-12-01). Each function takes and returns the graph JSON string. Scenes keep their
 * owner (characterId) and every link into them (nextSegmentId, choices, startSegmentId) is kept correct, so the app
 * plays the story through in order.
 */

type Json = Record<string, unknown>;

function parse(raw: string): Json | null {
  try {
    const g = JSON.parse(raw);
    return g && typeof g === "object" && !Array.isArray(g) ? (g as Json) : null;
  } catch {
    return null;
  }
}

const str = (v: unknown) => (typeof v === "string" ? v : "");
const segs = (g: Json) => ((g.segments ??= {}) as Record<string, Json>);

/** Scene ids in playing order: from the start, following nextSegmentId; scenes not on that path come after. */
export function scenesInOrder(raw: string): string[] {
  const g = parse(raw);
  if (!g) return [];
  const s = segs(g);
  const isScene = (id: string) => !!s[id] && typeof s[id] === "object" && !s[id].kind && !!str(s[id].text).trim();
  const starts = [
    str(g.startSegmentId),
    ...(Array.isArray(g.characters) ? (g.characters as Json[]).map((c) => str(c?.startSegmentId)) : []),
  ].filter(Boolean);
  const out: string[] = [];
  for (const start of starts) {
    let cur = start;
    while (cur && s[cur] && !out.includes(cur)) {
      if (isScene(cur)) out.push(cur);
      cur = str(s[cur].nextSegmentId);
    }
  }
  for (const id of Object.keys(s)) if (isScene(id) && !out.includes(id)) out.push(id);
  return out;
}

/** New narration for a scene. Changed text drops the old recording so it is recorded again. */
export function setSceneText(raw: string, id: string, text: string): string {
  const g = parse(raw);
  const seg = g ? segs(g)[id] : undefined;
  if (!g || !seg || str(seg.text) === text) return raw;
  seg.text = text;
  delete seg.audioUrl;
  return JSON.stringify(g);
}

/** Adds an empty scene right after [afterId]; it takes over what came next (or the ending). Returns the new id too. */
export function addSceneAfter(raw: string, afterId: string, text = ""): { json: string; id: string } {
  const g = parse(raw);
  const s = g ? segs(g) : {};
  const after = s[afterId];
  if (!g || !after) return { json: raw, id: "" };
  const base = afterId.replace(/_?\d+$/, "") || "scene";
  let n = 1;
  let id = `${base}_${n}`;
  while (s[id]) id = `${base}_${++n}`;
  const seg: Json = { text, choices: [] };
  if (str(after.characterId)) seg.characterId = after.characterId;
  if (str(after.nextSegmentId)) seg.nextSegmentId = after.nextSegmentId;
  if (after.ending !== undefined) {
    seg.ending = after.ending;
    delete after.ending;
  }
  after.nextSegmentId = id;
  // Keep the new scene right after its predecessor in the JSON too (editors list scenes in key order).
  const ordered: Record<string, Json> = {};
  for (const [k, v] of Object.entries(s)) {
    ordered[k] = v;
    if (k === afterId) ordered[id] = seg;
  }
  g.segments = ordered;
  return { json: JSON.stringify(g), id };
}

/**
 * Deletes a scene: everything that led to it now leads to what came after it (or gets its ending); its activity and
 * Tamixa's helper lines (`<id>__…`) go with it. The last remaining scene can't be deleted.
 */
export function deleteScene(raw: string, id: string): string {
  const g = parse(raw);
  const s = g ? segs(g) : {};
  const seg = s[id];
  if (!g || !seg || scenesInOrder(raw).length <= 1) return raw;
  const next = str(seg.nextSegmentId);
  const ending = seg.ending;
  for (const other of Object.values(s)) {
    if (!other || typeof other !== "object") continue;
    if (str(other.nextSegmentId) === id) {
      if (next) other.nextSegmentId = next;
      else {
        delete other.nextSegmentId;
        if (ending !== undefined) other.ending = ending;
      }
    }
    if (Array.isArray(other.choices)) {
      for (const c of other.choices as Json[]) if (c && str(c.nextSegmentId) === id && next) c.nextSegmentId = next;
    }
  }
  if (str(g.startSegmentId) === id && next) g.startSegmentId = next;
  if (Array.isArray(g.characters)) {
    for (const c of g.characters as Json[]) if (c && str(c.startSegmentId) === id && next) c.startSegmentId = next;
  }
  const activityId = str(seg.activitySegmentId);
  delete s[id];
  if (activityId) delete s[activityId];
  for (const k of Object.keys(s)) if (k.startsWith(`${id}__`)) delete s[k];
  return JSON.stringify(g);
}
