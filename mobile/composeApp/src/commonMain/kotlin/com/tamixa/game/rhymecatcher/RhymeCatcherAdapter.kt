package com.tamixa.game.rhymecatcher

import com.tamixa.domain.RhymeDetail
import com.tamixa.domain.RhymeNarration
import com.tamixa.domain.RhymeWordTiming
import kotlin.math.roundToInt

/** One lyric word of the selected rhyme, with its real narration timing when the server provided one. */
data class CatcherWord(
    val index: Int,
    val line: Int,
    /** As written in the lyrics (keeps punctuation, e.g. "star,"). */
    val text: String,
    /** Lower-case letters/digits only, for matching. */
    val key: String,
    val startMs: Long? = null,
    val endMs: Long? = null,
)

data class CatcherLine(val index: Int, val verse: Int, val text: String, val firstWord: Int, val lastWord: Int) {
    val wordIndices: IntRange get() = firstWord..lastWord
    val wordCount: Int get() = lastWord - firstWord + 1
}

enum class ChallengeType {
    /** A whole lyric line is hidden — sing it. */
    MissingLine,

    /** The ending phrase of a long line is hidden — sing it. */
    MissingPhrase,
}

/**
 * One challenge, always built from the selected rhyme's own words. [pauseAtMs]/[gapStartMs]/[gapEndMs] exist only
 * when every word involved has a real timing; otherwise the challenge runs in guided mode (no audio sync claimed).
 */
data class CatcherChallenge(
    val index: Int,
    val type: ChallengeType,
    val line: Int,
    /** The words the child must sing. */
    val words: IntRange,
    /** Sent to the server for scoring: those words as written in the lyrics. */
    val expectedText: String,
    /** Narration pauses here (a moment before the first hidden word). */
    val pauseAtMs: Long? = null,
    /** Where the hidden words start / end in the narration (resume point and "sing it with me" clip). */
    val gapStartMs: Long? = null,
    val gapEndMs: Long? = null,
    /** Start of the challenge line, for the "listen to the line" teaching clip. */
    val lineStartMs: Long? = null,
) {
    val synced: Boolean get() = pauseAtMs != null && gapStartMs != null && gapEndMs != null && lineStartMs != null
    val wordCount: Int get() = words.last - words.first + 1
}

/** Gameplay view of an existing rhyme record — same [rhymeId]; nothing is copied or stored separately. */
data class CatcherRhyme(
    val rhymeId: Long,
    val title: String,
    val language: String,
    val category: String,
    val coverImageUrl: String?,
    val lyricsVersion: Int,
    val lines: List<CatcherLine>,
    val words: List<CatcherWord>,
    /** Narration audio of this rhyme; null when the server could not narrate it. */
    val audioUrl: String?,
    val durationMs: Long?,
    /** Server word-timing status of [audioUrl] (READY / PENDING / FAILED / UNAVAILABLE / NO_AUDIO). */
    val timingStatus: String,
    val challenges: List<CatcherChallenge>,
) {
    /** True when the narration has real word timings for (nearly) every word. */
    val synced: Boolean get() = timingStatus == "READY" && words.isNotEmpty() && words.count { it.startMs != null } * 10 >= words.size * 9

    fun word(i: Int): CatcherWord = words[i]
    fun lineWords(line: Int): List<CatcherWord> = lines[line].wordIndices.map { words[it] }
}

/** Maps an existing rhyme (+ its narration, when available) into the Rhymes Catcher gameplay format. */
object RhymeCatcherAdapter {
    /** Narration pauses this long before the first hidden word so the word itself is not heard. */
    const val PAUSE_LEAD_MS = 140L

    /**
     * [seed] picks this session's blanks (a fresh random value per session, kept for the whole session and saved so
     * an interrupted session resumes with the same blanks). [avoidLines]: lines blanked in the previous session.
     */
    fun build(
        detail: RhymeDetail,
        narration: RhymeNarration?,
        seed: Int = detail.id.toInt(),
        avoidLines: Set<Int> = emptySet(),
        /** The exact blank lines of a session being resumed / rebuilt (overrides [seed]). */
        fixedBlankLines: List<Int>? = null,
    ): CatcherRhyme {
        val (lines, words) = wordsOf(detail)
        val timed = if (narration != null && narration.timingStatus == "READY") attachTimings(words, narration.words) else words
        val durationMs = narration?.durationSeconds?.takeIf { it > 0 }?.let { it * 1000L }
        val challenges = fixedBlankLines?.let { ChallengePlanner.fromLines(lines, timed, it) }
            ?: ChallengePlanner.plan(lines, timed, durationMs, seed = seed, avoidLines = avoidLines)
        return CatcherRhyme(
            rhymeId = detail.id,
            title = detail.title,
            language = detail.language,
            category = detail.category,
            coverImageUrl = detail.coverImageUrl,
            lyricsVersion = detail.lyricsVersion,
            lines = lines,
            words = timed,
            audioUrl = narration?.audioUrl,
            durationMs = durationMs,
            timingStatus = narration?.timingStatus ?: "NO_AUDIO",
            challenges = challenges,
        )
    }

    /** Lines (with verses) and their words, in reading order. Lines come from the server; fall back to the lyrics. */
    fun wordsOf(detail: RhymeDetail): Pair<List<CatcherLine>, List<CatcherWord>> {
        val sourceLines = detail.lines.ifEmpty {
            var verse = 0
            detail.lyrics.lines().mapNotNull { raw ->
                val t = raw.trim()
                if (t.isEmpty()) { verse++; null } else com.tamixa.domain.RhymeLine(t, verse)
            }
        }
        val lines = mutableListOf<CatcherLine>()
        val words = mutableListOf<CatcherWord>()
        sourceLines.forEach { line ->
            val pieces = line.text.split(Regex("\\s+")).filter { key(it).isNotEmpty() }
            if (pieces.isEmpty()) return@forEach
            val first = words.size
            pieces.forEach { p -> words += CatcherWord(words.size, lines.size, p, key(p)) }
            lines += CatcherLine(lines.size, line.verse, line.text, first, words.size - 1)
        }
        return lines to words
    }

    /**
     * Attaches real word timings in order. A timing is used only when its word matches the lyric word, so a word the
     * aligner skipped or split simply stays untimed — never guessed.
     */
    fun attachTimings(words: List<CatcherWord>, timings: List<RhymeWordTiming>): List<CatcherWord> {
        if (timings.isEmpty()) return words
        val keys = timings.map { key(it.text) }
        var j = 0
        return words.map { w ->
            var found = -1
            var k = j
            while (k < keys.size && k < j + LOOKAHEAD) {
                if (keys[k].isNotEmpty() && keys[k] == w.key) { found = k; break }
                k++
            }
            if (found >= 0) {
                j = found + 1
                val t = timings[found]
                if (t.endMs > t.startMs && t.startMs >= 0) w.copy(startMs = t.startMs, endMs = t.endMs) else w
            } else {
                w
            }
        }
    }

    private const val LOOKAHEAD = 4

    fun key(word: String): String =
        word.lowercase().replace("'", "").replace("’", "").filter { it.isLetterOrDigit() || isCombiningMark(it) }

    /** Vowel signs in Indic scripts are combining marks and belong to the word. */
    private fun isCombiningMark(c: Char): Boolean =
        c.category == CharCategory.NON_SPACING_MARK || c.category == CharCategory.COMBINING_SPACING_MARK
}

/**
 * Picks the blanks of one session from the selected rhyme's own lines: 2 for short and medium rhymes, 3 for longer
 * ones (never more). Blanks are whole lines, or the ending phrase of a long line, so they are meaningful and short
 * enough to sing back. Every session is a fresh random choice ([seed]); lines blanked last time ([avoidLines]) and
 * repeated lines ("Twinkle, twinkle, little star" twice) are avoided where possible.
 */
object ChallengePlanner {
    /** Lines longer than this become a phrase blank (their last [PHRASE_WORDS] words). */
    const val MAX_LINE_WORDS = 7
    const val PHRASE_WORDS = 4
    const val MAX_BLANKS = 3

    /** Rough spoken length when the narration duration is unknown (about 2.3 words per second plus line pauses). */
    fun estimateDurationMs(lines: List<CatcherLine>, words: List<CatcherWord>): Long =
        (words.size * 430L + lines.size * 450L)

    /** Short and medium rhymes (up to 2 minutes): 2 blanks; longer rhymes: 3. */
    fun blankCount(durationMs: Long, eligibleLines: Int): Int {
        val wanted = if (durationMs > 120_000 || eligibleLines >= 12) 3 else 2
        return wanted.coerceAtMost(eligibleLines).coerceAtMost(MAX_BLANKS)
    }

    fun plan(
        lines: List<CatcherLine>,
        words: List<CatcherWord>,
        durationMs: Long?,
        seed: Int,
        avoidLines: Set<Int> = emptySet(),
    ): List<CatcherChallenge> {
        if (lines.isEmpty()) return emptyList()
        val random = kotlin.random.Random(seed)
        // The child hears the first line before any blank (unless the rhyme is very short).
        val eligible = lines.filter { (it.index > 0 || lines.size <= 2) && it.wordCount >= 2 }
        if (eligible.isEmpty()) return emptyList()
        val count = blankCount(durationMs ?: estimateDurationMs(lines, words), eligible.size)
        fun textKey(l: CatcherLine) = l.wordIndices.joinToString(" ") { words[it].key }

        // Prefer lines not used last time; then any. Keep a gap between blanks so the child hears context.
        val ordered = eligible.shuffled(random).sortedBy { if (it.index in avoidLines) 1 else 0 }
        val picked = mutableListOf<CatcherLine>()
        val usedText = mutableSetOf<String>()
        for (minGap in listOf(2, 1)) {
            for (line in ordered) {
                if (picked.size == count) break
                if (line in picked || textKey(line) in usedText) continue
                if (picked.any { kotlin.math.abs(it.index - line.index) < minGap }) continue
                picked += line
                usedText += textKey(line)
            }
        }
        return fromLines(lines, words, picked.map { it.index })
    }

    /** Challenges for exactly these lines (used to rebuild or resume a session with the same blanks). */
    fun fromLines(lines: List<CatcherLine>, words: List<CatcherWord>, lineIndices: List<Int>): List<CatcherChallenge> =
        lineIndices.distinct().filter { it in lines.indices && lines[it].wordCount >= 2 }.sorted().mapIndexed { k, i ->
            val line = lines[i]
            val (type, range) = if (line.wordCount > MAX_LINE_WORDS) {
                ChallengeType.MissingPhrase to (line.lastWord - PHRASE_WORDS + 1)..line.lastWord
            } else {
                ChallengeType.MissingLine to line.wordIndices
            }
            build(k, type, line, range, words)
        }

    private fun build(k: Int, type: ChallengeType, line: CatcherLine, range: IntRange, words: List<CatcherWord>): CatcherChallenge {
        val first = words[range.first]
        val last = words[range.last]
        val lineStart = words[line.firstWord].startMs
        val synced = first.startMs != null && last.endMs != null && lineStart != null &&
            range.all { words[it].startMs != null }
        return CatcherChallenge(
            index = k,
            type = type,
            line = line.index,
            words = range,
            expectedText = range.joinToString(" ") { words[it].text },
            pauseAtMs = if (synced) (first.startMs!! - RhymeCatcherAdapter.PAUSE_LEAD_MS).coerceAtLeast(0) else null,
            gapStartMs = if (synced) first.startMs else null,
            gapEndMs = if (synced) last.endMs else null,
            lineStartMs = if (synced) lineStart else null,
        )
    }
}
