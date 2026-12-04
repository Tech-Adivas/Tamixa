package com.tamixa.activities.noticing

import com.tamixa.activities.CraftObservation

/**
 * What the noticing model may return: how likely the photo shows this craft, and visible details only.
 * It never returns scores, grades, effort, feelings, skill level, bonus ideas or tips — those are not in this type,
 * and bonus ideas / maker tips come from authored activity data.
 */
data class CraftObservationResult(
    val relatedConfidence: Float,
    val observations: List<CraftObservation>,
)

/** How the app reads [CraftObservationResult.relatedConfidence]. Never a hard yes/no from the model. */
enum class PhotoRelation { Related, Unsure, PossiblyUnrelated }

object CraftNoticingRules {
    const val RELATED_AT = 0.70f
    const val UNRELATED_BELOW = 0.25f
    const val MAX_OBSERVATIONS = 2
    /** Observations below this are not trustworthy enough to say to a child. */
    const val MIN_OBSERVATION_CONFIDENCE = 0.6f

    fun relation(confidence: Float): PhotoRelation = when {
        confidence >= RELATED_AT -> PhotoRelation.Related
        confidence >= UNRELATED_BELOW -> PhotoRelation.Unsure
        else -> PhotoRelation.PossiblyUnrelated
    }

    /** When uncertain, accept: only a clearly low confidence asks the child for another photo. */
    fun acceptAsCraft(confidence: Float): Boolean = relation(confidence) != PhotoRelation.PossiblyUnrelated

    /**
     * Judging, comparing or person-describing language. An observation containing any of these is dropped, so even a
     * misbehaving model cannot grade the child or describe them instead of their craft.
     */
    private val blocked = listOf(
        "score", "grade", "accura", "percent", "%", "wrong", "bad", "fail", "poor", "incorrect", "mistake",
        "better", "worse", "perfect", "best", "worst", "messy", "ugly", "sloppy", "neat",
        "hard work", "worked", "effort", "talent", "skill", "clever", "smart", "proud", "happy", "sad",
        "face", "person", "child", "kid", "boy", "girl", "hand", "finger", "skin", "selfie", "people",
    )

    /** At most two trustworthy, visible-only observations, most confident first. Empty means "What a creation!". */
    fun safeObservations(observations: List<CraftObservation>): List<CraftObservation> =
        observations
            .asSequence()
            .map { it.copy(feature = it.feature.trim().trimEnd('.', '!')) }
            .filter { it.confidence >= MIN_OBSERVATION_CONFIDENCE && it.feature.length in 3..80 }
            .filter { obs -> val f = obs.feature.lowercase(); blocked.none { it in f } }
            .distinctBy { it.feature.lowercase() }
            .sortedByDescending { it.confidence }
            .take(MAX_OBSERVATIONS)
            .toList()
}
