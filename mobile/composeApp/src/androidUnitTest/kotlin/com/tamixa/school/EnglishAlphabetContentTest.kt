package com.tamixa.school

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks the English alphabet data: letter pairs, words that start with their letter, and pictures that exist. */
class EnglishAlphabetContentTest {

    private val folder = File("src/commonMain/composeResources/files/learning/english/alphabet")
    private val lesson = EnglishAlphabetContent.parse(File(folder, "content.json").readText())

    @Test
    fun letters_are_in_alphabet_order_with_matching_cases() {
        lesson.letters.forEachIndexed { i, l ->
            assertEquals(('A' + i).toString(), l.upper, "letter ${i + 1}")
            assertEquals(l.upper.lowercase(), l.lower)
            assertEquals(l.lower, l.key)
            assertTrue(l.title.contains("'${l.upper}'"), "heading names the letter: ${l.title}")
        }
    }

    @Test
    fun letter_name_and_phonics_sound_are_both_given_and_different() {
        lesson.letters.forEach { l ->
            val sound = l.phonics?.sound.orEmpty()
            assertTrue(l.letterName.isNotBlank() && sound.isNotBlank(), "${l.upper}: name and sound")
            assertTrue(l.letterName != sound, "${l.upper}: name ${l.letterName} must not be taught as its sound")
        }
    }

    @Test
    fun words_start_with_their_letter_and_are_not_repeated() {
        lesson.letters.forEach { l ->
            assertTrue(l.words.size in 1..5, "${l.upper}: 1-5 words")
            l.words.forEach { assertTrue(it.word.startsWith(l.upper), "${it.word} starts with ${l.upper}") }
            assertEquals(l.words.size, l.words.map { it.word }.toSet().size, "${l.upper}: no repeats")
        }
    }

    @Test
    fun pictures_exist() {
        lesson.letters.flatMap { it.words }.forEach { assertTrue(File(folder, it.image).exists(), it.image) }
    }
}
