package com.tamixa.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tamixa.discovery.ExploreLink
import com.tamixa.ui.navigation.Screen
import com.tamixa.ui.screen.discovery.DoYouKnowActions
import com.tamixa.ui.screen.discovery.DoYouKnowScreen
import com.tamixa.ui.screen.discovery.MyDiscoveriesScreen
import org.koin.compose.koinInject

/** Home → Do You Know? screens. Related links go to existing Explore / Activities routes (no duplicate pages). */
internal fun NavGraphBuilder.discoveryGraph(navController: NavController) {
    composable(Screen.DoYouKnow.route, arguments = listOf(navArgument("discoveryId") { type = NavType.StringType })) { entry ->
        if (!com.tamixa.ui.FunAndLearnFeature.ENABLED) { LaunchedEffect(Unit) { navController.popBackStack() }; return@composable }
        DoYouKnowScreen(
            discoveryId = entry.arguments?.getString("discoveryId").orEmpty(),
            repository = koinInject(),
            narrator = koinInject(),
            actions = DoYouKnowActions(
                onBack = { navController.popBackStack() },
                onExplore = { link -> navController.navigate(link.route()) },
                // The activity's details screen shows its full safety / adult-help panel before starting.
                onActivity = { id -> navController.navigate(Screen.ActivityDetails.with(id)) },
            ),
        )
    }
    composable(Screen.MyDiscoveries.route) {
        MyDiscoveriesScreen(
            repository = koinInject(),
            onBack = { navController.popBackStack() },
            onOpen = { id -> navController.navigate(Screen.DoYouKnow.with(id)) },
        )
    }
}

/** Existing destination for each Explore link key. */
internal fun ExploreLink.route(): String = when (this) {
    ExploreLink.Tales -> Screen.Library.withHub(Screen.Library.HUB_BROWSE)
    ExploreLink.Rhymes -> Screen.RhymesLibrary.route
    ExploreLink.LearnWithTamixa -> Screen.Library.withHub(Screen.Library.HUB_LEARN_SAFETY)
    ExploreLink.Activities -> Screen.ActivitiesHome.route
    ExploreLink.Games -> Screen.AllGames.route
    ExploreLink.DailyToday -> Screen.ShortContent.route
}
