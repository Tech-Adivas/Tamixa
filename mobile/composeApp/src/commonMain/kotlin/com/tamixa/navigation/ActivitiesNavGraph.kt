package com.tamixa.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tamixa.activities.ActivitiesStore
import com.tamixa.activities.ActivityAnalytics
import com.tamixa.activities.ActivityCatalog
import com.tamixa.activities.ActivityCategory
import com.tamixa.activities.StepNarrator
import com.tamixa.activities.photo.CreationPhotoFlow
import com.tamixa.ui.AppMessageNotifier
import com.tamixa.ui.navigation.Screen
import com.tamixa.ui.screen.activities.ActivitiesHomeActions
import com.tamixa.ui.screen.activities.ActivitiesHomeScreen
import com.tamixa.ui.screen.activities.ActivityCategoryScreen
import com.tamixa.ui.screen.activities.ActivityCompleteScreen
import com.tamixa.ui.screen.activities.ActivityDetailsScreen
import com.tamixa.ui.screen.activities.ActivityMaterialsScreen
import com.tamixa.ui.screen.activities.ActivityNoticingScreen
import com.tamixa.ui.screen.activities.ActivityPhotoScreen
import com.tamixa.ui.screen.activities.ActivitySettingsScreen
import com.tamixa.ui.screen.activities.ActivityTutorialScreen
import com.tamixa.ui.screen.activities.CreationDetailsScreen
import com.tamixa.ui.screen.activities.MyCreationsScreen
import com.tamixa.ui.screen.activities.NoticingActions
import org.koin.compose.koinInject

/**
 * Explore → Activities flow: Home → details → materials → tutorial → "You made it!" → optional photo → noticing,
 * plus My Creations and the grown-up settings. Screens get data/services; this file only decides where to go.
 */
internal fun NavGraphBuilder.activitiesGraph(navController: NavController) {
    val activityArg = listOf(navArgument("activityId") { type = NavType.StringType })
    val creationArgs = activityArg + navArgument("creationId") { type = NavType.StringType }

    composable(Screen.ActivitiesHome.route) {
        ActivitiesHomeScreen(
            store = koinInject(),
            actions = ActivitiesHomeActions(
                onBack = { navController.popBackStack() },
                onOpenActivity = { id -> navController.navigate(Screen.ActivityDetails.with(id)) },
                onContinue = { id -> navController.navigate(Screen.ActivityTutorial.with(id)) },
                onOpenCategory = { c -> navController.navigate(Screen.ActivitiesCategory.with(c.key)) },
                onMyCreations = { navController.navigate(Screen.MyCreations.route) { launchSingleTop = true } },
                onOpenCreation = { id -> navController.navigate(Screen.CreationDetails.with(id)) },
                onParentSettings = { navController.navigate(Screen.ActivitiesSettings.route) },
            ),
        )
    }
    composable(Screen.ActivitiesCategory.route, arguments = listOf(navArgument("category") { type = NavType.StringType })) { entry ->
        val category = ActivityCategory.fromKey(entry.arguments?.getString("category"))
        if (category == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
            return@composable
        }
        ActivityCategoryScreen(
            category = category,
            onBack = { navController.popBackStack() },
            onOpenActivity = { id -> navController.navigate(Screen.ActivityDetails.with(id)) },
        )
    }
    composable(Screen.ActivitiesSettings.route) {
        val notifier: AppMessageNotifier = koinInject()
        ActivitySettingsScreen(
            store = koinInject(),
            flow = koinInject(),
            onBack = { navController.popBackStack() },
            onMessage = { notifier.show(it, tag = "activities_settings") },
        )
    }
    composable(Screen.ActivityDetails.route, arguments = activityArg) { entry ->
        val activity = ActivityCatalog.find(entry.arguments?.getString("activityId").orEmpty())
        if (activity == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
            return@composable
        }
        ActivityDetailsScreen(
            activity = activity,
            analytics = koinInject(),
            onBack = { navController.popBackStack() },
            onStart = { navController.navigate(Screen.ActivityMaterials.with(activity.id)) },
        )
    }
    composable(Screen.ActivityMaterials.route, arguments = activityArg) { entry ->
        val activity = ActivityCatalog.find(entry.arguments?.getString("activityId").orEmpty())
        if (activity == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
            return@composable
        }
        ActivityMaterialsScreen(
            activity = activity,
            analytics = koinInject(),
            onBack = { navController.popBackStack() },
            onReady = { navController.navigate(Screen.ActivityTutorial.with(activity.id)) },
            onChooseAnother = { navController.goToActivitiesHome() },
        )
    }
    composable(Screen.ActivityTutorial.route, arguments = activityArg) { entry ->
        val activity = ActivityCatalog.find(entry.arguments?.getString("activityId").orEmpty())
        if (activity == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
            return@composable
        }
        ActivityTutorialScreen(
            activity = activity,
            store = koinInject(),
            narrator = koinInject<StepNarrator>(),
            analytics = koinInject<ActivityAnalytics>(),
            onClose = { navController.popBackStack() },
            onFinished = { creationId ->
                // The tutorial (and details/materials) leave the back stack: Back from "You made it!" goes to Activities.
                if (!navController.popBackStack(Screen.ActivitiesHome.route, inclusive = false)) {
                    navController.popBackStack(Screen.ActivityTutorial.route, inclusive = true)
                }
                navController.navigate(Screen.ActivityComplete.with(activity.id, creationId))
            },
        )
    }
    composable(Screen.ActivityComplete.route, arguments = creationArgs) { entry ->
        val activity = ActivityCatalog.find(entry.arguments?.getString("activityId").orEmpty())
        val creationId = entry.arguments?.getString("creationId").orEmpty()
        if (activity == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
            return@composable
        }
        ActivityCompleteScreen(
            activity = activity,
            onSaveToCreations = {
                navController.navigate(Screen.MyCreations.route) {
                    popUpTo(Screen.ActivityComplete.route) { inclusive = true }
                    launchSingleTop = true
                }
            },
            onShowCreation = {
                navController.navigate(Screen.ActivityPhoto.with(activity.id, creationId)) {
                    popUpTo(Screen.ActivityComplete.route) { inclusive = true }
                }
            },
            onClose = { navController.popBackStack() },
        )
    }
    composable(Screen.ActivityPhoto.route, arguments = creationArgs) { entry ->
        val store: ActivitiesStore = koinInject()
        LaunchedEffect(Unit) { store.load() }
        val save by store.save.collectAsState()
        val activity = ActivityCatalog.find(entry.arguments?.getString("activityId").orEmpty())
        val creation = save.creation(entry.arguments?.getString("creationId").orEmpty())
        if (activity == null || creation == null) return@composable
        ActivityPhotoScreen(
            creation = creation,
            activity = activity,
            flow = koinInject<CreationPhotoFlow>(),
            analytics = koinInject(),
            onNoticing = {
                navController.navigate(Screen.ActivityNoticing.with(activity.id, creation.id)) {
                    popUpTo(Screen.ActivityPhoto.route) { inclusive = true }
                }
            },
            onSkip = { navController.openMyCreations(replacing = Screen.ActivityPhoto.route) },
            onBack = { navController.popBackStack() },
        )
    }
    composable(Screen.ActivityNoticing.route, arguments = creationArgs) { entry ->
        val activityId = entry.arguments?.getString("activityId").orEmpty()
        val creationId = entry.arguments?.getString("creationId").orEmpty()
        val store: ActivitiesStore = koinInject()
        LaunchedEffect(Unit) { store.load() }
        ActivityNoticingScreen(
            creationId = creationId,
            store = store,
            flow = koinInject(),
            narrator = koinInject(),
            analytics = koinInject(),
            actions = NoticingActions(
                onMyCreations = { navController.openMyCreations(replacing = Screen.ActivityNoticing.route) },
                onMakeAnother = { navController.goToActivitiesHome() },
                onTakeAnotherPhoto = {
                    navController.navigate(Screen.ActivityPhoto.with(activityId, creationId)) {
                        popUpTo(Screen.ActivityNoticing.route) { inclusive = true }
                    }
                },
                onTryLater = { navController.goToActivitiesHome() },
            ),
        )
    }
    composable(Screen.MyCreations.route) {
        MyCreationsScreen(
            store = koinInject(),
            onBack = { navController.popBackStack() },
            onOpenCreation = { id -> navController.navigate(Screen.CreationDetails.with(id)) },
            onMakeSomething = { navController.goToActivitiesHome() },
        )
    }
    composable(Screen.CreationDetails.route, arguments = listOf(navArgument("creationId") { type = NavType.StringType })) { entry ->
        val creationId = entry.arguments?.getString("creationId").orEmpty()
        val store: ActivitiesStore = koinInject()
        LaunchedEffect(Unit) { store.load() }
        CreationDetailsScreen(
            creationId = creationId,
            store = store,
            flow = koinInject(),
            onBack = { navController.popBackStack() },
            onAddPhoto = {
                store.save.value.creation(creationId)?.let { navController.navigate(Screen.ActivityPhoto.with(it.activityId, creationId)) }
            },
            onMakeAgain = { id -> navController.navigate(Screen.ActivityDetails.with(id)) },
        )
    }
}

/** Back to Activities Home if it is on the back stack, otherwise open it. */
private fun NavController.goToActivitiesHome() {
    if (!popBackStack(Screen.ActivitiesHome.route, inclusive = false)) navigate(Screen.ActivitiesHome.route)
}

/** Opens My Creations in place of [replacing] (so Back does not return to a finished photo step). */
private fun NavController.openMyCreations(replacing: String) {
    navigate(Screen.MyCreations.route) {
        popUpTo(replacing) { inclusive = true }
        launchSingleTop = true
    }
}
