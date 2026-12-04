/**
 * Optional craft photo (mobile `CreationPhotoFlow`), in this order:
 *
 *   photo picked → local quality check → face redaction (TODO, as mobile) → re-encode as JPEG ≤1024px (drops EXIF /
 *   location) → save on device → parent upload permission → upload → moderation → noticing
 *
 * Upload / moderation / noticing are development stand-ins exactly like mobile (nothing leaves the device).
 * AI is an extra: any failure leaves the creation and its photo saved.
 */
import { getLanguage } from "../../kid/i18n";
import { logger } from "../../lib/logger";
import { findActivity } from "./catalog";
import type { Creation } from "./model";
import { CraftNoticingRules, decideUpload, mockAnalyzeCreation, noticingOutcomeFrom, type NoticingOutcome, type UploadDecision } from "./noticing";
import { checkPhotoQuality, fitWithin, LUMA_MAX_SIDE, rgbaToLuma, type PhotoQuality } from "./photoQuality";
import { deletePhotoData, PhotoStorageFullError, savePhotoData } from "./photoStorage";
import { ActivitiesSaves, activitiesStore, updateSave } from "./store";

const TAG = "activities-photo";
/** Saved photo size (the brief asks for ~1024px; mobile keeps 1600px files on the device). */
export const PHOTO_MAX_SIDE = 1024;
const JPEG_QUALITY = 0.82;

export type SavePhotoResult =
  | { kind: "TryAgain"; quality: PhotoQuality }
  | { kind: "CouldNotSave"; storageFull: boolean }
  | { kind: "Saved"; creation: Creation; upload: UploadDecision };

/** Decodes the file (browsers apply the EXIF orientation when drawing). Null when unreadable. */
async function decode(file: File): Promise<HTMLImageElement | null> {
  const url = URL.createObjectURL(file);
  try {
    const image = new Image();
    image.decoding = "async";
    image.src = url;
    await image.decode();
    return image.naturalWidth > 0 ? image : null;
  } catch (err) {
    logger.warn(TAG, "photo decode failed", { err: String(err) });
    return null;
  } finally {
    URL.revokeObjectURL(url);
  }
}

function draw(image: HTMLImageElement, maxSide: number): HTMLCanvasElement | null {
  const { width, height } = fitWithin(image.naturalWidth, image.naturalHeight, maxSide);
  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext("2d");
  if (!ctx) return null;
  ctx.fillStyle = "#fff"; // transparent PNGs → white, like a JPEG re-encode on device
  ctx.fillRect(0, 0, width, height);
  ctx.drawImage(image, 0, 0, width, height);
  return canvas;
}

/** Placeholder: returns the photo unchanged. TODO(privacy): on-device face blur before any real uploader (as mobile). */
function redactFaces(canvas: HTMLCanvasElement): HTMLCanvasElement {
  return canvas;
}

/** Steps 1–5: check, redact, strip metadata (re-encode), save on the device. Decides whether noticing may run. */
export async function savePhoto(creationId: string, file: File): Promise<SavePhotoResult> {
  const image = await decode(file);
  if (!image) return { kind: "TryAgain", quality: "Invalid" };
  const small = draw(image, LUMA_MAX_SIDE);
  const smallCtx = small?.getContext("2d");
  const quality = small && smallCtx ? checkPhotoQuality(rgbaToLuma(smallCtx.getImageData(0, 0, small.width, small.height).data, small.width, small.height)) : "Invalid";
  if (quality !== "Ok") return { kind: "TryAgain", quality };

  const full = draw(image, PHOTO_MAX_SIDE);
  if (!full) return { kind: "TryAgain", quality: "Invalid" };
  const dataUrl = redactFaces(full).toDataURL("image/jpeg", JPEG_QUALITY);
  if (!dataUrl.startsWith("data:image/jpeg")) return { kind: "TryAgain", quality: "Invalid" };

  let ref: string;
  try {
    ref = await savePhotoData(`${creationId}-${Date.now()}`, dataUrl);
  } catch (err) {
    const storageFull = err instanceof PhotoStorageFullError;
    logger.warn(TAG, "photo save failed", { storageFull, err: String(err) });
    return { kind: "CouldNotSave", storageFull };
  }

  const save = activitiesStore().get();
  const previous = ActivitiesSaves.creation(save, creationId);
  if (!previous) {
    await deletePhotoData(ref);
    return { kind: "CouldNotSave", storageFull: false };
  }
  const decision = decideUpload(save.settings.uploadPermission);
  const next = updateSave((s) =>
    ActivitiesSaves.updateCreation(s, creationId, (c) => ({
      ...c,
      photoUri: ref,
      observations: [],
      photoLooksUnrelated: false,
      moderationStatus: "NotChecked",
      aiStatus: decision === "NotAllowed" ? "Skipped" : "NotRequested",
    })),
  );
  if (previous.photoUri && previous.photoUri !== ref) await deletePhotoData(previous.photoUri);
  const creation = ActivitiesSaves.creation(next, creationId);
  if (!creation) return { kind: "CouldNotSave", storageFull: false };
  return { kind: "Saved", creation, upload: decision };
}

/** A grown-up said no (or the gate was closed): keep the photo, skip noticing. */
export function skipNoticing(creationId: string): void {
  updateSave((s) => ActivitiesSaves.updateCreation(s, creationId, (c) => ({ ...c, aiStatus: "Skipped" })));
}

/** Steps 6–8: upload → moderation → noticing. Every failure ends in a saved creation. */
export async function notice(creationId: string): Promise<NoticingOutcome> {
  const creation = ActivitiesSaves.creation(activitiesStore().get(), creationId);
  const activity = creation ? findActivity(creation.activityId) : null;
  if (!creation || !activity) return { kind: "CouldNotLook" };
  if (!creation.photoUri) return { kind: "SavedWithoutLooking" };
  updateSave((s) => ActivitiesSaves.updateCreation(s, creationId, (c) => ({ ...c, aiStatus: "Processing" })));
  try {
    // Development uploader + moderation: nothing leaves the device and everything is "safe".
    // TODO(backend): authenticated upload to a craft-photo endpoint, image moderation, vision model (same TODOs as mobile).
    const result = await mockAnalyzeCreation(activity, getLanguage());
    const accepted = CraftNoticingRules.acceptAsCraft(result.relatedConfidence);
    const next = updateSave((s) =>
      ActivitiesSaves.updateCreation(s, creationId, (c) => ({
        ...c,
        moderationStatus: "Safe",
        aiStatus: "Completed",
        photoLooksUnrelated: !accepted,
        observations: accepted ? CraftNoticingRules.safeObservations(result.observations) : [],
      })),
    );
    const updated = ActivitiesSaves.creation(next, creationId);
    return updated ? noticingOutcomeFrom(updated) : { kind: "CouldNotLook" };
  } catch (err) {
    logger.warn(TAG, "noticing failed", { err: String(err) });
    updateSave((s) => ActivitiesSaves.updateCreation(s, creationId, (c) => ({ ...c, aiStatus: "Failed" })));
    return { kind: "CouldNotLook" };
  }
}

/** Deletes a creation and its photo. */
export async function deleteCreation(creationId: string): Promise<void> {
  const photo = ActivitiesSaves.creation(activitiesStore().get(), creationId)?.photoUri;
  updateSave((s) => ActivitiesSaves.deleteCreation(s, creationId));
  if (photo) await deletePhotoData(photo);
}

/** Grown-up control: delete every craft photo from the device. */
export async function deleteAllPhotos(): Promise<void> {
  const refs = activitiesStore()
    .get()
    .creations.map((c) => c.photoUri)
    .filter((r): r is string => !!r);
  updateSave(ActivitiesSaves.clearAllPhotos);
  await Promise.all(refs.map(deletePhotoData));
}
