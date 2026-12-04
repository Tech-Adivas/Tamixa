package com.tamixa.school

import com.tamixa.game.tangram.FakeTangramPreferences
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VowelMatchingTest {

    private fun vowel(letter: String, key: String, count: Int) =
        Vowel(letter, key, "'$letter' அறிவோம்", words = (1..count).map { VowelWord("$letter$it", image = "images/$key/$it.webp") })

    private val lesson = VowelLesson(
        id = "t", grade = 1, subject = "tamil", title = "உயிரெழுத்துகள்",
        vowels = MatchingLevel.FIXED_PAIRS.flatten().mapIndexed { i, l -> vowel(l, "k$i", if (l == "ஔ") 2 else 5) },
    )

    private fun game(level: Int) = MatchingGameState(MatchingLevel.forNumber(level, Random(1)), lesson, Random(1))

    @Test
    fun level_has_three_pictures_per_letter_shuffled() {
        val g = game(1)
        assertEquals(listOf("அ", "ஆ"), g.round.letters.map { it.letter })
        assertEquals(6, g.round.pictures.size)
        assertEquals(3, g.round.pictures.count { it.letter == "அ" })
        assertEquals(6, g.round.pictures.map { it.id }.toSet().size)
    }

    @Test
    fun rare_vowel_uses_only_its_real_words() {
        val g = game(6)
        assertEquals(2, g.round.pictures.count { it.letter == "ஔ" })
        assertEquals(5, g.round.pictures.size)
    }

    @Test
    fun correct_is_kept_wrong_is_not() {
        val g = game(1)
        val a = g.round.pictures.first { it.letter == "அ" }
        assertEquals(ConnectResult.Wrong, g.connect("ஆ", a.id))
        assertFalse(a.id in g.matches)
        assertEquals(ConnectResult.Correct, g.connect("அ", a.id))
        assertEquals("அ", g.matches[a.id])
    }

    @Test
    fun one_letter_can_connect_many_pictures_but_a_picture_only_once() {
        val g = game(1)
        val aPictures = g.round.pictures.filter { it.letter == "அ" }
        aPictures.forEach { assertEquals(ConnectResult.Correct, g.connect("அ", it.id)) }
        assertEquals(3, g.matches.size)
        assertEquals(ConnectResult.AlreadyMatched, g.connect("அ", aPictures[0].id))
        assertEquals(3, g.matches.size)
    }

    @Test
    fun level_completes_after_all_matches_and_reset_clears() {
        val g = game(1)
        g.round.pictures.forEach { g.connect(it.letter, it.id) }
        assertTrue(g.isLevelComplete)
        g.resetRound()
        assertTrue(g.matches.isEmpty())
        assertFalse(g.isRoundComplete)
    }

    @Test
    fun revision_level_covers_all_twelve_vowels_in_six_rounds() {
        val g = game(MatchingLevel.REVISION_LEVEL)
        assertEquals(6, g.roundCount)
        assertEquals(12, g.level.letters.size)
        repeat(g.roundCount) { r ->
            g.round.pictures.forEach { g.connect(it.letter, it.id) }
            assertEquals(r == g.roundCount - 1, g.isLevelComplete)
            g.nextRound()
        }
    }

    @Test
    fun progress_unlocks_next_level_and_round_trips() {
        val p = VowelMatchingProgress().withCompleted(1).withCompleted(2)
        assertTrue(p.isUnlocked(3))
        assertFalse(p.isUnlocked(4))
        assertEquals(p, VowelMatchingProgress.decode(p.encode()))
        assertEquals(VowelMatchingProgress(), VowelMatchingProgress.decode("garbage"))
        assertEquals(MatchingLevel.COUNT, VowelMatchingProgress().withCompleted(MatchingLevel.COUNT).highestUnlocked)
    }

    @Test
    fun repository_persists_progress() = runTest {
        val prefs = FakeTangramPreferences()
        MatchingProgressRepository(prefs).markCompleted(1)
        val reopened = MatchingProgressRepository(prefs).load()
        assertTrue(reopened.isCompleted(1))
        assertTrue(reopened.isUnlocked(2))
    }
}
