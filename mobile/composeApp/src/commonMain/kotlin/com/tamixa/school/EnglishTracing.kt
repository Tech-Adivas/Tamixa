package com.tamixa.school

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * Class 1 English → Topic 2 "Let's practise writing": the same Watch → Trace lesson as the Tamil vowels, one lesson
 * per capital letter (A–Z) and per small letter (a–z). The dotted guide and the shape check come from the font, so
 * no stroke data is needed. Progress is kept in memory only for now (not saved on the device).
 */

object EnglishTracingLessons {
    val CAPITALS: List<String> = ('A'..'Z').map { it.toString() }
    val SMALL: List<String> = ('a'..'z').map { it.toString() }

    /** All 52 lessons: capitals first, then small letters (route index = position here). */
    val LETTERS: List<String> = CAPITALS + SMALL
}

/** Letters finished in this app session (cleared when the app process ends). */
object EnglishTracingSession {
    private val _completed = MutableStateFlow<Set<String>>(emptySet())
    val completed: StateFlow<Set<String>> = _completed

    fun markCompleted(letter: String) {
        _completed.value = _completed.value + letter
        com.tamixa.util.TamixaLog.i("EnglishTracing", "Handwriting practice finished: letter #${EnglishTracingLessons.LETTERS.indexOf(letter)}")
    }
}
