package com.tamixa.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.tamixa.ui.edu.InteractiveFeatures
import com.tamixa.ui.navigation.Screen
import com.tamixa.ui.screen.storyarena.StoryArenaScreen

/**
 * Home கதைக்களம்: four choices, எதிர் புதிர் (Rashomon stories), கதையோடு விளையாடு (hands-on stories: fill a form,
 * dial a phone), சொல்லியடி (decision stories) and திரையாட்டம்.
 */
internal fun NavGraphBuilder.storyArenaGraph(navController: NavController) {
    composable(Screen.StoryArena.route) {
        // Same fallback as Home: while Play the story is switched off, both open Learn with Tamixa.
        val openHub: (String) -> Unit = { hub ->
            navController.navigate(
                Screen.Library.withHub(if (InteractiveFeatures.PLAY_THE_STORY) hub else Screen.Library.HUB_LEARN_WITH_TAMIXA),
            )
        }
        StoryArenaScreen(
            onBack = { navController.popBackStack() },
            onOpenRashomon = { openHub(Screen.Library.HUB_RASHOMON) },
            // Hands-on stories: the child fills a form, dials a phone, ... (marked "Learn with Tamixa" in Admin).
            onOpenPlayTheStory = { navController.navigate(Screen.Library.withHub(Screen.Library.HUB_LEARN_WITH_TAMIXA)) },
            // சொல்லியடி: decision stories (the child decides what happens).
            onOpenDecisions = { openHub(Screen.Library.HUB_PLAY_THE_STORY) },
            // திரையாட்டம்: its own category (coming soon until its first story).
            onOpenThiraiyattam = { openHub(Screen.Library.HUB_THIRAIYATTAM) },
            // கதை கேளு: Tamixa's storyteller stories.
            onOpenKathaiKelu = { openHub(Screen.Library.HUB_KATHAI_KELU) },
        )
    }
}
