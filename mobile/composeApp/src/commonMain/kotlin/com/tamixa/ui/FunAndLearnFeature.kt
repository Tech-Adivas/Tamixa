package com.tamixa.ui

import com.tamixa.ui.screen.HomeDestination

/**
 * Switch for the Fun & Learn section: riddles, tongue twisters, Thirukkural, proverbs, brain teasers, "Do you know?"
 * and rhymes. Off (2026-11-25, product decision): its tiles, bottom-bar tab and Home banners are hidden, its data is
 * not loaded, and its routes go straight back. The code stays so the section can be turned on again by setting
 * [ENABLED] to true.
 */
object FunAndLearnFeature {
    const val ENABLED = false

    /** Home buttons that only lead into Fun & Learn. */
    private val homeDestinations = setOf(
        HomeDestination.Riddles,
        HomeDestination.TongueTwisters,
        HomeDestination.BrainTeasers,
        HomeDestination.Proverbs,
        HomeDestination.Thirukkural,
        HomeDestination.Rhymes,
        HomeDestination.DailyDiscovery,
        HomeDestination.DailyChallenge,
        HomeDestination.AllCategories,
    )

    /** True when [destination] belongs to Fun & Learn and the section is off, so its button should not be shown. */
    fun hides(destination: HomeDestination): Boolean = !ENABLED && destination in homeDestinations
}
