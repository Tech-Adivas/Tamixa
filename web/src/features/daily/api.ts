/**
 * Daily Discovery API — web port of mobile `network/DailyContentApi.kt` (backend `DailyContentController`).
 * The server picks the day's content; there is no language parameter (every text is bilingual ta / en).
 */
import { apiJson } from "../../lib/api";
import type { DailyItem, DailyItemProgress, DailyPackage, DailyProgressRequest } from "./types";

export function fetchDailyPackage(): Promise<DailyPackage> {
  return apiJson<DailyPackage>("/daily-content");
}

export function fetchDailyItem(id: number): Promise<DailyItem> {
  return apiJson<DailyItem>(`/daily-content/items/${encodeURIComponent(String(id))}`);
}

export function postDailyProgress(id: number, body: DailyProgressRequest): Promise<DailyItemProgress> {
  return apiJson<DailyItemProgress>(`/daily-content/items/${encodeURIComponent(String(id))}/progress`, {
    method: "POST",
    body: JSON.stringify(body),
  });
}

/** PUT …/favorite → 204. */
export async function setDailyFavorite(id: number, favorite: boolean): Promise<void> {
  await apiJson<void>(`/daily-content/items/${encodeURIComponent(String(id))}/favorite`, {
    method: "PUT",
    body: JSON.stringify({ favorite }),
  });
}
