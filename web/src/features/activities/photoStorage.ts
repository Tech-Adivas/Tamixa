/**
 * Device photo store for craft photos (web counterpart of mobile app-private photo files). Photos are downscaled JPEG
 * data URLs kept in IndexedDB (large quota); when IndexedDB is unavailable (private mode, blocked site data) they fall
 * back to localStorage. Creations only keep the returned reference ("idb:<key>" / "ls:<key>").
 * A full device raises [PhotoStorageFullError] so the UI can show a friendly message.
 */
import { useEffect, useState } from "react";
import { logger } from "../../lib/logger";

const DB_NAME = "tamixa-activities";
const STORE = "photos";
const LS_PREFIX = "tamixa:activities_photo:";
const TAG = "activities-photos";

export class PhotoStorageFullError extends Error {
  constructor() {
    super("photo storage full");
    this.name = "PhotoStorageFullError";
  }
}

function isQuotaError(err: unknown): boolean {
  return err instanceof DOMException && (err.name === "QuotaExceededError" || err.name === "NS_ERROR_DOM_QUOTA_REACHED" || err.code === 22);
}

let dbPromise: Promise<IDBDatabase | null> | null = null;

function openDb(): Promise<IDBDatabase | null> {
  if (!dbPromise) {
    dbPromise = new Promise((resolve) => {
      try {
        if (typeof indexedDB === "undefined") return resolve(null);
        const req = indexedDB.open(DB_NAME, 1);
        req.onupgradeneeded = () => req.result.createObjectStore(STORE);
        req.onsuccess = () => resolve(req.result);
        req.onerror = () => {
          logger.warn(TAG, "IndexedDB unavailable, using localStorage", { err: String(req.error) });
          resolve(null);
        };
        req.onblocked = () => resolve(null);
      } catch (err) {
        logger.warn(TAG, "IndexedDB open failed, using localStorage", { err: String(err) });
        resolve(null);
      }
    });
  }
  return dbPromise;
}

function idbRequest<T>(db: IDBDatabase, mode: IDBTransactionMode, run: (s: IDBObjectStore) => IDBRequest<T>): Promise<T> {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, mode);
    const req = run(tx.objectStore(STORE));
    let result: T;
    req.onsuccess = () => {
      result = req.result;
    };
    tx.oncomplete = () => resolve(result);
    tx.onerror = () => reject(tx.error ?? req.error);
    tx.onabort = () => reject(tx.error ?? req.error);
  });
}

const cache = new Map<string, string>();

/** Saves a data URL under [key]; returns its reference. Throws [PhotoStorageFullError] when the device is full. */
export async function savePhotoData(key: string, dataUrl: string): Promise<string> {
  const db = await openDb();
  if (db) {
    try {
      await idbRequest(db, "readwrite", (s) => s.put(dataUrl, key));
      cache.set(`idb:${key}`, dataUrl);
      return `idb:${key}`;
    } catch (err) {
      if (isQuotaError(err)) throw new PhotoStorageFullError();
      logger.warn(TAG, "IndexedDB write failed, trying localStorage", { err: String(err) });
    }
  }
  try {
    localStorage.setItem(LS_PREFIX + key, dataUrl);
  } catch (err) {
    if (isQuotaError(err)) throw new PhotoStorageFullError();
    throw err;
  }
  cache.set(`ls:${key}`, dataUrl);
  return `ls:${key}`;
}

export async function readPhotoData(ref: string): Promise<string | null> {
  const hit = cache.get(ref);
  if (hit) return hit;
  try {
    if (ref.startsWith("idb:")) {
      const db = await openDb();
      if (!db) return null;
      const v = await idbRequest<unknown>(db, "readonly", (s) => s.get(ref.slice(4)));
      if (typeof v !== "string") return null;
      cache.set(ref, v);
      return v;
    }
    if (ref.startsWith("ls:")) {
      const v = localStorage.getItem(LS_PREFIX + ref.slice(3));
      if (v) cache.set(ref, v);
      return v;
    }
  } catch (err) {
    logger.warn(TAG, "photo read failed", { err: String(err) });
  }
  return null;
}

export async function deletePhotoData(ref: string): Promise<void> {
  cache.delete(ref);
  try {
    if (ref.startsWith("idb:")) {
      const db = await openDb();
      if (db) await idbRequest(db, "readwrite", (s) => s.delete(ref.slice(4)));
    } else if (ref.startsWith("ls:")) {
      localStorage.removeItem(LS_PREFIX + ref.slice(3));
    }
  } catch (err) {
    logger.warn(TAG, "photo delete failed", { err: String(err) });
  }
}

/** Data URL of a stored photo (null while loading / when missing). */
export function usePhotoUrl(ref: string | null): string | null {
  const [state, setState] = useState<{ ref: string | null; url: string | null }>(() => ({ ref, url: ref ? (cache.get(ref) ?? null) : null }));
  useEffect(() => {
    if (!ref) return;
    let alive = true;
    void readPhotoData(ref).then((url) => {
      if (alive) setState({ ref, url });
    });
    return () => {
      alive = false;
    };
  }, [ref]);
  if (!ref) return null;
  return state.ref === ref ? state.url : (cache.get(ref) ?? null);
}
