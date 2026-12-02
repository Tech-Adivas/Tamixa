/**
 * Home-feature API calls not covered by `lib/api.ts` (same endpoints the mobile app uses).
 * Paths are relative to `/api/v1`. Never logs tokens or personal data.
 */
import { apiJson, ApiClientError, getProfile, type Achievement } from "../../lib/api";
import { logger } from "../../lib/logger";

/** Mobile `SettingsApi.getListeningStreak`: consecutive days with at least one story play; null when unavailable. */
export async function fetchListeningStreak(): Promise<number | null> {
  try {
    const res = await apiJson<{ streakDays: number }>("/listening-progress/streak");
    return typeof res?.streakDays === "number" ? res.streakDays : null;
  } catch (err) {
    logger.warn("home", "listening streak unavailable", { err: String(err) });
    return null;
  }
}

/** `GET /reading-streaks/{childId}` (mobile `EducationApi.getStreak`). */
export interface ReadingStreak {
  childId: number;
  currentStreak: number;
  longestStreak: number;
  lastReadAt?: string | null;
  isActive: boolean;
  /** Jackson may serialise the Kotlin `isActive` property as `active`. */
  active?: boolean;
}

/** First child of the family (mobile uses the story-linked child), or null when there is none. */
export async function fetchFirstChildId(): Promise<number | null> {
  const profile = await getProfile();
  return profile.children?.[0]?.id ?? null;
}

/** Reading streak of a child; null when the server has none yet (404). */
export async function fetchReadingStreak(childId: number): Promise<ReadingStreak | null> {
  try {
    return await apiJson<ReadingStreak>(`/reading-streaks/${encodeURIComponent(String(childId))}`);
  } catch (err) {
    if (err instanceof ApiClientError && err.httpStatus === 404) return null;
    throw err;
  }
}

/** `GET /achievements/me` (mobile `AchievementApi.getMe`): story badges of the family. */
export async function fetchMyAchievements(): Promise<Achievement[]> {
  const list = await apiJson<Achievement[]>("/achievements/me");
  return Array.isArray(list) ? list : [];
}

/** `PATCH /auth/profile` (mobile `AuthApi.updateProfile`). Blank values are sent as null. */
export async function updateProfileNames(nickname: string | null, displayName: string | null): Promise<void> {
  await apiJson<unknown>("/auth/profile", {
    method: "PATCH",
    body: JSON.stringify({ nickname, displayName }),
  });
}
