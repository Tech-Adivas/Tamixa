package com.tamixa.school

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** English matching: course shape, readiness when pictures are missing, and the shared board rules. */
class EnglishMatchingTest {

    private val course = EnglishMatching.course

    /** Letters A–Z; [pictures] words per letter (X gets 2, like the real content). */
    private fun lesson(pictures: (String) -> Int = { if (it == "X") 2 else 5 }) = VowelLesson(
        id = "test", grade = 1, subject = "english", title = "t",
        vowels = ('A'..'Z').map { c ->
            val l = c.toString()
            Vowel(l, l.lowercase(), "Let's learn '$l'", words = (1..pictures(l)).map { VowelWord("$l word $it", image = "images/${l.lowercase()}/$it.webp") })
        },
    )

    @Test
    fun thirteen_pair_levels_then_revision() {
        assertEquals(14, course.count)
        assertEquals(listOf("A", "B"), course.lettersOf(1))
        assertEquals(listOf("Y", "Z"), course.lettersOf(13))
        assertEquals(null, course.lettersOf(14))
        assertEquals(('A'..'Z').map { it.toString() }, course.pairs.flatten())
    }

    @Test
    fun revision_uses_only_ready_letters_in_pairs() {
        val ready = listOf("A", "B", "C", "D", "E")
        val level = course.level(course.revisionLevel, Random(3), revisionLetters = ready)
        assertTrue(level.isRevision)
        assertEquals(2, level.rounds.size, "five ready letters → two full rounds")
        assertTrue(level.rounds.all { it.size == 2 && it.all { l -> l in ready } })
        val full = course.level(course.revisionLevel, Random(3))
        assertEquals(6, full.rounds.size)
    }

    @Test
    fun levels_wait_for_their_pictures() {
        // Pictures only for A–K (L has one picture, M–Z none).
        val partial = lesson { l -> when { l < "L" -> 3; l == "L" -> 1; else -> 0 } }
        assertTrue(EnglishMatching.isLevelReady(partial, 1)) // A B
        assertTrue(EnglishMatching.isLevelReady(partial, 5)) // I J
        assertFalse(EnglishMatching.isLevelReady(partial, 6)) // K L: L has one picture
        assertFalse(EnglishMatching.isLevelReady(partial, 13)) // Y Z
        assertTrue(EnglishMatching.isLevelReady(partial, course.revisionLevel))
        assertEquals(('A'..'K').map { it.toString() }, EnglishMatching.readyLetters(partial))

        val none = lesson { 0 }
        assertFalse(EnglishMatching.isLevelReady(none, course.revisionLevel))
    }

    @Test
    fun board_plays_with_english_letters() {
        val game = MatchingGameState(course.level(12, Random(1)), lesson(), Random(1)) // W X
        val round = game.round
        assertEquals(listOf("W", "X"), round.letters.map { it.letter })
        assertEquals(5, round.pictures.size, "X has only two pictures")
        val x = round.pictures.first { it.letter == "X" }
        assertEquals(ConnectResult.Wrong, game.connect("W", x.id))
        assertEquals(ConnectResult.Correct, game.connect("X", x.id))
        round.pictures.filter { it.id !in game.matches }.forEach { game.connect(it.letter, it.id) }
        assertTrue(game.isLevelComplete)
    }

    @Test
    fun tamil_levels_unchanged() {
        assertEquals(7, MatchingCourse.TamilVowels.count)
        assertEquals(MatchingLevel.COUNT, MatchingCourse.TamilVowels.count)
        assertEquals(listOf(listOf("அ", "ஆ")), MatchingLevel.forNumber(1).rounds)
        val revision = MatchingLevel.forNumber(7, Random(5))
        assertEquals(6, revision.rounds.size)
        assertEquals(MatchingLevel.FIXED_PAIRS.flatten().sorted(), revision.letters.sorted())
    }
}
