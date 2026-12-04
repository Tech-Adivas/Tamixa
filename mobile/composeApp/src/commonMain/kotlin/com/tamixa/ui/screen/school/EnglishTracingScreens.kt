package com.tamixa.ui.screen.school

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.tamixa.school.EnglishTracingLessons
import com.tamixa.school.EnglishTracingSession
import com.tamixa.ui.strings.SchoolStrings

/*
 * Class 1 → English → Topic 2 "Let's practise writing": the Tamil handwriting screens (TamilTracingScreens.kt) with
 * the English letters — 26 capital and 26 small letters, each its own Watch → Trace lesson. Ticks last for the app
 * session only (no saved progress yet).
 */

/** The 52 letters in two sections: Capital letters, Small letters. */
@Composable
fun EnglishTracingLettersScreen(onBack: () -> Unit, onOpenLetter: (String) -> Unit) {
    val completed by EnglishTracingSession.completed.collectAsState()
    TracingLetterGrid(
        sections = listOf(
            TracingLetterSection(SchoolStrings.capitalLetters(), EnglishTracingLessons.CAPITALS),
            TracingLetterSection(SchoolStrings.smallLetters(), EnglishTracingLessons.SMALL),
        ),
        perRow = 4,
        isAvailable = { true },
        isCompleted = { it in completed },
        onBack = onBack,
        onOpenLetter = onOpenLetter,
    )
}

/** One English letter's Watch → Trace lesson. */
@Composable
fun EnglishTracingScreen(letter: String, onBack: () -> Unit, onLetters: () -> Unit) {
    TracingLessonScreen(letter, onCompleted = { EnglishTracingSession.markCompleted(letter) }, onBack = onBack, onLetters = onLetters)
}
