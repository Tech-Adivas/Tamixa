import { useSyncExternalStore } from "react";
import { LETTERS, SONGS, STORIES, THINAI, TREASURES } from "./content";

/**
 * Home-page learning progress. Stored in this browser only (localStorage); it is not yet
 * synced to the family account because the backend has no progress endpoint for it.
 */

export type ActivityKind = "letter" | "trace" | "match" | "story" | "song" | "treasure" | "thinai";

export type ProgressState = {
  seen: Record<string, true>;
  matches: number;
  day: string;
  today: Record<string, true>;
  todayMatches: number;
};

const KEY = "tamixa.home.progress.v1";

function todayKey(date = new Date()): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

function emptyState(): ProgressState {
  return { seen: {}, matches: 0, day: todayKey(), today: {}, todayMatches: 0 };
}

function load(): ProgressState {
  try {
    const raw = window.localStorage.getItem(KEY);
    if (!raw) return emptyState();
    const parsed = JSON.parse(raw) as Partial<ProgressState>;
    const state: ProgressState = { ...emptyState(), ...parsed, seen: { ...parsed.seen }, today: { ...parsed.today } };
    if (state.day !== todayKey()) return { ...state, day: todayKey(), today: {}, todayMatches: 0 };
    return state;
  } catch {
    return emptyState();
  }
}

let state: ProgressState | null = null;
const listeners = new Set<() => void>();

function current(): ProgressState {
  if (!state) state = load();
  return state;
}

function commit(next: ProgressState) {
  state = next;
  try {
    window.localStorage.setItem(KEY, JSON.stringify(next));
  } catch {
    /* storage unavailable: progress lasts for this visit only */
  }
  listeners.forEach((l) => l());
}

export function recordActivity(kind: ActivityKind, id = "") {
  let base = current();
  if (base.day !== todayKey()) base = { ...base, day: todayKey(), today: {}, todayMatches: 0 };
  if (kind === "match") {
    commit({ ...base, matches: base.matches + 1, todayMatches: base.todayMatches + 1 });
    return;
  }
  const key = `${kind}:${id}`;
  if (base.seen[key] && base.today[key]) return;
  commit({ ...base, seen: { ...base.seen, [key]: true }, today: { ...base.today, [key]: true } });
}

export function resetProgressForTests() {
  state = emptyState();
  listeners.forEach((l) => l());
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useProgress(): ProgressState {
  return useSyncExternalStore(subscribe, current, current);
}

export function countKind(record: Record<string, true>, kind: ActivityKind): number {
  const prefix = `${kind}:`;
  return Object.keys(record).filter((k) => k.startsWith(prefix)).length;
}

export type Island = {
  id: string;
  name: string;
  tamil: string;
  target: string;
  hint: string;
  total: number;
  thresholds: [number, number, number];
  count: (p: ProgressState) => number;
};

export const ISLANDS: Island[] = [
  {
    id: "alphabet",
    name: "Alphabet Island",
    tamil: "எழுத்துத் தீவு",
    target: "#alphabet",
    hint: "Hear, trace and match Tamil letters",
    total: LETTERS.length,
    thresholds: [1, 6, LETTERS.length],
    count: (p) => Math.min(LETTERS.length, countKind(p.seen, "letter") + countKind(p.seen, "trace") + p.matches),
  },
  {
    id: "stories",
    name: "Story Kingdom",
    tamil: "கதை ராஜ்ஜியம்",
    target: "#stories",
    hint: "Listen to a story until the end",
    total: STORIES.length,
    thresholds: [1, 2, STORIES.length],
    count: (p) => countKind(p.seen, "story"),
  },
  {
    id: "songs",
    name: "Song Garden",
    tamil: "பாட்டுத் தோட்டம்",
    target: "#songs",
    hint: "Sing along to a whole song",
    total: SONGS.length,
    thresholds: [1, 2, SONGS.length],
    count: (p) => countKind(p.seen, "song"),
  },
  {
    id: "wisdom",
    name: "Wisdom Mountain",
    tamil: "அறிவு மலை",
    target: "#library",
    hint: "Open books in the treasure library",
    total: TREASURES.length,
    thresholds: [1, 3, TREASURES.length],
    count: (p) => countKind(p.seen, "treasure"),
  },
  {
    id: "heritage",
    name: "Tamil Heritage Palace",
    tamil: "பாரம்பரிய மாளிகை",
    target: "#culture",
    hint: "Explore the five Tamil landscapes",
    total: THINAI.length,
    thresholds: [1, 3, THINAI.length],
    count: (p) => countKind(p.seen, "thinai"),
  },
];

export function islandStars(island: Island, p: ProgressState): number {
  const n = island.count(p);
  return island.thresholds.filter((t) => n >= t).length;
}

export function totalStars(p: ProgressState): number {
  return ISLANDS.reduce((sum, island) => sum + islandStars(island, p), 0);
}

export const LEVELS = [
  { tamil: "விதை", name: "Seed" },
  { tamil: "முளை", name: "Sprout" },
  { tamil: "மொட்டு", name: "Bud" },
  { tamil: "மலர்", name: "Flower" },
  { tamil: "கனி", name: "Fruit" },
  { tamil: "ஆலமரம்", name: "Banyan Tree" },
];

export function levelFor(stars: number) {
  const index = Math.min(LEVELS.length - 1, Math.floor(stars / 3));
  const nextAt = index < LEVELS.length - 1 ? (index + 1) * 3 : null;
  return { index, ...LEVELS[index], nextAt };
}

export type Badge = { id: string; name: string; emoji: string; earned: (p: ProgressState) => boolean };

export const BADGES: Badge[] = [
  { id: "first-letter", name: "First Letter", emoji: "🔤", earned: (p) => countKind(p.seen, "letter") >= 1 },
  { id: "all-vowels", name: "Vowel Victor", emoji: "🏅", earned: (p) => countKind(p.seen, "letter") >= LETTERS.length },
  { id: "tracer", name: "Little Writer", emoji: "✍️", earned: (p) => countKind(p.seen, "trace") >= 3 },
  { id: "matcher", name: "Match Master", emoji: "🧩", earned: (p) => p.matches >= 5 },
  { id: "listener", name: "Story Listener", emoji: "📖", earned: (p) => countKind(p.seen, "story") >= 1 },
  { id: "singer", name: "Little Singer", emoji: "🎵", earned: (p) => countKind(p.seen, "song") >= 1 },
  { id: "wisdom", name: "Wisdom Seeker", emoji: "🦉", earned: (p) => countKind(p.seen, "treasure") >= TREASURES.length },
  { id: "explorer", name: "Heritage Explorer", emoji: "🛕", earned: (p) => countKind(p.seen, "thinai") >= THINAI.length },
];

export type DailyChallenge = { id: string; text: string; target: number; anchor: string; progress: (p: ProgressState) => number };

export const DAILY_CHALLENGES: DailyChallenge[] = [
  { id: "letters", text: "Hear 3 Tamil letters", target: 3, anchor: "#alphabet", progress: (p) => countKind(p.today, "letter") },
  { id: "story", text: "Listen to one story", target: 1, anchor: "#stories", progress: (p) => countKind(p.today, "story") },
  { id: "song", text: "Sing one song to the end", target: 1, anchor: "#songs", progress: (p) => countKind(p.today, "song") },
  { id: "books", text: "Open 2 treasure books", target: 2, anchor: "#library", progress: (p) => countKind(p.today, "treasure") },
  { id: "match", text: "Match 3 letters", target: 3, anchor: "#alphabet", progress: (p) => p.todayMatches },
  { id: "trace", text: "Trace one letter", target: 1, anchor: "#alphabet", progress: (p) => countKind(p.today, "trace") },
  { id: "thinai", text: "Explore 2 Tamil landscapes", target: 2, anchor: "#culture", progress: (p) => countKind(p.today, "thinai") },
];

export function challengeForDay(day: string): DailyChallenge {
  let hash = 0;
  for (const ch of day) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0;
  return DAILY_CHALLENGES[hash % DAILY_CHALLENGES.length];
}
