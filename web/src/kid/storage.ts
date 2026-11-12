/**
 * Safe localStorage JSON helpers for per-device kid state (progress, settings). Storage can be missing or throw
 * (private mode, blocked site data), so every access falls back to the default and never crashes the page.
 */
import { useSyncExternalStore } from "react";
import { logger } from "../lib/logger";

const PREFIX = "tamixa:";

export function readStored<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key.startsWith(PREFIX) || key.startsWith("tamixa_") ? key : PREFIX + key);
    if (raw == null) return fallback;
    try {
      return JSON.parse(raw) as T;
    } catch {
      return raw as unknown as T; // plain string values
    }
  } catch (err) {
    logger.warn("kid-storage", "read failed", { key, err: String(err) });
    return fallback;
  }
}

export function writeStored<T>(key: string, value: T): void {
  try {
    localStorage.setItem(key.startsWith(PREFIX) || key.startsWith("tamixa_") ? key : PREFIX + key, JSON.stringify(value));
  } catch (err) {
    logger.warn("kid-storage", "write failed", { key, err: String(err) });
  }
}

export type StoredStore<T> = ReturnType<typeof createStoredStore<T>>;

/** Subscribes a component to a [createStoredStore] store. */
export function useStore<T>(store: StoredStore<T>): T {
  return useSyncExternalStore(store.subscribe, store.get, store.get);
}

/** Small reactive store backed by localStorage. Features use it for progress/settings. */
export function createStoredStore<T>(key: string, initial: T) {
  let value = readStored<T>(key, initial);
  const listeners = new Set<() => void>();
  return {
    get: () => value,
    set(next: T | ((prev: T) => T)) {
      value = typeof next === "function" ? (next as (p: T) => T)(value) : next;
      writeStored(key, value);
      listeners.forEach((l) => l());
    },
    subscribe(l: () => void) {
      listeners.add(l);
      return () => {
        listeners.delete(l);
      };
    },
  };
}
