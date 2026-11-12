package com.tamixa.application.rhyme

import java.text.Normalizer
import kotlin.math.max
import kotlin.math.roundToInt

/** One expected lyric word and whether the child's singing contained it. */
data class SungWord(val expected: String, val heard: String?, val matched: Boolean)

data class SingingScore(
    val words: List<SungWord>,
    val correct: Int,
    val total: Int,
    /** correct / total × 100, rounded; 0 when nothing was expected. */
    val accuracy: Int,
    /** False when too little was heard to judge (silence, noise): the app asks for another try instead of scoring. */
    val confident: Boolean,
)

/**
 * Word-level scoring of a sung or spoken lyric against the expected words — deterministic, no LLM.
 *
 * Children's singing is transcribed imperfectly and children are still learning to pronounce words, so matching is
 * tolerant: same word after normalisation, a small edit distance (scaled to word length), a shared sound-alike key,
 * or a number written as digits. Expected and heard words are aligned in order (like a diff), so a word is never
 * counted twice and extra words the child sang are simply ignored. Accent, pitch and singing quality never matter.
 */
object RhymeSingingScorer {
    private val NUMBER_WORDS = mapOf(
        "0" to "zero", "1" to "one", "2" to "two", "3" to "three", "4" to "four", "5" to "five", "6" to "six",
        "7" to "seven", "8" to "eight", "9" to "nine", "10" to "ten", "11" to "eleven", "12" to "twelve",
        "20" to "twenty", "24" to "twentyfour",
    )

    fun score(expectedText: String, heardText: String): SingingScore {
        val expected = tokens(expectedText)
        val heard = tokens(heardText)
        if (expected.isEmpty()) return SingingScore(emptyList(), 0, 0, 0, confident = false)

        // Longest in-order alignment where "equal" means similar (LCS over the similarity relation).
        val n = expected.size
        val m = heard.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) {
            dp[i][j] = if (similar(expected[i], heard[j])) 1 + dp[i + 1][j + 1] else max(dp[i + 1][j], dp[i][j + 1])
        }
        val matchedHeard = arrayOfNulls<String>(n)
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                similar(expected[i], heard[j]) && dp[i][j] == 1 + dp[i + 1][j + 1] -> { matchedHeard[i] = heard[j]; i++; j++ }
                dp[i + 1][j] >= dp[i][j + 1] -> i++
                else -> j++
            }
        }
        val displayExpected = displayTokens(expectedText)
        val words = expected.indices.map { k ->
            SungWord(expected = displayExpected.getOrElse(k) { expected[k] }, heard = matchedHeard[k], matched = matchedHeard[k] != null)
        }
        val correct = words.count { it.matched }
        val accuracy = (correct * 100.0 / n).roundToInt()
        // Nothing (or almost nothing) heard and nothing matched: probably silence or noise — ask again, don't score 0.
        val confident = heard.isNotEmpty() && (correct > 0 || heard.size * 3 >= n)
        return SingingScore(words, correct, n, accuracy, confident)
    }

    /**
     * Lower-case words without punctuation; digits become number words. Combining marks are kept (NFC) because in
     * Tamil, Hindi, Telugu, … vowel signs are marks and part of the word.
     */
    fun tokens(text: String): List<String> =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFC)
            .replace("'", "").replace("’", "")
            .split(Regex("[^\\p{L}\\p{M}\\p{N}]+"))
            .filter { it.isNotBlank() }
            .map { NUMBER_WORDS[it] ?: it }

    /** The expected words as written in the lyrics (for display), aligned 1:1 with [tokens]. */
    private fun displayTokens(text: String): List<String> =
        Normalizer.normalize(text, Normalizer.Form.NFC)
            .replace("'", "").replace("’", "")
            .split(Regex("[^\\p{L}\\p{M}\\p{N}]+"))
            .filter { p -> p.any { it.isLetterOrDigit() } }

    fun similar(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.isEmpty() || b.isEmpty()) return false
        val allowed = when (max(a.length, b.length)) {
            in 0..3 -> if (a.first() == b.first()) 1 else 0
            in 4..6 -> 1
            else -> 2
        }
        if (allowed > 0 && editDistance(a, b) <= allowed) return true
        return a.length >= 3 && b.length >= 3 && soundKey(a) == soundKey(b)
    }

    private fun editDistance(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            cur.copyInto(prev)
        }
        return prev[b.length]
    }

    /**
     * Rough sound-alike key for English words (Soundex-style): first letter, then consonant classes with vowels and
     * repeats dropped. Catches "wonder"/"wunda", "diamond"/"dimond". Non-Latin words key to themselves.
     */
    internal fun soundKey(word: String): String {
        if (word.any { it !in 'a'..'z' }) return word
        val w = word.replace("ph", "f").replace("ck", "k").replace("gh", "g").replace("wh", "w")
        fun code(c: Char) = when (c) {
            'b', 'f', 'p', 'v' -> '1'
            'c', 'g', 'j', 'k', 'q', 's', 'x', 'z' -> '2'
            'd', 't' -> '3'
            'l' -> '4'
            'm', 'n' -> '5'
            'r' -> '6'
            else -> '0'
        }
        val sb = StringBuilder().append(w.first())
        var last = code(w.first())
        for (c in w.drop(1)) {
            val k = code(c)
            if (k != '0' && k != last) sb.append(k)
            if (c !in "hw") last = k
        }
        return sb.toString().take(5)
    }
}
