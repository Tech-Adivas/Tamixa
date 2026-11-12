/**
 * Speaks tutorial instructions with the browser's speech synthesis (mobile `TtsStepNarrator` → on-device TTS).
 * Speaks only when asked — once when a step opens and on "Hear Again"; never on a loop. Also the funnel analytics
 * (mobile `ActivityAnalytics`): ids and step numbers only — never photos, observations or names.
 */
import type { Lang } from "../../kid/i18n";
import { logger } from "../../lib/logger";
import { languageFor, resolveL, type LText } from "./model";

const VOICE_LANG: Record<Lang, string> = { en: "en-IN", ta: "ta-IN", hi: "hi-IN", te: "te-IN", kn: "kn-IN", ml: "ml-IN" };

function synth(): SpeechSynthesis | null {
  return typeof window !== "undefined" && "speechSynthesis" in window ? window.speechSynthesis : null;
}

export const narrator = {
  speak(text: LText, lang: Lang): void {
    const s = synth();
    if (!s) return;
    try {
      s.cancel();
      const u = new SpeechSynthesisUtterance(resolveL(text, lang));
      u.lang = VOICE_LANG[languageFor(text, lang)];
      u.rate = 0.95;
      s.speak(u);
    } catch (err) {
      logger.warn("activities-narrator", "speak failed", { err: String(err) });
    }
  },
  stop(): void {
    try {
      synth()?.cancel();
    } catch (err) {
      logger.warn("activities-narrator", "stop failed", { err: String(err) });
    }
  },
};

export type ActivityEvent =
  | "activity_opened"
  | "activity_started"
  | "materials_completed"
  | "tutorial_step_completed"
  | "tutorial_left"
  | "activity_completed"
  | "photo_option_shown"
  | "photo_taken"
  | "photo_skipped"
  | "creation_saved"
  | "ai_feedback_completed"
  | "ai_feedback_failed"
  | "next_activity_started";

export function trackActivity(event: ActivityEvent, activityId?: string | null, step?: number | null): void {
  logger.info("activities-analytics", event, { activityId: activityId ?? null, step: step ?? null });
}
