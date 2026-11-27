package com.tamixa.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.tamixa.ui.navigation.Screen
import com.tamixa.ui.screen.family.MyFamilyDestination
import com.tamixa.ui.screen.family.MyFamilyScreen

/** My Family (Home "Family Circle"): voice and avatar creation, moral stories, Play the Story, two upcoming slots. */
internal fun NavGraphBuilder.familyGraph(navController: NavController) {
    composable(Screen.MyFamily.route) {
        MyFamilyScreen(
            onBack = { navController.popBackStack() },
            onOpen = { destination ->
                when (destination) {
                    MyFamilyDestination.VoiceCreation -> navController.navigate(Screen.VoiceUpload.route)
                    MyFamilyDestination.AvatarCreation -> navController.navigate(Screen.AvatarUpload.route)
                    MyFamilyDestination.MoralStories -> navController.navigate(Screen.Library.withHub(Screen.Library.HUB_BROWSE))
                    MyFamilyDestination.PlayTheStory ->
                        if (com.tamixa.ui.edu.InteractiveFeatures.PLAY_THE_STORY) {
                            navController.navigate(Screen.Library.withHub(Screen.Library.HUB_PLAY_THE_STORY))
                        } else {
                            navController.navigate(Screen.Library.withHub(Screen.Library.HUB_LEARN_WITH_TAMIXA))
                        }
                    MyFamilyDestination.ComingSoon -> Unit
                }
            },
        )
    }
}
