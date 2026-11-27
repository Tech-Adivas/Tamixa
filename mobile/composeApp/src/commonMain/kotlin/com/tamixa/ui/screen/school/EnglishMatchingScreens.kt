package com.tamixa.ui.screen.school

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.school.EnglishMatching
import com.tamixa.school.EnglishMatchingSession
import com.tamixa.school.VowelLesson
import com.tamixa.school.VowelWord
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/*
 * Class 1 → English → match letters and pictures: the Tamil matching screens (VowelMatchingScreens.kt) running the
 * English course. Every level whose pictures are bundled is open (no saved unlock order yet); others show "Soon".
 */

@OptIn(ExperimentalResourceApi::class)
private val englishPicture: suspend (VowelWord) -> ImageBitmap? = { word ->
    runCatching { Res.readBytes(EnglishMatching.picturePath(word.image)).decodeToImageBitmap() }.getOrNull()
}

/** The 13 letter-pair levels + revision. */
@Composable
fun EnglishMatchingScreen(onBack: () -> Unit, onOpenLevel: (Int) -> Unit) {
    val lesson by produceState<VowelLesson?>(null) { value = EnglishMatching.lesson() }
    val completed by EnglishMatchingSession.completed.collectAsState()
    MatchingLevelList(
        course = EnglishMatching.course,
        isUnlocked = { true },
        isCompleted = { it in completed },
        isAvailable = { n -> lesson?.let { EnglishMatching.isLevelReady(it, n) } ?: false },
        onBack = onBack,
        onOpenLevel = onOpenLevel,
    )
}

/** One English level on the shared board. */
@Composable
fun EnglishMatchingLevelScreen(levelNumber: Int, onBack: () -> Unit, onLevels: () -> Unit, onNextLevel: (Int) -> Unit) {
    val lesson by produceState<VowelLesson?>(null) { value = EnglishMatching.lesson() }
    val loaded = lesson
    CompositionLocalProvider(LocalMatchPictureLoader provides englishPicture) {
        MatchingLevelHost(
            course = EnglishMatching.course,
            levelNumber = levelNumber,
            loadLesson = { EnglishMatching.lesson() },
            onLevelCompleted = { EnglishMatchingSession.markCompleted(levelNumber) },
            onBack = onBack,
            onLevels = onLevels,
            // Skip levels whose pictures are not in the app yet.
            onNextLevel = { next ->
                val target = if (loaded == null) next
                else (next..EnglishMatching.course.count).firstOrNull { EnglishMatching.isLevelReady(loaded, it) }
                if (target != null) onNextLevel(target) else onLevels()
            },
            revisionLetters = EnglishMatching::readyLetters,
        )
    }
}
