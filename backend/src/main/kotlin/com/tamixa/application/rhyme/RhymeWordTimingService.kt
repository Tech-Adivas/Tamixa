package com.tamixa.application.rhyme

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.narration.AudioStorageService
import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.port.narration.AlignedWord
import com.tamixa.application.port.narration.SpeechAlignmentPort
import com.tamixa.domain.rhyme.Rhyme
import com.tamixa.domain.rhyme.RhymeAudio
import jakarta.annotation.PreDestroy
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/** Whether real word timings exist for one cached rhyme narration. */
enum class RhymeTimingStatus {
    /** Timings are stored and match the audio. */
    READY,

    /** Alignment is running (or was just started); ask again in a few seconds. */
    PENDING,

    /** Alignment failed recently for this audio; clients use guided (unsynchronised) mode. */
    FAILED,

    /** Forced alignment is not configured on this server; clients use guided mode. */
    UNAVAILABLE,
}

data class RhymeTimings(val status: RhymeTimingStatus, val words: List<AlignedWord> = emptyList())

/**
 * Real word timings for rhyme narration (Rhymes Catcher pauses the audio exactly before a missing word).
 *
 * Same approach as story read-along ([com.tamixa.application.narration.NarrationWordTimingService]): the finished MP3
 * is force-aligned once against the rhyme's own lyric lines and the result is stored next to the audio
 * (…/narrator.mp3 → …/narrator.timings.json). The stored file records the audio byte size, so regenerated audio is
 * re-aligned. Missing timings — including narration cached before this existed — are aligned in the background;
 * the caller gets [RhymeTimingStatus.PENDING] meanwhile. Nothing is invented: without alignment the status says so.
 * Disable with RHYME_WORD_TIMINGS_ENABLED=false.
 */
@Service
class RhymeWordTimingService(
    private val objectMapper: ObjectMapper,
    @Autowired(required = false) private val alignment: SpeechAlignmentPort?,
    @Autowired(required = false) private val audioStorage: AudioStorageService?,
    @Autowired(required = false) private val proxyStorage: ProxyStoragePort?,
    @Value("\${app.rhymes.word-timings-enabled:true}") private val enabled: Boolean = true,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** Stored JSON shape; [audioBytes] ties the timings to one exact version of the MP3. */
    data class StoredTimings(
        val audioKey: String = "",
        val audioBytes: Long = 0,
        val words: List<AlignedWord> = emptyList(),
    )

    private val cache = ConcurrentHashMap<String, StoredTimings>()
    private val inFlight: MutableSet<String> = ConcurrentHashMap.newKeySet()
    /** Audio key → time of the last failed alignment; avoids paying for the same failing call on every request. */
    private val recentFailures = ConcurrentHashMap<String, Long>()
    private val executor = Executors.newFixedThreadPool(2) { r -> Thread(r, "rhyme-word-timings").apply { isDaemon = true } }

    @PreDestroy
    fun shutdown() {
        executor.shutdownNow()
    }

    private val available: Boolean
        get() = enabled && alignment != null && audioStorage != null && proxyStorage != null

    /** Timings for [audio] (narration of [rhyme]); starts alignment in the background when they are missing. */
    fun timingsFor(rhyme: Rhyme, audio: RhymeAudio): RhymeTimings {
        if (!available) return RhymeTimings(RhymeTimingStatus.UNAVAILABLE)
        val audioKey = audio.storagePath
        return try {
            val audioBytes = proxyStorage!!.getContentLength(audioKey) ?: return RhymeTimings(RhymeTimingStatus.FAILED)
            val timingsKey = timingsKeyFor(audioKey)
            cache[timingsKey]?.takeIf { it.audioBytes == audioBytes }?.let { return RhymeTimings(RhymeTimingStatus.READY, it.words) }
            val stored = readStored(timingsKey)
            if (stored != null && stored.audioBytes == audioBytes && stored.words.isNotEmpty()) {
                cache[timingsKey] = stored
                return RhymeTimings(RhymeTimingStatus.READY, stored.words)
            }
            val failedAt = recentFailures[audioKey]
            if (failedAt != null && System.currentTimeMillis() - failedAt < RETRY_AFTER_FAILURE_MS) {
                return RhymeTimings(RhymeTimingStatus.FAILED)
            }
            schedule(rhyme, audioKey)
            RhymeTimings(RhymeTimingStatus.PENDING)
        } catch (e: Exception) {
            log.warn("Rhyme word timings lookup failed rhymeId={} key={}: {}", rhyme.id, audioKey, e.message)
            RhymeTimings(RhymeTimingStatus.FAILED)
        }
    }

    /** Stored status only (no alignment is started); for the admin list. */
    fun storedStatus(audio: RhymeAudio?): RhymeTimingStatus? {
        if (audio == null) return null
        if (!available) return RhymeTimingStatus.UNAVAILABLE
        return try {
            val bytes = proxyStorage!!.getContentLength(audio.storagePath) ?: return RhymeTimingStatus.FAILED
            val key = timingsKeyFor(audio.storagePath)
            val stored = cache[key] ?: readStored(key)
            when {
                stored != null && stored.audioBytes == bytes && stored.words.isNotEmpty() -> RhymeTimingStatus.READY
                audio.storagePath in inFlight -> RhymeTimingStatus.PENDING
                recentFailures.containsKey(audio.storagePath) -> RhymeTimingStatus.FAILED
                else -> RhymeTimingStatus.PENDING
            }
        } catch (e: Exception) {
            RhymeTimingStatus.FAILED
        }
    }

    private fun schedule(rhyme: Rhyme, audioKey: String) {
        if (!inFlight.add(audioKey)) return
        try {
            executor.execute {
                try {
                    alignAndStore(rhyme, audioKey)
                } catch (e: Exception) {
                    recentFailures[audioKey] = System.currentTimeMillis()
                    log.warn("Rhyme word timings alignment failed rhymeId={} key={}: {}", rhyme.id, audioKey, e.message)
                } finally {
                    inFlight.remove(audioKey)
                }
            }
        } catch (e: Exception) {
            inFlight.remove(audioKey)
            log.warn("Rhyme word timings not scheduled key={}: {}", audioKey, e.message)
        }
    }

    private fun alignAndStore(rhyme: Rhyme, audioKey: String) {
        val transcript = alignmentTranscript(rhyme)
        val audio = proxyStorage!!.getObject(audioKey)
        if (audio == null || transcript.isBlank()) {
            recentFailures[audioKey] = System.currentTimeMillis()
            log.warn("Rhyme word timings skipped rhymeId={} key={} reason={}", rhyme.id, audioKey, if (audio == null) "audio_missing" else "no_lyrics")
            return
        }
        val words = alignment!!.alignWords(audio, transcript)?.takeIf { it.isNotEmpty() }
        if (words == null) {
            recentFailures[audioKey] = System.currentTimeMillis()
            log.warn("Rhyme word timings empty rhymeId={} key={}", rhyme.id, audioKey)
            return
        }
        val stored = StoredTimings(audioKey, audio.size.toLong(), words)
        val timingsKey = timingsKeyFor(audioKey)
        if (audioStorage!!.putNarrationObject(timingsKey, objectMapper.writeValueAsBytes(stored), "application/json")) {
            if (cache.size >= MAX_CACHE_ENTRIES) cache.clear()
            cache[timingsKey] = stored
            recentFailures.remove(audioKey)
            log.info("Rhyme word timings stored rhymeId={} key={} words={} lastWordEnd={}s", rhyme.id, timingsKey, words.size, words.last().endSec)
        } else {
            recentFailures[audioKey] = System.currentTimeMillis()
        }
    }

    private fun readStored(timingsKey: String): StoredTimings? =
        try {
            proxyStorage!!.getObject(timingsKey)?.let { objectMapper.readValue(it, StoredTimings::class.java) }
        } catch (e: Exception) {
            log.warn("Rhyme word timings unreadable key={}: {}", timingsKey, e.message)
            null
        }

    companion object {
        private const val MAX_CACHE_ENTRIES = 500
        private const val RETRY_AFTER_FAILURE_MS = 30 * 60 * 1000L

        fun timingsKeyFor(audioKey: String): String = audioKey.removeSuffix(".mp3") + ".timings.json"

        /** The words actually spoken: the rhyme's lyric lines in order (the SSML pauses carry no words). */
        fun alignmentTranscript(rhyme: Rhyme): String = rhyme.lines.joinToString("\n")
    }
}
