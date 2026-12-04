package com.tamixa.game.worddetective

import com.tamixa.game.tangram.FakeTangramPreferences
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WordDetectiveCatalogTest {
    private val all = WordDetectiveCatalog.categories.flatMap { it.words }

    @Test
    fun tenWorldsWithTwelveWordsEach() {
        assertEquals(
            listOf("animals", "fruits", "birds", "ocean", "vehicles", "food", "nature", "body", "objects", "space"),
            WordDetectiveCatalog.categories.map { it.id },
        )
        WordDetectiveCatalog.categories.forEach { assertEquals(12, it.words.size, it.id) }
        assertEquals(all.size, all.map { it.id }.toSet().size, "word ids are unique")
    }

    @Test
    fun everyWordTokenisesInBothLanguagesAndFitsTheBiggestGrid() {
        all.forEach { w ->
            val en = EnglishTokenizer.tokens(w.en)
            val ta = TamilTokenizer.tokens(w.ta)
            assertNotNull(en, "en ${w.id}")
            assertNotNull(ta, "ta ${w.id} '${w.ta}'")
            assertTrue(en.size in 3..8, "en length ${w.id}")
            assertTrue(ta.size in 2..8, "ta length ${w.id} = ${ta.size}")
        }
    }

    @Test
    fun beginnerGridsHaveEnoughShortWordsInEveryWorld() {
        for (c in WordDetectiveCatalog.categories) for (lang in DetectiveLanguage.entries) {
            val short = c.words.count { (lang.tokenizer.tokens(lang.word(it))?.size ?: 99) <= 4 }
            assertTrue(short >= 4, "${c.id} ${lang.code} has $short short words")
        }
    }

    @Test
    fun cluesNeverGiveAwayTheAnswer() {
        all.forEach { w ->
            assertFalse(w.clueEn.uppercase().split(Regex("[^A-Z]+")).contains(w.en), "en clue ${w.id}")
            assertFalse(w.clueTa.contains(w.ta), "ta clue ${w.id}")
        }
    }

    @Test
    fun picturesHaveNoVariationSelectorsOrJoiners() {
        all.forEach { w ->
            assertFalse(w.emoji.contains('️') || w.emoji.contains('‍'), "emoji ${w.id}")
            assertTrue(w.emoji.isNotBlank())
        }
    }
}

class TamilTokenizerTest {
    @Test
    fun graphemesAreWholeTiles() {
        assertEquals(listOf("பூ", "னை"), TamilTokenizer.tokens("பூனை"))
        assertEquals(listOf("யா", "னை"), TamilTokenizer.tokens("யானை"))
        assertEquals(listOf("ம", "ர", "ம்"), TamilTokenizer.tokens("மரம்"))
        assertEquals(listOf("சி", "ங்", "க", "ம்"), TamilTokenizer.tokens("சிங்கம்"))
        assertEquals(listOf("நா", "ய்"), TamilTokenizer.tokens("நாய்"))
        assertEquals(listOf("ஆ", "டு"), TamilTokenizer.tokens("ஆடு"))
    }

    @Test
    fun splitTwoPartVowelSignsAreComposed() {
        // கொ typed as க + ெ + ா must be the same tile as the composed கொ.
        assertEquals(TamilTokenizer.tokens("கொ"), TamilTokenizer.tokens("கொ"))
        assertEquals(1, TamilTokenizer.tokens("கொ")!!.size)
    }

    @Test
    fun invalidTextIsRejected() {
        assertNull(TamilTokenizer.tokens("ூனை"), "a vowel sign can't start a word")
        assertNull(TamilTokenizer.tokens("பூூ"), "two vowel signs on one consonant")
        assertNull(TamilTokenizer.tokens("cat"))
        assertNull(EnglishTokenizer.tokens("பூனை"))
        assertEquals(listOf("C", "A", "T"), EnglishTokenizer.tokens("cat"))
    }

    @Test
    fun fillersAreValidSingleTiles() {
        TamilTokenizer.fillers.forEach { assertEquals(listOf(it), TamilTokenizer.tokens(it), it) }
        EnglishTokenizer.fillers.forEach { assertEquals(listOf(it), EnglishTokenizer.tokens(it)) }
    }
}

class PuzzleGeneratorTest {
    @Test
    fun everyLevelOfEveryWorldInBothLanguagesIsAValidPuzzle() {
        for (c in WordDetectiveCatalog.categories) for (lang in DetectiveLanguage.entries) for (level in 1..DetectiveLevels.COUNT) {
            val cfg = DetectiveLevels.config(level)
            val p = DetectiveLevels.puzzle(c, lang, level, round = 0)
            assertNotNull(p, "${c.id} ${lang.code} L$level")
            assertEquals(cfg.size, p.size)
            assertTrue(p.placed.size >= cfg.wordCount - 1, "${c.id} ${lang.code} L$level has ${p.placed.size} words")
            assertTrue(PuzzleGenerator.isValid(p), "every target appears exactly once")
            p.placed.forEach { pw ->
                assertEquals(lang.tokenizer.tokens(lang.word(pw.word)), pw.tokens, "only the session language")
                assertEquals(pw.tokens, pw.cells.map { p.tile(it) })
                assertTrue(pw.direction in cfg.directions, "direction allowed at L$level")
                assertTrue(pw.word in c.words, "words come from the chosen world")
            }
        }
    }

    @Test
    fun wordsHiddenInsideOtherWordsAreNeverInTheSamePuzzle() {
        val hen = TamilTokenizer.tokens("கோழி")!!
        assertTrue(DetectiveLevels.overlaps(hen, TamilTokenizer.tokens("வான்கோழி")!!))
        assertTrue(DetectiveLevels.overlaps(EnglishTokenizer.tokens("ANT")!!, EnglishTokenizer.tokens("ELEPHANT")!!))
        assertTrue(DetectiveLevels.overlaps(EnglishTokenizer.tokens("TAR")!!, EnglishTokenizer.tokens("STAR")!!.reversed()))
        assertFalse(DetectiveLevels.overlaps(EnglishTokenizer.tokens("CAT")!!, EnglishTokenizer.tokens("DOG")!!))
        for (c in WordDetectiveCatalog.categories) for (lang in DetectiveLanguage.entries) for (level in 1..DetectiveLevels.COUNT) {
            val words = DetectiveLevels.pickWords(c, lang, level, 0).map { it.second }
            for (i in words.indices) for (j in words.indices) if (i < j) assertFalse(DetectiveLevels.overlaps(words[i], words[j]), "${c.id} ${lang.code} L$level")
        }
    }

    @Test
    fun earlyLevelsAreForwardOnlyAndLaterLevelsUseBackwards() {
        assertFalse(DetectiveLevels.config(1).backwards)
        assertFalse(DetectiveLevels.config(6).backwards)
        assertTrue(DetectiveLevels.config(9).backwards)
        assertEquals(4, DetectiveLevels.config(1).size)
        assertEquals(8, DetectiveLevels.config(12).size)
        assertTrue(DetectiveLevels.config(12).hints < DetectiveLevels.config(1).hints)
    }

    @Test
    fun generatorRefusesWordsThatCannotFit() {
        val w = WordDetectiveCatalog.categories.first().words.first()
        assertNull(PuzzleGenerator.generate(listOf(w to List(9) { "A" }), 8, Direction.ALL, EnglishTokenizer.fillers, Random(1)))
    }

    @Test
    fun selectionSnapsToStraightLines() {
        assertEquals(listOf(Cell(0, 0), Cell(0, 1), Cell(0, 2)), PuzzleGenerator.line(Cell(0, 0), Cell(0, 2), 5))
        assertEquals(listOf(Cell(0, 0), Cell(1, 1), Cell(2, 2)), PuzzleGenerator.line(Cell(0, 0), Cell(2, 2), 5))
        // A slightly wobbly drag still gives a clean horizontal line.
        assertEquals(listOf(Cell(1, 0), Cell(1, 1), Cell(1, 2), Cell(1, 3)), PuzzleGenerator.line(Cell(1, 0), Cell(2, 3), 5))
    }
}

class DetectiveEngineTest {
    private val animals = WordDetectiveCatalog.category("animals")!!

    private fun session(mode: DetectiveMode = DetectiveMode.WordHunter, level: Int = 3, lang: DetectiveLanguage = DetectiveLanguage.Tamil) =
        DetectiveEngine.start(lang, mode, animals, level)!!

    @Test
    fun selectingAWordForwardsOrBackwardsFindsItOnce() {
        var s = session()
        val target = s.targets.first()
        val (s1, r1) = DetectiveEngine.select(s, target.cells.reversed())
        assertIs<SelectionResult.Found>(r1)
        assertEquals(listOf(target.word.id), s1.foundIds)
        val (s2, r2) = DetectiveEngine.select(s1, target.cells)
        assertIs<SelectionResult.AlreadyFound>(r2)
        assertEquals(1, s2.foundIds.size, "no duplicate discovery")
        s = s2
        assertFalse(s.completed)
    }

    @Test
    fun aWrongLineIsAGentleMissNotADiscovery() {
        val s = session()
        val wrong = listOf(Cell(0, 0), Cell(1, 0)).takeIf { line -> s.targets.none { it.cells.toSet() == line.toSet() } }
            ?: listOf(Cell(0, 1), Cell(1, 1))
        val (s1, r) = DetectiveEngine.select(s, wrong)
        assertEquals(SelectionResult.NoMatch, r)
        assertEquals(1, s1.misses)
        assertTrue(s1.foundIds.isEmpty())
    }

    @Test
    fun levelCompletesOnlyWhenEveryWordIsFound() {
        var s = session(DetectiveMode.MysteryPicture, level = 5, lang = DetectiveLanguage.English)
        val targets = s.targets
        targets.dropLast(1).forEach { s = DetectiveEngine.select(s, it.cells).first }
        assertFalse(s.completed)
        assertEquals(targets.last().word.id, s.currentMystery?.word?.id, "mystery mode moves to the next riddle")
        s = DetectiveEngine.select(s, targets.last().cells).first
        assertTrue(s.completed)
        assertEquals(3, DetectiveEngine.stars(s))
    }

    @Test
    fun hintsLightTheNextWordAndCostAStar() {
        var s = session()
        s = DetectiveEngine.hint(s)
        assertEquals(s.currentMystery!!.cells.first(), s.hintCell)
        assertEquals(DetectiveLevels.config(3).hints - 1, s.hintsLeft)
        assertEquals(s, DetectiveEngine.hint(s), "one hint at a time")
        s.targets.forEach { s = DetectiveEngine.select(s, it.cells).first }
        assertEquals(2, DetectiveEngine.stars(s))
    }

    @Test
    fun differentRoundsShuffleTheGrid() {
        val a = DetectiveEngine.start(DetectiveLanguage.English, DetectiveMode.WordHunter, animals, 6, round = 0)!!.puzzle.grid
        val b = DetectiveEngine.start(DetectiveLanguage.English, DetectiveMode.WordHunter, animals, 6, round = 1)!!.puzzle.grid
        assertTrue(a != b)
    }
}

class WordDetectiveProgressTest {
    @Test
    fun levelsUnlockInOrderAndWorldsAfterTwoLevels() = runTest {
        val store = WordDetectiveProgressStore(FakeTangramPreferences())
        val cats = WordDetectiveCatalog.categories
        var p = store.load()
        assertTrue(p.isLevelUnlocked(DetectiveLanguage.Tamil, "animals", 1))
        assertFalse(p.isLevelUnlocked(DetectiveLanguage.Tamil, "animals", 2))
        assertTrue(p.isCategoryUnlocked(DetectiveLanguage.Tamil, 2, cats))
        assertFalse(p.isCategoryUnlocked(DetectiveLanguage.Tamil, 3, cats))
        store.levelCompleted(DetectiveLanguage.Tamil, cats[2].id, 1, 2)
        store.levelCompleted(DetectiveLanguage.Tamil, cats[2].id, 2, 3)
        p = store.progress.value
        assertTrue(p.isLevelUnlocked(DetectiveLanguage.Tamil, cats[2].id, 3))
        assertTrue(p.isCategoryUnlocked(DetectiveLanguage.Tamil, 3, cats))
        assertFalse(p.isCategoryUnlocked(DetectiveLanguage.English, 3, cats), "each language has its own progress")
    }

    @Test
    fun albumAndLanguagePersistAcrossRestarts() = runTest {
        val prefs = FakeTangramPreferences()
        val store = WordDetectiveProgressStore(prefs)
        store.setLanguage(DetectiveLanguage.Tamil)
        store.discovered(DetectiveLanguage.Tamil, "animals", "cat", now = 1000)
        store.discovered(DetectiveLanguage.Tamil, "animals", "cat", now = 2000)
        val reopened = WordDetectiveProgressStore(prefs).load()
        assertEquals("ta", reopened.lastLanguage)
        val entry = reopened.albumFor(DetectiveLanguage.Tamil).single()
        assertEquals(1000, entry.firstFoundAt)
        assertEquals(2, entry.timesFound)
        assertTrue(reopened.albumFor(DetectiveLanguage.English).isEmpty())
        assertEquals("", prefs.pendingRewards, "the album is not a reward wallet")
    }

    @Test
    fun serverLevelsFromOtherDevicesUnlockHere() = runTest {
        val store = WordDetectiveProgressStore(FakeTangramPreferences())
        store.mergeServerLevels(mapOf("en:fruits:1" to 3, "en:fruits:2" to 1, "bad" to 3))
        val p = store.progress.value
        assertEquals(3, p.stars(DetectiveLanguage.English, "fruits", 1))
        assertTrue(p.isLevelUnlocked(DetectiveLanguage.English, "fruits", 3))
    }
}
