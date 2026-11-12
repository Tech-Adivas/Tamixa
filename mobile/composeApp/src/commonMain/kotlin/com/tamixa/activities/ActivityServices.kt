package com.tamixa.activities

import com.tamixa.analytics.AppAnalytics
import com.tamixa.platform.speakPlainText
import com.tamixa.platform.stopPlainTextSpeech

/** Funnel events for Activities (start, completion, abandonment step, photo opt-in, next craft). */
enum class ActivityEvent(val key: String) {
    ActivityOpened("activity_opened"),
    ActivityStarted("activity_started"),
    MaterialsCompleted("materials_completed"),
    TutorialStepCompleted("tutorial_step_completed"),
    /** Child left the tutorial before the end; [step] = where (abandonment step). */
    TutorialLeft("tutorial_left"),
    ActivityCompleted("activity_completed"),
    PhotoOptionShown("photo_option_shown"),
    PhotoTaken("photo_taken"),
    PhotoSkipped("photo_skipped"),
    CreationSaved("creation_saved"),
    AiFeedbackCompleted("ai_feedback_completed"),
    AiFeedbackFailed("ai_feedback_failed"),
    NextActivityStarted("next_activity_started"),
}

/** Never pass photos, observations or names: ids and step numbers only. */
fun interface ActivityAnalytics {
    fun track(event: ActivityEvent, activityId: String?, step: Int?)
}

fun ActivityAnalytics.track(event: ActivityEvent, activityId: String? = null) = track(event, activityId, null)

class AppActivityAnalytics(private val analytics: AppAnalytics) : ActivityAnalytics {
    override fun track(event: ActivityEvent, activityId: String?, step: Int?) = analytics.trackActivity(event.key, activityId, step)
}

/**
 * Speaks tutorial instructions. Today: the app's on-device TTS ([speakPlainText]).
 * Prerecorded voice-overs can replace it per step (e.g. a clip named "<step clip>_voice_<lang>") without UI changes.
 * Speaks only when asked — once when a step opens and on "Hear Again"; never on a loop.
 */
interface StepNarrator {
    fun speak(text: LocalizedText, languageCode: String)
    fun stop()
}

class TtsStepNarrator : StepNarrator {
    override fun speak(text: LocalizedText, languageCode: String) {
        speakPlainText(text.resolve(languageCode), text.languageFor(languageCode))
    }

    override fun stop() = stopPlainTextSpeech()
}
