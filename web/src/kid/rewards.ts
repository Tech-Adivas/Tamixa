/**
 * Shared Tamixa rewards (stars / coins) for every game — web port of mobile `TamixaRewardRepository`.
 * Games report a finished level with the stars they computed; the server decides the real reward and keeps the one
 * family balance. Each report has a unique requestId; on a network failure it is queued on the device and re-sent
 * later with the same id, so it is never paid twice. Rewards are only shown once the server confirms them.
 */
import { apiJson, ApiClientError } from "../lib/api";
import { logger } from "../lib/logger";
import { createStoredStore, useStore } from "./storage";

/** Game ids of the shared economy (must match the server's TamixaGame ids). */
export const TamixaGames = {
  MEMORY_MATCH: "memory-match",
  TANGRAM: "tangram",
  RHYME_CATCHER: "rhyme-catcher",
  WORD_DETECTIVE: "word-detective",
  /** level key "level-<1..20>" */
  ABACUS_SPEED_MATHS: "abacus-speed-maths",
  /** level key "item-<daily item id>" */
  DAILY_DISCOVERY: "daily-discovery",
} as const;

export interface RewardBalance {
  stars: number;
  coins: number;
}
export interface GameAchievement {
  type: string;
  title: string;
  description?: string;
  earned?: boolean;
  earnedAt?: string | null;
}
export interface RewardSummary {
  balance: RewardBalance;
  levelsCompletedByGame: Record<string, number>;
  achievements: GameAchievement[];
}
export interface GameCompletionRequest {
  game: string;
  levelKey: string;
  stars: number;
  requestId: string;
}
export interface GameCompletionResponse {
  game: string;
  levelKey: string;
  starsEarned: number;
  coinsEarned: number;
  /** FIRST_COMPLETION | IMPROVED | REPLAY */
  reason: string;
  bestStars: number;
  firstCompletion: boolean;
  balance?: RewardBalance;
}
export interface GameLevelResult {
  levelKey: string;
  bestStars: number;
  completions: number;
  lastCompletedAt?: string | null;
}

export type RewardOutcome =
  | { kind: "confirmed"; result: GameCompletionResponse }
  /** Offline / server busy: queued and sent later; nothing shown as earned yet. */
  | { kind: "pending" }
  /** Server rejected the completion (not a real level). */
  | { kind: "rejected" };

const balanceStore = createStoredStore<RewardBalance | null>("rewards.balance", null);
const queueStore = createStoredStore<GameCompletionRequest[]>("rewards.queue", []);

/** Current star/coin balance (null until first loaded). */
export function useRewardBalance(): RewardBalance | null {
  return useStore(balanceStore);
}

export async function refreshRewardSummary(): Promise<RewardSummary | null> {
  try {
    const s = await apiJson<RewardSummary>("/rewards/me");
    balanceStore.set(s.balance);
    void flushPendingRewards();
    return s;
  } catch (err) {
    logger.warn("rewards", "summary unavailable", { err: String(err) });
    return null;
  }
}

export async function getLevelResults(game: string): Promise<GameLevelResult[]> {
  try {
    return await apiJson<GameLevelResult[]>(`/rewards/me/levels?game=${encodeURIComponent(game)}`);
  } catch (err) {
    logger.warn("rewards", "levels unavailable", { game, err: String(err) });
    return [];
  }
}

function isPermanentRejection(err: unknown): boolean {
  return err instanceof ApiClientError && err.httpStatus >= 400 && err.httpStatus < 500 && err.httpStatus !== 401 && err.httpStatus !== 429;
}

async function send(req: GameCompletionRequest): Promise<GameCompletionResponse> {
  const res = await apiJson<GameCompletionResponse>("/rewards/game-completions", { method: "POST", body: JSON.stringify(req) });
  if (res.balance) balanceStore.set(res.balance);
  return res;
}

/** Report a finished level. `stars` is 0..3 as computed by the game. */
export async function reportCompletion(game: string, levelKey: string, stars: number): Promise<RewardOutcome> {
  const req: GameCompletionRequest = { game, levelKey, stars: Math.max(0, Math.min(3, Math.round(stars))), requestId: crypto.randomUUID() };
  try {
    const result = await send(req);
    logger.info("rewards", "completion confirmed", { game, levelKey, starsEarned: result.starsEarned });
    if (!result.balance) void refreshRewardSummary();
    return { kind: "confirmed", result };
  } catch (err) {
    if (isPermanentRejection(err)) {
      logger.warn("rewards", "completion rejected", { game, levelKey });
      return { kind: "rejected" };
    }
    queueStore.set((q) => [...q, req]);
    logger.info("rewards", "completion queued", { game, levelKey });
    return { kind: "pending" };
  }
}

let flushing = false;
/** Re-send queued completions (same requestId, so the server never pays twice). */
export async function flushPendingRewards(): Promise<void> {
  if (flushing || queueStore.get().length === 0) return;
  flushing = true;
  try {
    for (const req of [...queueStore.get()]) {
      try {
        await send(req);
      } catch (err) {
        if (!isPermanentRejection(err)) break; // still offline: keep the rest for later
      }
      queueStore.set((q) => q.filter((r) => r.requestId !== req.requestId));
    }
  } finally {
    flushing = false;
  }
}
