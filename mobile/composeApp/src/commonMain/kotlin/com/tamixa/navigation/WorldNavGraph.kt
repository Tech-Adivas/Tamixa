package com.tamixa.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tamixa.ui.navigation.Screen
import com.tamixa.ui.screen.world.WorldGlobeScreen
import com.tamixa.ui.screen.world.WorldQuizScreen
import org.koin.compose.koinInject

/** Home → General Knowledge → World: the globe, then a continent's quiz. */
internal fun NavGraphBuilder.worldGraph(navController: NavController) {
    composable(Screen.WorldGlobe.route) {
        WorldGlobeScreen(
            repository = koinInject(),
            onBack = { navController.popBackStack() },
            onStartQuiz = { continent -> navController.navigate(Screen.WorldQuiz.with(continent.id)) },
        )
    }
    composable(Screen.WorldQuiz.route, arguments = listOf(navArgument("continent") { type = NavType.StringType })) { entry ->
        WorldQuizScreen(
            continentId = entry.arguments?.getString("continent").orEmpty(),
            repository = koinInject(),
            onBack = { navController.popBackStack() },
        )
    }
}
