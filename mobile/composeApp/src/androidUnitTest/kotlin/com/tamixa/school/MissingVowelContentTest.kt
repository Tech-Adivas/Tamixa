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
    fun levels_follow_the_vowel_pairs_with_ten_pictures_five_per_vowel() {
        lesson.levels.forEach { level ->
            assertEquals(MatchingLevel.FIXED_PAIRS[level.level - 1], level.vowels, "level ${level.level}")
            assertEquals(10, level.items.size, "level ${level.level}")
            level.vowels.forEach { v -> assertEquals(5, level.items.count { it.vowel == v }, "level ${level.level} $v") }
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
