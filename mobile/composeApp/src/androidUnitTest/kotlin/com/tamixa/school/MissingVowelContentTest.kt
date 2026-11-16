package com.tamixa.school

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks the Topic 4 lesson data: correct Tamil splits, the level's vowels, answer tiles, and pictures that exist. */
class MissingVowelContentTest {

    private val folder = File("src/commonMain/composeResources/files/learning/tamil/uyir_eluthukkal")
    private val lesson = MissingVowelContent.parse(File(folder, "missing_vowel.json").readText())

    @Test
    fun every_word_is_its_vowel_plus_the_rest() {
        lesson.levels.flatMap { it.items }.forEach { item ->
            assertTrue(item.isConsistent, "${item.word} != ${item.vowel} + ${item.rest}")
        }
    }

    @Test
    fun there_are_six_levels_in_order() {
        assertEquals((1..MatchingLevel.FIXED_PAIRS.size).toList(), lesson.levels.map { it.level })
    }

    @Test
    fun levels_follow_the_vowel_pairs_with_five_pictures_per_vowel() {
        lesson.levels.forEach { level ->
            assertEquals(MatchingLevel.FIXED_PAIRS[level.level - 1], level.vowels, "level ${level.level}")
            // Five Topic 1 words per vowel, except ஔ which has only two (so Level 6 has 7 pictures).
            level.vowels.forEach { v ->
                assertEquals(if (v == "ஔ") 2 else 5, level.items.count { it.vowel == v }, "level ${level.level} $v")
            }
            assertEquals(level.items.size, level.items.map { it.word }.toSet().size, "no repeated words")
            assertEquals(level.items.map { it.word }.toSet(), level.playable.toSet(), "every picture is a question")
            assertTrue(level.choices.containsAll(level.vowels), "tiles must include the level's vowels")
            assertEquals(3, level.choices.size)
            assertTrue(level.playable.all { w -> level.items.any { it.word == w } }, "playable words must be items")
        }
    }

    @Test
    fun pictures_exist() {
        lesson.levels.flatMap { it.items }.forEach { assertTrue(File(folder, it.image).exists(), it.image) }
    }
}
