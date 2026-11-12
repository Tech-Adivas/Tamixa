package com.tamixa.game.worddetective

/** Session language. One language per game session — never mixed. */
enum class DetectiveLanguage(val code: String) {
    English("en"),
    Tamil("ta");

    val tokenizer: WordTokenizer get() = if (this == Tamil) TamilTokenizer else EnglishTokenizer

    fun word(w: DetectiveWord): String = if (this == Tamil) w.ta else w.en

    companion object {
        fun fromCode(code: String?): DetectiveLanguage? = entries.firstOrNull { it.code == code }
    }
}

/** Splits a word into grid tiles and supplies filler tiles, per language. */
interface WordTokenizer {
    /** Tiles of [word] in reading order, or null when the word contains something that is not a valid tile. */
    fun tokens(word: String): List<String>?

    /** Tiles used to fill empty cells (look natural in that language). */
    val fillers: List<String>
}

/** English: one uppercase letter per tile. */
object EnglishTokenizer : WordTokenizer {
    override fun tokens(word: String): List<String>? {
        val w = word.trim().uppercase()
        if (w.isEmpty() || w.any { it !in 'A'..'Z' }) return null
        return w.map { it.toString() }
    }

    /** Letter frequency in children's English, so the grid looks like words but is easy to scan. */
    override val fillers: List<String> =
        "AAAABBCCDDEEEEEFFGGHHIIIIKLLLMMNNNOOOOPPRRRSSSTTTTUUWY".map { it.toString() }
}

/**
 * Tamil: one grapheme per tile — an independent vowel (அ ஆ …), ஃ, or a consonant with at most one following vowel
 * sign or the pulli (க கா கி … க்). Splitting by UTF-16 chars would break பூ into ப + ூ, so code points are grouped:
 * every combining mark joins the consonant before it. Two-part vowel signs typed as separate parts
 * (ெ + ா → ொ, ே + ா → ோ, ெ + ௗ → ௌ) are composed first (Unicode NFC for Tamil).
 */
object TamilTokenizer : WordTokenizer {
    private const val VIRAMA = '்'
    private const val AYTHAM = 'ஃ'

    private fun isVowel(c: Char) = c in 'அ'..'ஔ'
    private fun isConsonant(c: Char) = c in 'க'..'ஹ'
    private fun isVowelSign(c: Char) = c in 'ா'..'ௌ' || c == 'ௗ'
    private fun isMark(c: Char) = isVowelSign(c) || c == VIRAMA

    /** Composes split two-part vowel signs (the NFC rules that matter for Tamil). */
    fun normalize(s: String): String =
        s.replace("ொ", "ொ").replace("ோ", "ோ").replace("ௌ", "ௌ")

    override fun tokens(word: String): List<String>? {
        val w = normalize(word.trim())
        if (w.isEmpty()) return null
        val out = mutableListOf<StringBuilder>()
        for (c in w) {
            when {
                isMark(c) -> {
                    val last = out.lastOrNull() ?: return null
                    // A consonant takes at most one vowel sign or pulli; anything else is not a valid grapheme.
                    if (last.length != 1 || !isConsonant(last[0])) return null
                    last.append(c)
                }
                isConsonant(c) || isVowel(c) || c == AYTHAM -> out += StringBuilder().append(c)
                else -> return null
            }
        }
        return out.map { it.toString() }
    }

    /** Common Tamil syllables (uyirmei), a few vowels and pulli consonants — natural-looking fillers. */
    override val fillers: List<String> = listOf(
        "க", "கா", "கி", "கு", "கை", "ச", "சா", "சி", "சு", "ட", "டி", "டு", "த", "தா", "தி", "து", "தை",
        "ப", "பா", "பி", "பு", "பூ", "ம", "மா", "மி", "மு", "மை", "ய", "யா", "ர", "ரா", "ரு", "ல", "லா",
        "லி", "வ", "வா", "வி", "வு", "ள", "ளி", "ன", "னை", "ண", "ந", "நா", "நி", "ற", "றி", "ழ",
        "அ", "ஆ", "இ", "உ", "எ", "ஒ", "க்", "ம்", "ன்", "ல்", "ர்", "ட்", "ப்", "த்", "ங்", "ண்",
    )
}
