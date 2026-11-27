package com.tamixa.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tamixa.ui.navigation.Screen
import com.tamixa.ui.screen.notes.DrawingsScreen
import com.tamixa.ui.screen.notes.NoteEditorScreen
import com.tamixa.ui.screen.notes.NotesHomeScreen
import com.tamixa.ui.screen.notes.NotesListScreen
import com.tamixa.ui.screen.notes.WhiteboardScreen
import org.koin.compose.koinInject

/** Notes tab: home (write / draw), typed notes, and the whiteboard with its drawings. */
internal fun NavGraphBuilder.notesGraph(navController: NavController) {
    composable(Screen.Notes.route) {
        NotesHomeScreen(
            repository = koinInject(),
            onWrite = { navController.navigate(Screen.NotesList.route) },
            onDraw = { navController.navigate(Screen.Drawings.route) },
            onOpenNote = { id -> navController.navigate(Screen.NoteEditor.with(id)) },
            onHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
            onLibrary = { navController.navigate(Screen.Library.withHub()) },
            onFunAndLearn = { navController.navigate(Screen.ShortContent.route) },
            onProfile = { navController.navigate(Screen.Profile.route) },
        )
    }
    composable(Screen.NotesList.route) {
        NotesListScreen(
            repository = koinInject(),
            onBack = { navController.popBackStack() },
            onOpen = { id -> navController.navigate(Screen.NoteEditor.with(id)) },
            onNew = { navController.navigate(Screen.NoteEditor.with(0L)) },
        )
    }
    composable(Screen.NoteEditor.route, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
        NoteEditorScreen(
            repository = koinInject(),
            noteId = entry.arguments?.getLong("id") ?: 0L,
            onBack = { navController.popBackStack() },
        )
    }
    composable(Screen.Drawings.route) {
        DrawingsScreen(
            repository = koinInject(),
            onBack = { navController.popBackStack() },
            onOpen = { id -> navController.navigate(Screen.Whiteboard.with(id)) },
            onNew = { navController.navigate(Screen.Whiteboard.with(0L)) },
        )
    }
    composable(Screen.Whiteboard.route, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
        WhiteboardScreen(
            repository = koinInject(),
            drawingId = entry.arguments?.getLong("id") ?: 0L,
            onBack = { navController.popBackStack() },
        )
    }
}
