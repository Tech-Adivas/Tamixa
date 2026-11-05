package com.tamixa.game.worddetective

import kotlin.random.Random

/** Four ways to play — all on the same puzzle engine. */
enum class DetectiveMode {
    /** The word list is shown; find them all. */
    WordHunter,

    /** A silhouette and a riddle; find the hidden word (the word itself is never shown before it is found). */
    MysteryPicture,

    /** Pictures of the category's words are shown (no text); find their names. */
    PictureQuest,

    /** The detective speaks a riddle; find the matching word. */
    AiDetective,
}

/** Difficulty of one level: grid, number and length of words, directions, hints. Same rules for both languages. */
data class LevelConfig(
    val level: Int,
    val size: Int,
    val wordCount: Int,
    val directions: List<Direction>,
    val maxWordTiles: Int,
    val hints: Int,
) {
    val backwards: Boolean get() = directions.any { it.ordinal >= Direction.Left.ordinal }
}

/**
 * 12 levels per category and language. Difficulty grows on several axes, not just grid size: longer words,
 * more words, diagonals, then backwards words, and fewer hints.
 */
object DetectiveLevels {
    const val COUNT = 12

    fun config(level: Int): LevelConfig = when (level.coerceIn(1, COUNT)) {
        1 -> LevelConfig(1, 4, 3, Direction.FORWARD, maxWordTiles = 4, hints = 3)
        2 -> LevelConfig(2, 4, 3, Direction.WITH_DIAGONAL, maxWordTiles = 4, hints = 3)
        3 -> LevelConfig(3, 5, 4, Direction.FORWARD, maxWordTiles = 4, hints = 3)
        4 -> LevelConfig(4, 5, 4, Direction.FORWARD, maxWordTiles = 5, hints = 3)
        5 -> LevelConfig(5, 6, 5, Direction.WITH_DIAGONAL, maxWordTiles = 5, hints = 2)
        6 -> LevelConfig(6, 6, 5, Direction.ALL_FORWARD, maxWordTiles = 6, hints = 2)
        7 -> LevelConfig(7, 6, 6, Direction.ALL_FORWARD, maxWordTiles = 6, hints = 2)
        8 -> LevelConfig(8, 7, 6, Direction.ALL_FORWARD, maxWordTiles = 7, hints = 2)
        9 -> LevelConfig(9, 7, 7, Direction.ALL, maxWordTiles = 7, hints = 2)
        10 -> LevelConfig(10, 7, 7, Direction.ALL, maxWordTiles = 7, hints = 1)
        11 -> LevelConfig(11, 8, 8, Direction.ALL, maxWordTiles = 8, hints = 1)
        else -> LevelConfig(12, 8, 9, Direction.ALL, maxWordTiles = 8, hints = 1)
    }

    /**
     * Words for a level, from this category only and in the session language. Early levels prefer short, simple words;
     * later ones mix in longer words. Deterministic per (category, language, level, round).
     */
    fun pickWords(category: DetectiveCategory, language: DetectiveLanguage, level: Int, round: Int): List<Pair<DetectiveWord, List<String>>> {
        val cfg = config(level)
        val tokenizer = language.tokenizer
        val usable = category.words.mapNotNull { w -> tokenizer.tokens(language.word(w))?.let { w to it } }
            .filter { it.second.size in 2..cfg.maxWordTiles }
        val random = Random(seed(category.id, language, level, round))
        val byLength = usable.sortedBy { it.second.size }
        // Early levels draw from the shortest half; later levels from everything.
        val pool = if (level <= 4) byLength.take(maxOf(cfg.wordCount + 2, byLength.size / 2)) else byLength
        val picked = mutableListOf<Pair<DetectiveWord, List<String>>>()
        for (candidate in pool.shuffled(random)) {
            if (picked.size == cfg.wordCount) break
            // Never two words where one hides inside the other (கோழி in வான்கோழி, HEN in CHICKEN):
            // the shorter one would be findable twice.
            if (picked.none { overlaps(it.second, candidate.second) }) picked += candidate
        }
        return picked
    }

    /** True when one tile run appears inside the other, forwards or backwards. */
    fun overlaps(a: List<String>, b: List<String>): Boolean {
        val (short, long) = if (a.size <= b.size) a to b else b to a
        return containsRun(long, short) || containsRun(long, short.reversed())
    }

    private fun containsRun(words: List<String>, run: List<String>): Boolean =
        run.isNotEmpty() && (0..words.size - run.size).any { start -> run.indices.all { words[start + it] == run[it] } }

    fun seed(categoryId: String, language: DetectiveLanguage, level: Int, round: Int): Int =
        (categoryId.hashCode() * 31 + language.ordinal) * 131 + level * 17 + round

    /** Generates a valid puzzle, dropping a word if a grid can't fit them all. Null only if nothing fits. */
    fun puzzle(category: DetectiveCategory, language: DetectiveLanguage, level: Int, round: Int): Puzzle? {
        val cfg = config(level)
        var words = pickWords(category, language, level, round)
        val random = Random(seed(category.id, language, level, round) + 7)
        while (words.isNotEmpty()) {
            PuzzleGenerator.generate(words, cfg.size, cfg.directions, language.tokenizer.fillers, random)?.let { return it }
            words = words.dropLast(1)
        }
        return null
    }
}

/** Result of releasing a drag selection. */
sealed interface SelectionResult {
    data class Found(val placed: PlacedWord) : SelectionResult
    data class AlreadyFound(val placed: PlacedWord) : SelectionResult
    /** Not a target — reset gently, never "wrong". */
    data object NoMatch : SelectionResult
}

data class DetectiveSession(
    val language: DetectiveLanguage,
    val mode: DetectiveMode,
    val category: DetectiveCategory,
    val config: LevelConfig,
    val puzzle: Puzzle,
    val foundIds: List<String> = emptyList(),
    val hintsLeft: Int = config.hints,
    val hintsUsed: Int = 0,
    val misses: Int = 0,
    /** First cell of the word a hint points at (glows until that word is found). */
    val hintCell: Cell? = null,
) {
    val targets: List<PlacedWord> get() = puzzle.placed
    val remaining: List<PlacedWord> get() = targets.filter { it.word.id !in foundIds }
    val completed: Boolean get() = remaining.isEmpty()

    /** Mystery / AI modes present one target at a time (in board order). */
    val currentMystery: PlacedWord? get() = remaining.firstOrNull()

    fun isFound(cell: Cell): Boolean = targets.any { it.word.id in foundIds && cell in it.cells }
}

/** Pure Word Detective rules. */
object DetectiveEngine {
    fun start(language: DetectiveLanguage, mode: DetectiveMode, category: DetectiveCategory, level: Int, round: Int = 0): DetectiveSession? {
        val puzzle = DetectiveLevels.puzzle(category, language, level, round) ?: return null
        return DetectiveSession(language, mode, category, DetectiveLevels.config(level), puzzle)
    }

    /** Checks the straight line [cells]; a word counts when the line is exactly its cells (either direction). */
    fun select(s: DetectiveSession, cells: List<Cell>): Pair<DetectiveSession, SelectionResult> {
        if (cells.size < 2) return s to SelectionResult.NoMatch
        val set = cells.toSet()
        val hit = s.targets.firstOrNull { it.cells.size == cells.size && it.cells.toSet() == set }
            ?: return s.copy(misses = s.misses + 1) to SelectionResult.NoMatch
        if (hit.word.id in s.foundIds) return s to SelectionResult.AlreadyFound(hit)
        val found = s.foundIds + hit.word.id
        val hint = s.hintCell?.takeIf { cell -> s.remaining.any { it.word.id != hit.word.id && it.cells.first() == cell } }
        return s.copy(foundIds = found, hintCell = hint) to SelectionResult.Found(hit)
    }

    /** Lights up the first tile of the next word to find. */
    fun hint(s: DetectiveSession): DetectiveSession {
        if (s.hintsLeft <= 0 || s.completed || s.hintCell != null) return s
        val target = s.currentMystery ?: return s
        return s.copy(hintsLeft = s.hintsLeft - 1, hintsUsed = s.hintsUsed + 1, hintCell = target.cells.first())
    }

    /** 3 stars without hints and few misses; finishing always earns at least one. */
    fun stars(s: DetectiveSession): Int = when {
        s.hintsUsed == 0 && s.misses <= s.targets.size -> 3
        s.hintsUsed <= 1 && s.misses <= s.targets.size * 3 -> 2
        else -> 1
    }
}
