package com.tamixa.application.rhyme

import com.tamixa.application.port.RhymeRepositoryPort
import com.tamixa.application.port.SpeechToTextPort
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/** The words to catch are not part of this rhyme's current lyrics (stale app data or a bad request). */
class RhymeLyricsMismatchException(message: String) : RuntimeException(message)

/** Speech recognition is not configured or failed; nothing was scored, so a retry is safe. */
class RhymeSingingUnavailableException(message: String) : RuntimeException(message)

data class SingingAttemptResult(
    val rhymeId: Long,
    val heardText: String,
    val score: SingingScore,
)

/**
 * Rhymes Catcher: scores a child singing (or saying) the missing words of a rhyme.
 *
 * The recording is transcribed with the existing [SpeechToTextPort] (the same transcription used for interactive
 * story voice answers) and compared word by word with [RhymeSingingScorer] — no LLM decides the score. The expected
 * words must be a run of words from this rhyme's own published lyrics, so challenges can never come from another
 * rhyme. Privacy: audio lives only in memory for this call; the transcript is returned, never stored or logged.
 */
@Service
class RhymeSingingService(
    private val rhymes: RhymeRepositoryPort,
    private val speechToText: SpeechToTextPort,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun scoreAttempt(rhymeId: Long, expectedText: String, audio: ByteArray, fileName: String): SingingAttemptResult {
        val rhyme = rhymes.findById(rhymeId)?.takeIf { it.isPublished } ?: throw RhymeNotFoundException(rhymeId)
        val expected = RhymeSingingScorer.tokens(expectedText)
        require(expected.isNotEmpty()) { "Nothing to sing" }
        require(expected.size <= MAX_EXPECTED_WORDS) { "Too many words for one challenge" }
        if (!containsRun(RhymeSingingScorer.tokens(rhyme.lyrics), expected)) {
            throw RhymeLyricsMismatchException("These words are not in this rhyme. Please reload the rhyme.")
        }

        val started = System.currentTimeMillis()
        // No hint: transcription models copy hint text into the transcript, which would fake a correct answer.
        val heard = speechToText.transcribe(audio, fileName, rhyme.language, hint = null)
            ?: throw RhymeSingingUnavailableException("We couldn't listen right now. Please try again.")
        val score = RhymeSingingScorer.score(expectedText, heard)
        log.info(
            "Rhyme singing scored rhymeId={} lang={} expectedWords={} correct={} accuracy={} confident={} heardChars={} ms={}",
            rhyme.id, rhyme.language, score.total, score.correct, score.accuracy, score.confident, heard.length,
            System.currentTimeMillis() - started,
        )
        return SingingAttemptResult(rhyme.id, heard.trim(), score)
    }

    companion object {
        const val MAX_EXPECTED_WORDS = 30

        /** True when [run] appears as consecutive words in [words]. */
        fun containsRun(words: List<String>, run: List<String>): Boolean {
            if (run.isEmpty() || run.size > words.size) return false
            return (0..words.size - run.size).any { start -> run.indices.all { words[start + it] == run[it] } }
        }
    }
}
