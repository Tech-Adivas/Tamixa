/**
 * "Play the Story" stories for Kadhaikalam, as in the Android app (mobile ui/StoryListenerUi.kt,
 * ui/edu/play/PlayTheStory.kt and docs/specs/play-the-story.md):
 * - a library story whose interactive graph has format "play_the_story";
 * - storyStyle "rashomon" → எதிர் புதிர் (one event told by several people, no choices);
 * - storyStyle "kathai_kelu" → கதை கேளு (one continuous tale, scene after scene, no choices);
 * - no style (not "rashomon" / "kathai_kelu" / "thiraiyattam") → சொல்லியடி (decision stories: the listener chooses);
 * - format "learn_with_tamixa" → கதையோடு விளையாடு (hands-on stories: after a scene, Tamixa hands over a task —
 *   fill a form, find a place on a map, sort things … — see LearnStoryPlayer and LearnActivity).
 *
 * Where they come from: the live library API (GET /stories/library) when the visitor is signed in and the backend
 * answers; otherwise the backup built into the site (public/kadhaikalam/play-stories-backup.json, made from
 * backups/tamixa-stories-2026-11-27.json, backups/kadhaiyodu-vilaiyadu-2026-11-27.json and the team's
 * shared-stories/tamixa-published-stories.json of 2026-11-30), so the pages always
 * have stories.
 *
 * The rules are pure functions (as in the app), shared by the player and the tests. Facts are remembered while
 * playing; a fact never set counts as false.
 */
import { useEffect, useState } from "react";
import {
  getLibraryStories,
  hasStoredSession,
  resolveCoverUrl,
  resolveLibraryAudioUrl,
  type LibraryStory,
} from "../../lib/api";
import smallCovers from "./smallCovers.json";

export const PLAY_FORMAT = "play_the_story";
export const LEARN_FORMAT = "learn_with_tamixa";
export const STYLE_RASHOMON = "rashomon";
export const STYLE_THIRAIYATTAM = "thiraiyattam";
export const STYLE_KATHAI_KELU = "kathai_kelu";

export type PlayChoice = {
  id: string;
  label: string;
  nextSegmentId: string;
  /** Facts this choice remembers. */
  sets?: Record<string, boolean>;
  /** The choice is offered only when all these facts match. */
  requires?: Record<string, boolean>;
};

export type PlayBranch = {
  when?: Record<string, boolean>;
  nextSegmentId: string;
};

export type PlaySegment = {
  text?: string;
  title?: string;
  audioUrl?: string;
  choices?: PlayChoice[];
  nextSegmentId?: string;
  /** Plays next by itself when its facts match (the first that matches), before `nextSegmentId`. */
  branches?: PlayBranch[];
  /** The ending reached at this scene. */
  ending?: string;
  question?: string;
  thought?: string;
  sets?: Record<string, boolean>;
  /** Learn with Tamixa: "doubt" | "explain" | "activity" | "praise" | "retry" (a scene has none). */
  kind?: string;
  /** Learn with Tamixa, on a scene: Tamixa's doubt, then the narrator's answer, then the task. */
  doubtSegmentId?: string;
  explainSegmentId?: string;
  activitySegmentId?: string;
  /** On an "activity" segment: the task (its text / audio are Tamixa handing it over). */
  activity?: StoryActivity;
  /** Pictures that follow the narration, each from `at` (a fraction of the recording). */
  pictures?: { at?: number; imageUrl: string }[];
  /** The story's hero (a character id), on every scene. */
  characterId?: string;
  /** Who says this line (character ids); none on narrated scenes. */
  speakers?: string[];
};

/** A hands-on task in a Learn with Tamixa story (as in the app's StoryActivity). */
export type StoryActivity = {
  type: string;
  title?: string;
  imageUrl?: string;
  /** Type-specific settings (options, slots, zones, records, month …). */
  config?: Record<string, unknown>;
  /** fill_form: the form's boxes and the cards to put in them (also accepted inside `config`). */
  fields?: { id: string; label: string; hint?: string; answer: string }[];
  cards?: { id: string; label: string }[];
  /** Said when the task is done, and after a wrong try. */
  doneSegmentId?: string;
  retrySegmentId?: string;
};

export type StoryCharacter = {
  id: string;
  name: string;
  imageUrl?: string;
  companion?: boolean;
};

export type PlayEnding = { id: string; title: string };

export type PlayGraph = {
  format?: string;
  storyStyle?: string;
  summary?: string;
  startSegmentId: string;
  segments: Record<string, PlaySegment>;
  endings?: PlayEnding[];
  characters?: StoryCharacter[];
  /** Learn with Tamixa: the closing message ({count} of {total} tasks right the first time). */
  reward?: { message?: string };
};

export type PlayStory = {
  id: number;
  title: string;
  summary: string;
  lang: string;
  /** Picture for the card, resolved to a full address (or none). */
  cover: string | null;
  graph: PlayGraph;
};

export type Facts = Record<string, boolean>;

/**
 * The graph from the API or the backup (an object or a JSON string): a Play the Story or Learn with Tamixa story,
 * or null if it isn't one.
 */
export function parsePlayGraph(raw: unknown): PlayGraph | null {
  let g: unknown = raw;
  if (typeof g === "string") {
    try {
      g = JSON.parse(g);
    } catch {
      return null;
    }
  }
  if (!g || typeof g !== "object") return null;
  const graph = g as PlayGraph;
  const format = graph.format?.trim();
  if (format !== PLAY_FORMAT && format !== LEARN_FORMAT) return null;
  if (
    !graph.segments ||
    typeof graph.segments !== "object" ||
    Object.keys(graph.segments).length === 0
  )
    return null;
  if (!graph.startSegmentId || !graph.segments[graph.startSegmentId])
    return null;
  return graph;
}

const isPlay = (s: PlayStory) => s.graph.format?.trim() === PLAY_FORMAT;
/** கதையோடு விளையாடு: a Learn with Tamixa story (hands-on tasks). */
export const isLearn = (s: PlayStory) =>
  s.graph.format?.trim() === LEARN_FORMAT;
/** எதிர் புதிர்: one event told by several people (no choices). */
export const isRashomon = (s: PlayStory) =>
  isPlay(s) && s.graph.storyStyle?.trim() === STYLE_RASHOMON;
/** கதை கேளு: one continuous tale told scene after scene (no choices). */
export const isKathaiKelu = (s: PlayStory) =>
  isPlay(s) && s.graph.storyStyle?.trim() === STYLE_KATHAI_KELU;
/** சொல்லியடி: the listener decides what happens. */
export const isDecision = (s: PlayStory) => {
  const style = s.graph.storyStyle?.trim();
  return (
    isPlay(s) &&
    style !== STYLE_RASHOMON &&
    style !== STYLE_KATHAI_KELU &&
    style !== STYLE_THIRAIYATTAM
  );
};

const matches = (want: Facts | undefined, facts: Facts) =>
  Object.entries(want ?? {}).every(
    ([fact, value]) => (facts[fact] ?? false) === value,
  );

/**
 * The scene's choices for these facts. If the facts rule out every choice (an authoring mistake), all of them are
 * offered rather than leaving the listener stuck.
 */
export function availableChoices(seg: PlaySegment, facts: Facts): PlayChoice[] {
  const all = seg.choices ?? [];
  const ok = all.filter((c) => matches(c.requires, facts));
  return ok.length ? ok : all;
}

/**
 * The scene that plays next by itself: the first branch whose facts match, otherwise the scene's own next scene.
 * Null when the scene asks for a choice or ends the story (also when the target scene doesn't exist).
 */
export function nextSceneFor(
  seg: PlaySegment,
  facts: Facts,
  graph: PlayGraph,
): string | null {
  if (seg.choices?.length) return null;
  const branch = (seg.branches ?? []).find(
    (b) =>
      b.nextSegmentId &&
      graph.segments[b.nextSegmentId] &&
      matches(b.when, facts),
  );
  if (branch) return branch.nextSegmentId;
  return seg.nextSegmentId && graph.segments[seg.nextSegmentId]
    ? seg.nextSegmentId
    : null;
}

/**
 * After tapping `choice`: its facts are remembered. Facts the other options of the same decision would have set are
 * forgotten first, so a replay where the listener picks differently never keeps the earlier pick.
 */
export function afterChoice(
  facts: Facts,
  choice: PlayChoice,
  alternatives: PlayChoice[],
): Facts {
  const own = Object.keys(choice.sets ?? {});
  const stale = alternatives
    .filter((c) => c.id !== choice.id)
    .flatMap((c) => Object.keys(c.sets ?? {}))
    .filter((k) => !own.includes(k));
  const next = { ...facts };
  for (const k of stale) delete next[k];
  return { ...next, ...(choice.sets ?? {}) };
}

/** All endings of the story: the listed ones, or (none listed) every ending used by a scene. */
export function allEndings(graph: PlayGraph): PlayEnding[] {
  if (graph.endings?.length) return graph.endings;
  const ids = [
    ...new Set(
      Object.values(graph.segments)
        .map((s) => s.ending?.trim())
        .filter((e): e is string => Boolean(e)),
    ),
  ];
  return ids.map((id) => ({ id, title: "" }));
}

/** The ending reached at `seg`, or null. */
export function endingOf(
  graph: PlayGraph,
  seg: PlaySegment | undefined,
): PlayEnding | null {
  const id = seg?.ending?.trim();
  if (!id) return null;
  return allEndings(graph).find((e) => e.id === id) ?? { id, title: "" };
}

/** A scene's audio, playable from this site (relative / localhost addresses go to the configured backend). */
export const segmentAudio = (seg: PlaySegment | undefined) =>
  resolveLibraryAudioUrl(seg?.audioUrl ?? null);

/**
 * The picture a card shows: a small copy shipped with the site when there is one (smallCovers.json, made by
 * tools/make_cover_thumbs.py: 640 px WebP instead of the backend's full-size original, so the cards fill at once),
 * otherwise the backend's cover.
 */
const SMALL = new Set(smallCovers as string[]);
const COVER_PREFIX = "/api/v1/covers/";
export function cardCover(url: string | null | undefined): string | null {
  const path = (url ?? "").replace(/^https?:\/\/[^/]+/, "").split("?")[0];
  if (SMALL.has(path))
    return `/kadhaikalam/covers/${path.slice(COVER_PREFIX.length).replace(/\.[a-z]+$/i, "")}.webp`;
  return resolveCoverUrl(url ?? null);
}

function fromLibrary(s: LibraryStory): PlayStory | null {
  const graph = parsePlayGraph(s.interactiveGraph);
  if (!graph) return null;
  return {
    id: s.id,
    title: s.title ?? "",
    summary: graph.summary?.trim() || s.content,
    lang: s.language || "ta",
    cover: cardCover(s.coverImageUrl),
    graph,
  };
}

type BackupDoc = {
  stories: {
    id: number;
    title: string;
    summary: string;
    lang: string;
    cover: string | null;
    graph: unknown;
  }[];
};

export const PLAY_STORIES_BACKUP = "/kadhaikalam/play-stories-backup.json";

async function fromBackup(): Promise<PlayStory[]> {
  const res = await fetch(PLAY_STORIES_BACKUP);
  if (!res.ok) throw new Error(`backup ${res.status}`);
  const doc = (await res.json()) as BackupDoc;
  return doc.stories.flatMap((s) => {
    const graph = parsePlayGraph(s.graph);
    return graph
      ? [
          {
            id: s.id,
            title: s.title,
            summary: s.summary,
            lang: s.lang || "ta",
            cover: cardCover(s.cover),
            graph,
          },
        ]
      : [];
  });
}

/**
 * Kadhaikalam's stories (Play the Story and Learn with Tamixa): from the live library when it has any, otherwise
 * from the backup. The library lists Learn with Tamixa stories with `learnHub`, so both lists are read.
 */
export async function loadPlayStories(): Promise<{
  stories: PlayStory[];
  source: "live" | "backup";
}> {
  // Signed out: go straight to the backup (asking the library would only be refused, with errors in the console).
  if (!hasStoredSession())
    return { stories: await fromBackup(), source: "backup" };
  try {
    const [all, learn] = await Promise.all([
      getLibraryStories("ta", 0, 100),
      getLibraryStories("ta", 0, 100, null, true).catch(() => []),
    ]);
    const byId = new Map<number, PlayStory>();
    for (const s of [...all, ...learn].map(fromLibrary))
      if (s && !byId.has(s.id)) byId.set(s.id, s);
    const live = [...byId.values()];
    if (live.length) {
      // A section with no live stories still shows the backup's.
      const sections = [isRashomon, isKathaiKelu, isDecision, isLearn];
      const missing = sections.filter((inSection) => !live.some(inSection));
      if (missing.length) {
        const backup = await fromBackup().catch(() => []);
        live.push(
          ...backup.filter((s) => missing.some((inSection) => inSection(s))),
        );
      }
      return { stories: live, source: "live" };
    }
  } catch {
    // Not signed in, or the backend is away: use the backup.
  }
  return { stories: await fromBackup(), source: "backup" };
}

export type PlayStoriesState =
  | { status: "loading" }
  | { status: "ready"; stories: PlayStory[]; source: "live" | "backup" }
  | { status: "error" };

/** Loads the Play the Story stories once for a page. */
export function usePlayStories(): PlayStoriesState {
  const [state, setState] = useState<PlayStoriesState>({ status: "loading" });
  useEffect(() => {
    let alive = true;
    loadPlayStories()
      .then((r) => alive && setState({ status: "ready", ...r }))
      .catch(() => alive && setState({ status: "error" }));
    return () => {
      alive = false;
    };
  }, []);
  return state;
}
