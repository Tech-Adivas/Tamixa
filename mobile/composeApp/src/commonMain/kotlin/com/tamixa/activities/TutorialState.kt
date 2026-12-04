package com.tamixa.activities

/**
 * Tutorial player state. The child sets the pace: only [iDidIt] moves forward. Media events ([onClipLoopFinished])
 * and replays never change the step — there is deliberately no timer-driven advance.
 */
data class TutorialState(
    val stepCount: Int,
    val currentStep: Int = 0,
    /** Bumped by "Show Me Again" to restart the animation from the beginning. */
    val replayToken: Int = 0,
    val paused: Boolean = false,
    val finished: Boolean = false,
) {
    init {
        require(stepCount > 0) { "An activity needs at least one step" }
    }

    val stepNumber: Int get() = currentStep + 1
    val isFirst: Boolean get() = currentStep == 0
    val isLast: Boolean get() = currentStep == stepCount - 1
    /** Progress bar fill: the step on screen counts as reached. */
    val progress: Float get() = stepNumber.toFloat() / stepCount

    /** "I Did It!": next step, or [finished] after the last one. */
    fun iDidIt(): TutorialState =
        if (finished) this
        else if (isLast) copy(finished = true, paused = false)
        else copy(currentStep = currentStep + 1, paused = false, replayToken = 0)

    fun previous(): TutorialState =
        if (isFirst || finished) this else copy(currentStep = currentStep - 1, paused = false, replayToken = 0)

    fun replay(): TutorialState = copy(replayToken = replayToken + 1, paused = false)

    fun togglePause(): TutorialState = copy(paused = !paused)

    /** A clip/animation loop ended. Clips loop; the step stays until the child taps "I Did It!". */
    fun onClipLoopFinished(): TutorialState = this

    companion object {
        fun resume(stepCount: Int, savedStep: Int): TutorialState =
            TutorialState(stepCount = stepCount, currentStep = savedStep.coerceIn(0, stepCount - 1))
    }
}
