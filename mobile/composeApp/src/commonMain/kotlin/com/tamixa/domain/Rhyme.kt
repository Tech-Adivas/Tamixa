package com.tamixa.domain

import kotlinx.serialization.Serializable

/** Library card for a published rhyme (GET /api/v1/rhymes). */
@Serializable
data class RhymeSummary(
    val id: Long,
    val title: String,
    val slug: String = "",
    val language: String = "en",
    val category: String = "classic",
    val description: String? = null,
    val coverImageUrl: String? = null,
    val ageMin: Int = 0,
    val ageMax: Int = 18,
    val firstLine: String = "",
    val lineCount: Int = 0,
    /** Narrator audio length once prepared; null = not narrated yet. */
    val durationSeconds: Int? = null,
    /** READY = real word timings (Rhymes Catcher pauses exactly at blanks); otherwise guided; null = no audio yet. */
    val timingStatus: String? = null,
)

@Serializable
data class RhymeLine(val text: String, val verse: Int = 0)

/** Full rhyme with lyrics (GET /api/v1/rhymes/{id}). */
@Serializable
data class RhymeDetail(
    val id: Long,
    val title: String,
    val slug: String = "",
    val language: String = "en",
    val category: String = "classic",
    val description: String? = null,
    val coverImageUrl: String? = null,
    val ageMin: Int = 0,
    val ageMax: Int = 18,
    val lyrics: String = "",
    val lines: List<RhymeLine> = emptyList(),
    val lyricsVersion: Int = 1,
    val copyrightStatus: String = "PUBLIC_DOMAIN",
    val copyrightSource: String = "",
)

@Serializable
data class RhymeNarrationRequest(val voiceProfileId: Long? = null)

/** Ready-to-play narration (POST /api/v1/rhymes/{id}/narration). Rhymes are read aloud rhythmically, not sung. */
@Serializable
data class RhymeNarration(
    val rhymeId: Long,
    val voiceKey: String,
    val audioUrl: String,
    val durationSeconds: Int = 0,
    val cached: Boolean = false,
    val lyricsVersion: Int = 1,
    val style: String = "spoken",
    /**
     * READY: [words] are real word timings of this audio (server forced alignment). PENDING: being prepared, ask again
     * shortly. FAILED / UNAVAILABLE: there are no timings and the audio must not be treated as synchronised.
     */
    val timingStatus: String = "UNAVAILABLE",
    val words: List<RhymeWordTiming> = emptyList(),
)

/** When one lyric word is spoken in the narration audio. */
@Serializable
data class RhymeWordTiming(val text: String, val startMs: Long, val endMs: Long)

/** One expected word of a singing attempt and whether it was heard. */
@Serializable
data class SungWord(val expected: String, val heard: String? = null, val matched: Boolean = false)

/** Rhymes Catcher score from POST /api/v1/rhymes/{id}/sing-attempts (real transcription, word-level). */
@Serializable
data class SingAttemptResult(
    val rhymeId: Long,
    /** SCORED, or UNCLEAR when too little was heard to judge (ask the child to sing again). */
    val status: String = "SCORED",
    val heardText: String = "",
    val words: List<SungWord> = emptyList(),
    val correct: Int = 0,
    val total: Int = 0,
    val accuracy: Int = 0,
) {
    val unclear: Boolean get() = status == "UNCLEAR"
}

/**
 * Approximate read-along: which lyric line is being spoken at [positionMs]. The voice providers used for cloned
 * voices return no word timings, so each line gets a share of the audio proportional to its length plus a fixed
 * pause (and a longer pause between verses) — the same pacing the server uses when it builds the narration.
 */
object RhymeLineTiming {
    private const val PAUSE_WEIGHT = 6.0
    private const val VERSE_PAUSE_WEIGHT = 14.0
    private const val LEAD_IN_FRACTION = 0.03

    /** Start time (ms) of each line for a narration of [durationMs]. */
    fun lineStarts(lines: List<RhymeLine>, durationMs: Long): List<Long> {
        if (lines.isEmpty() || durationMs <= 0) return List(lines.size) { 0L }
        val weights = lines.mapIndexed { i, line ->
            val verseBreak = i > 0 && lines[i - 1].verse != line.verse
            line.text.length + PAUSE_WEIGHT + if (verseBreak) VERSE_PAUSE_WEIGHT else 0.0
        }
        val leadIn = durationMs * LEAD_IN_FRACTION
        val total = weights.sum()
        var acc = 0.0
        return weights.map { w ->
            val start = leadIn + (durationMs - leadIn) * (acc / total)
            acc += w
            start.toLong()
        }
    }

    /** Index of the line being spoken, or -1 before narration starts. */
    fun lineIndexAt(lines: List<RhymeLine>, positionMs: Long, durationMs: Long): Int {
        if (lines.isEmpty() || durationMs <= 0 || positionMs <= 0) return -1
        val starts = lineStarts(lines, durationMs)
        return starts.indexOfLast { it <= positionMs }.coerceAtLeast(0)
    }
}
