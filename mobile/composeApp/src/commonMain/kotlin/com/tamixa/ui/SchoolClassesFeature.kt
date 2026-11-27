package com.tamixa.ui

import com.tamixa.ui.screen.HomeDestination

/**
 * Switch for கற்போம் (the Class 1 Tamil and English classes). Off (2026-11-27, product decision): its Home buttons
 * are hidden and its route is never opened. The code and content stay so the classes can be turned on again by
 * setting [ENABLED] to true.
 */
object SchoolClassesFeature {
    const val ENABLED = false

    /** True when [destination] opens the classes and they are off, so its button should not be shown. */
    fun hides(destination: HomeDestination): Boolean = !ENABLED && destination == HomeDestination.SchoolClasses
}
