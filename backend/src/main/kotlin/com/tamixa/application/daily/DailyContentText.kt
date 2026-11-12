package com.tamixa.application.daily

import java.text.Normalizer

/** Text helpers for Daily Discovery: normalisation, script checks, duplicate similarity and answer matching. */
object DailyContentText {

    /** NFC, lower case, letters/digits/Indic vowel signs only, single spaces. */
    fun normalize(text: String): String {
        val nfc = Normalizer.normalize(text, Normalizer.Form.NFC).lowercase()
        val kept = buildString {
            for (c in nfc) {
                when {
                    c.isLetterOrDigit() || isCombiningMark(c) -> append(c)
                    c == '\'' || c == '’' -> Unit // "don't" == "dont"
                    else -> append(' ')
                }
            }
        }
        return kept.trim().replace(Regex("\\s+"), " ")
    }

    private fun isCombiningMark(c: Char): Boolean =
        Character.getType(c).let { it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt() }

    private fun isTamil(c: Char) = c in '஀'..'௿'
    private fun isLatin(c: Char) = c in 'a'..'z' || c in 'A'..'Z'

    /** Share of letters that are Tamil script (0..1). */
    fun tamilRatio(text: String): Double {
        val letters = text.filter { it.isLetter() || isCombiningMark(it) }
        if (letters.isEmpty()) return 0.0
        return letters.count(::isTamil).toDouble() / letters.length
    }

    /** Share of letters that are Latin (0..1). */
    fun latinRatio(text: String): Double {
        val letters = text.filter { it.isLetter() }
        if (letters.isEmpty()) return 0.0
        return letters.count(::isLatin).toDouble() / letters.length
    }

    /** Fingerprint stored per item: "en:<normalised English key>|ta:<normalised Tamil key>". */
    fun fingerprint(enKey: String?, taKey: String?): String =
        "en:${normalize(enKey.orEmpty())}|ta:${normalize(taKey.orEmpty())}"

    fun fingerprintParts(fp: String): Pair<String, String> {
        val en = fp.substringAfter("en:", "").substringBefore("|ta:")
        val ta = fp.substringAfter("|ta:", "")
        return en to ta
    }

    private fun trigrams(s: String): Set<String> {
        val t = s.replace(" ", "")
        if (t.length < 3) return setOf(t)
        return (0..t.length - 3).map { t.substring(it, it + 3) }.toSet()
    }

    private fun jaccard(a: Set<String>, b: Set<String>): Double =
        if (a.isEmpty() && b.isEmpty()) 1.0 else a.intersect(b).size.toDouble() / a.union(b).size

    /** Similarity 0..1 of two normalised strings: the larger of character-trigram and word Jaccard. */
    fun similarity(a: String, b: String): Double {
        if (a.isBlank() || b.isBlank()) return 0.0
        if (a == b) return 1.0
        val words = jaccard(a.split(' ').toSet(), b.split(' ').toSet())
        return maxOf(jaccard(trigrams(a), trigrams(b)), words)
    }

    /**
     * Whether [candidate] repeats an earlier fingerprint: the same normalised text, or a slightly changed version
     * (similarity ≥ [threshold]) in either language. [exactOnly] for single-word keys (Word of the Day).
     */
    fun findDuplicate(candidate: String, history: List<String>, threshold: Double = DUPLICATE_THRESHOLD, exactOnly: Boolean = false): String? {
        val (cEn, cTa) = fingerprintParts(candidate)
        for (old in history) {
            val (oEn, oTa) = fingerprintParts(old)
            if (cEn.isNotBlank() && cEn == oEn) return old
            if (cTa.isNotBlank() && cTa == oTa) return old
            if (exactOnly) continue
            if (cEn.length >= 8 && similarity(cEn, oEn) >= threshold) return old
            if (cTa.length >= 8 && similarity(cTa, oTa) >= threshold) return old
        }
        return null
    }

    const val DUPLICATE_THRESHOLD = 0.72

    /** Normalised Levenshtein similarity (0..1). */
    fun editSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val prev = IntArray(b.length + 1) { it }
        val cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            cur.copyInto(prev)
        }
        return 1.0 - prev[b.length].toDouble() / maxOf(a.length, b.length)
    }

    private val ARTICLES = setOf("a", "an", "the")

    /** A child's typed answer matches when it equals (or nearly equals) one of [accepted] after normalisation. */
    fun answerMatches(given: String, accepted: List<String>): Boolean {
        val g = normalize(given).split(' ').filter { it !in ARTICLES }.joinToString(" ")
        if (g.isBlank()) return false
        return accepted.any { raw ->
            val a = normalize(raw).split(' ').filter { it !in ARTICLES }.joinToString(" ")
            a.isNotBlank() && (g == a || editSimilarity(g, a) >= 0.8 || (a.length >= 3 && g.split(' ').contains(a)))
        }
    }

    /** Words never acceptable in children's content (checked in English text, in addition to moderation). */
    val BLOCKED_WORDS = setOf(
        "stupid", "idiot", "dumb", "ugly", "fat", "kill", "killed", "murder", "blood", "gun", "guns", "weapon", "knife",
        "drunk", "beer", "wine", "alcohol", "cigarette", "drugs", "sexy", "hate", "loser", "shut up",
    )

    fun blockedWordIn(englishText: String): String? {
        val n = " ${normalize(englishText)} "
        return BLOCKED_WORDS.firstOrNull { n.contains(" $it ") }
    }
}
