package com.tamixa.ui.edu

/**
 * Switches for interactive-story features. Off = the code stays (for a later idea) but the app behaves as a plain
 * narrated story: tapping an interactive story just plays its narration.
 */
object InteractiveFeatures {
    /**
     * Question popups, learning questions (கற்றுக்கொள்ளலாம், replies, danger scenes, stars), Tamixa's doubts and hints,
     * and picture-book scene pictures. Off: interactive stories play their normal narration from start to end.
     */
    const val INTERACTIVE_PLAYBACK = true

    /** Story intro with character selection ("play as …"). Off: stories open the player straight away. */
    const val CHARACTER_SELECTION = true

    /** "Play the story" tile and its tap-in-the-picture playback. Off: the tile is hidden. */
    const val PLAY_THE_STORY = true
}
