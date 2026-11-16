package com.tamixa.school

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MissingVowelGameTest {

    private fun item(word: String, vowel: String, rest: String) = MissingVowelItem(word, vowel, rest, image = "x.webp")

    private val level = MissingVowelLevel(
        level = 1,
        vowels = listOf("அ", "ஆ"),
        choices = listOf("அ", "ஆ", "இ"),
        items = listOf(
            item("அப்பளம்", "அ", "ப்பளம்"), item("ஆறு", "ஆ", "று"), item("அணில்", "அ", "ணில்"),
            item("ஆமை", "ஆ", "மை"), item("அம்மா", "அ", "ம்மா"), item("ஆடு", "ஆ", "டு"),
        ),
        playable = listOf("ஆடு"),
    )

    @Test
    fun starts_on_the_first_playable_picture() {
        val game = MissingVowelGame(level)
        assertEquals(5, game.selected)
        assertEquals("ஆடு", game.selectedItem?.word)
    }

    @Test
    fun pictures_not_yet_playable_cannot_be_selected() {
        val game = MissingVowelGame(level)
        assertFalse(game.select(0))
        assertEquals(5, game.selected)
    }

    @Test
    fun wrong_answer_is_not_counted_and_can_be_changed() {
        val game = MissingVowelGame(level)
        game.choose("அ")
        assertEquals(AnswerState.Wrong, game.check())
        assertTrue(game.completed.isEmpty())
        game.choose("ஆ")
        assertEquals(AnswerState.Idle, game.answer)
        assertEquals(AnswerState.Correct, game.check())
        assertEquals(listOf(5), game.completed.toList())
    }

    @Test
    fun check_without_a_letter_does_nothing() {
        val game = MissingVowelGame(level)
        assertEquals(AnswerState.Idle, game.check())
    }

    @Test
    fun letters_are_locked_after_a_correct_answer_and_next_needs_a_correct_answer() {
        val game = MissingVowelGame(level)
        assertFalse(game.next())
        game.choose("ஆ"); game.check()
        game.choose("இ")
        assertEquals("ஆ", game.chosen)
        assertFalse(game.next()) // only one playable question for now
    }

    @Test
    fun restart_clears_progress() {
        val game = MissingVowelGame(level)
        game.choose("ஆ"); game.check()
        game.restart()
        assertTrue(game.completed.isEmpty())
        assertNull(game.chosen)
        assertEquals(AnswerState.Idle, game.answer)
    }
}
