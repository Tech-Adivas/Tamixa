/** Pure Memory Match rules — port of mobile `MemoryEngine.kt`. Every function returns a new state; invalid actions return the state unchanged. */
import { defaultRandom, randomOrNull, shuffled, type Rng } from "../shared/random";
import { starsForMoves, type MemoryLevel, type MemoryPicture } from "./levels";

/** One card on the board. `id` is unique on the board; the two cards of a pair share `pairId`. */
export interface MemoryCard {
  readonly id: number;
  readonly pairId: number;
  readonly picture: MemoryPicture;
  readonly isFaceUp: boolean;
  readonly isMatched: boolean;
}

/** What the board is doing. Card taps are only accepted in "playing". */
export type MemoryPhase =
  /** All cards shown so the child can memorise them. */
  | { readonly kind: "preview" }
  /** Waiting for a tap (zero or one card turned over). */
  | { readonly kind: "playing" }
  /** Two different pictures are showing; they turn back after a short pause. */
  | { readonly kind: "mismatch"; readonly firstId: number; readonly secondId: number }
  /** A hint is briefly showing one hidden pair. */
  | { readonly kind: "hinting"; readonly firstId: number; readonly secondId: number }
  /** Every pair is matched. */
  | { readonly kind: "completed" };

/** Last thing that happened (drives sounds, messages and animations). */
export type MemoryEvent =
  | { readonly kind: "flipped"; readonly cardId: number }
  | { readonly kind: "matched"; readonly pairId: number; readonly firstId: number; readonly secondId: number }
  | { readonly kind: "mismatched"; readonly firstId: number; readonly secondId: number }
  | { readonly kind: "hintShown"; readonly firstId: number; readonly secondId: number }
  | { readonly kind: "completed" };

export const HINTS_PER_LEVEL = 3;
/** How long two different pictures stay visible before turning back. */
export const MISMATCH_SHOW_MS = 1_000;
/** How long a hint shows its pair. */
export const HINT_SHOW_MS = 1_600;

/**
 * Immutable game state. Timed phases (preview, mismatch, hinting) end only through the engine with the matching
 * `token`, so a stale timer (e.g. after a restart) can never change a newer board.
 */
export interface MemoryGameState {
  readonly level: MemoryLevel;
  readonly cards: readonly MemoryCard[];
  readonly phase: MemoryPhase;
  /** First card of the current turn, face up and waiting for its partner. */
  readonly selectedId: number | null;
  readonly moves: number;
  readonly matchedPairs: number;
  readonly elapsedMs: number;
  readonly hintsLeft: number;
  readonly hintsUsed: number;
  readonly paused: boolean;
  /** Increases on every restart. */
  readonly round: number;
  /** Increases whenever a timed phase starts (and on restart). */
  readonly token: number;
  readonly lastEvent: MemoryEvent | null;
  readonly eventSerial: number;
}

export const totalPairs = (s: MemoryGameState): number => s.level.pairs;
export const isCompleted = (s: MemoryGameState): boolean => s.phase.kind === "completed";
/** Clock runs while the child is playing (not during the preview, pause or after finishing). */
export const clockRunning = (s: MemoryGameState): boolean => !s.paused && (s.phase.kind === "playing" || s.phase.kind === "mismatch" || s.phase.kind === "hinting");
export const canUseHint = (s: MemoryGameState): boolean => !s.paused && s.phase.kind === "playing" && s.hintsLeft > 0;
export const cardById = (s: MemoryGameState, id: number): MemoryCard | undefined => s.cards.find((c) => c.id === id);

/** Whether the picture side is visible right now. */
export function isShowingFace(s: MemoryGameState, card: MemoryCard): boolean {
  const p = s.phase;
  if (p.kind === "preview" || p.kind === "completed") return true;
  if (p.kind === "hinting") return card.isFaceUp || card.isMatched || card.id === p.firstId || card.id === p.secondId;
  return card.isFaceUp || card.isMatched;
}
export const isHinted = (s: MemoryGameState, cardId: number): boolean => s.phase.kind === "hinting" && (cardId === s.phase.firstId || cardId === s.phase.secondId);
export const isMismatched = (s: MemoryGameState, cardId: number): boolean => s.phase.kind === "mismatch" && (cardId === s.phase.firstId || cardId === s.phase.secondId);

const withCard = (s: MemoryGameState, card: MemoryCard): MemoryGameState => ({ ...s, cards: s.cards.map((c) => (c.id === card.id ? card : c)) });
const withEvent = (s: MemoryGameState, event: MemoryEvent): MemoryGameState => ({ ...s, lastEvent: event, eventSerial: s.eventSerial + 1 });

/** `level.pairs` different pictures from the level theme, two cards each, shuffled. */
export function generateCards(level: MemoryLevel, random: Rng = defaultRandom): MemoryCard[] {
  const pool = level.theme.pictures;
  if (pool.length < level.pairs) throw new Error(`Theme ${level.theme.name} has ${pool.length} pictures, level ${level.number} needs ${level.pairs}`);
  const pictures = shuffled(pool, random).slice(0, level.pairs);
  const cards = pictures.flatMap((picture, pairId) => [
    { id: 0, pairId, picture, isFaceUp: false, isMatched: false },
    { id: 0, pairId, picture, isFaceUp: false, isMatched: false },
  ]);
  return shuffleCards(cards, random);
}

/** New positions; ids are reassigned 0..n-1 in board order. */
export const shuffleCards = (cards: readonly MemoryCard[], random: Rng = defaultRandom): MemoryCard[] => shuffled(cards, random).map((card, index) => ({ ...card, id: index }));

export const checkMatch = (first: MemoryCard, second: MemoryCard): boolean => first.id !== second.id && first.pairId === second.pairId;

/** A fresh, shuffled board for `level`, starting with the preview. */
export function generateLevel(level: MemoryLevel, random: Rng = defaultRandom, round = 0, token = 0): MemoryGameState {
  return {
    level,
    cards: generateCards(level, random),
    phase: { kind: "preview" },
    selectedId: null,
    moves: 0,
    matchedPairs: 0,
    elapsedMs: 0,
    hintsLeft: HINTS_PER_LEVEL,
    hintsUsed: 0,
    paused: false,
    round,
    token,
    lastEvent: null,
    eventSerial: 0,
  };
}

/** Preview finished: all cards face down, play starts. */
export function endPreview(state: MemoryGameState, token: number): MemoryGameState {
  if (state.phase.kind !== "preview" || token !== state.token) return state;
  return { ...state, phase: { kind: "playing" }, cards: state.cards.map((c) => ({ ...c, isFaceUp: false })) };
}

/** A tap on `cardId`. Ignored unless playing, unpaused, and the card is face down and unmatched. */
export function flipCard(state: MemoryGameState, cardId: number): MemoryGameState {
  if (state.paused || state.phase.kind !== "playing") return state;
  const card = cardById(state, cardId);
  if (!card) return state;
  if (card.isMatched || card.isFaceUp || cardId === state.selectedId) return state;
  const up = { ...card, isFaceUp: true };
  const flipped = withCard(state, up);
  const firstId = state.selectedId;
  if (firstId === null) return withEvent({ ...flipped, selectedId: cardId }, { kind: "flipped", cardId });
  const first = cardById(flipped, firstId);
  if (!first) return state;
  const turn: MemoryGameState = { ...flipped, selectedId: null, moves: state.moves + 1 };
  // Like mobile, the second card is passed as it was before the flip (the handlers set its state themselves).
  return checkMatch(first, card) ? handleMatch(turn, first, card) : handleMismatch(turn, first, card);
}

export function handleMatch(state: MemoryGameState, first: MemoryCard, second: MemoryCard): MemoryGameState {
  if (first.isMatched || second.isMatched) return state;
  const matched = withCard(withCard(state, { ...first, isFaceUp: true, isMatched: true }), { ...second, isFaceUp: true, isMatched: true });
  const pairs = Math.floor(matched.cards.filter((c) => c.isMatched).length / 2);
  const next = withEvent({ ...matched, matchedPairs: pairs }, { kind: "matched", pairId: first.pairId, firstId: first.id, secondId: second.id });
  return pairs >= totalPairs(state) ? completeLevel(next) : next;
}

export function handleMismatch(state: MemoryGameState, first: MemoryCard, second: MemoryCard): MemoryGameState {
  return withEvent({ ...state, phase: { kind: "mismatch", firstId: first.id, secondId: second.id }, token: state.token + 1 }, { kind: "mismatched", firstId: first.id, secondId: second.id });
}

/** The mismatch pause is over: both cards turn back. */
export function resolveMismatch(state: MemoryGameState, token: number): MemoryGameState {
  const p = state.phase;
  if (p.kind !== "mismatch" || token !== state.token) return state;
  return { ...state, cards: state.cards.map((c) => (c.id === p.firstId || c.id === p.secondId ? { ...c, isFaceUp: false } : c)), phase: { kind: "playing" } };
}

/**
 * Shows one hidden pair for HINT_SHOW_MS. If a first card is already turned over it is quietly turned back
 * (no move counted) so the hint never overlaps a turn. (Named `showHint` on the web: `use…` is reserved for hooks.)
 */
export function showHint(state: MemoryGameState, random: Rng = defaultRandom): MemoryGameState {
  if (!canUseHint(state)) return state;
  let cleared = state;
  if (state.selectedId !== null) {
    const sel = cardById(state, state.selectedId);
    if (sel) cleared = { ...withCard(state, { ...sel, isFaceUp: false }), selectedId: null };
  }
  const groups = new Map<number, MemoryCard[]>();
  for (const c of cleared.cards) {
    if (c.isMatched || c.isFaceUp) continue;
    const g = groups.get(c.pairId);
    if (g) g.push(c);
    else groups.set(c.pairId, [c]);
  }
  const pair = randomOrNull(
    [...groups.values()].filter((g) => g.length === 2),
    random,
  );
  if (!pair) return state;
  const [a, b] = pair;
  return withEvent(
    { ...cleared, phase: { kind: "hinting", firstId: a.id, secondId: b.id }, hintsLeft: cleared.hintsLeft - 1, hintsUsed: cleared.hintsUsed + 1, token: cleared.token + 1 },
    { kind: "hintShown", firstId: a.id, secondId: b.id },
  );
}

/** Hint time is over: the pair turns back. */
export function endHint(state: MemoryGameState, token: number): MemoryGameState {
  if (state.phase.kind !== "hinting" || token !== state.token) return state;
  return { ...state, phase: { kind: "playing" } };
}

/** Same level, new shuffle, counters and timer reset, preview again. Pending timers become stale. */
export function restartLevel(state: MemoryGameState, random: Rng = defaultRandom): MemoryGameState {
  return { ...generateLevel(state.level, random, state.round + 1, state.token + 1), eventSerial: state.eventSerial + 1 };
}

export const pauseGame = (state: MemoryGameState): MemoryGameState => (isCompleted(state) || state.paused ? state : { ...state, paused: true });
export const resumeGame = (state: MemoryGameState): MemoryGameState => (!state.paused ? state : { ...state, paused: false });

/** Adds play time while the clock is running. */
export const tick = (state: MemoryGameState, deltaMs: number): MemoryGameState => (!clockRunning(state) || deltaMs <= 0 ? state : { ...state, elapsedMs: state.elapsedMs + deltaMs });

export function completeLevel(state: MemoryGameState): MemoryGameState {
  return withEvent({ ...state, phase: { kind: "completed" }, selectedId: null, paused: false }, { kind: "completed" });
}

export const calculateStars = (level: MemoryLevel, moves: number): number => starsForMoves(level.starRule, level.pairs, moves);
