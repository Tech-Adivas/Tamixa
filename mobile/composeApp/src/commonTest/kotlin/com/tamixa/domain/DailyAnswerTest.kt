package com.tamixa.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyAnswerTest {

    private val accepted = listOf("Sun", "The Sun", "சூரியன்")

    @Test
    fun matchesIgnoringCaseArticlesAndPunctuation() {
        assertTrue(DailyAnswer.matches("sun", accepted))
        assertTrue(DailyAnswer.matches("  The SUN! ", accepted))
        assertTrue(DailyAnswer.matches("a sun", accepted))
    }

    @Test
    fun matchesAnAnswerInsideAShortSentence() {
        assertTrue(DailyAnswer.matches("it is the sun", accepted))
    }

    @Test
    fun matchesTamilAnswers() {
        assertTrue(DailyAnswer.matches("சூரியன்", accepted))
        assertTrue(DailyAnswer.matches("சூரியன்.", accepted))
    }

    @Test
    fun rejectsWrongBlankAndPartialWords() {
        assertFalse(DailyAnswer.matches("moon", accepted))
        assertFalse(DailyAnswer.matches("   ", accepted))
        assertFalse(DailyAnswer.matches("sunflower", accepted))
    }
}
