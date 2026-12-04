package com.tamixa.application.rhyme

import com.tamixa.application.narration.AudioStorageService
import com.tamixa.application.narration.TTSService
import com.tamixa.application.port.RhymeAudioRepositoryPort
import com.tamixa.application.port.RhymeRepositoryPort
import com.tamixa.application.stream.AudioLinkSigner
import com.tamixa.application.stream.SubscriptionGuard
import com.tamixa.domain.rhyme.Rhyme
import com.tamixa.domain.rhyme.RhymeAudio
import com.tamixa.domain.rhyme.RhymeAudioStatus
import com.tamixa.infrastructure.cdn.S3SignedUrlGenerator
import com.tamixa.infrastructure.config.AppProperties
import com.tamixa.infrastructure.narration.Mp3DurationReader
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/** The chosen voice is not one of this parent's usable saved voices. */
class RhymeVoiceNotAvailableException(message: String) : RuntimeException(message)

/** The voice provider failed or narration is not configured; nothing was cached, so a retry is safe. */
class RhymeNarrationUnavailableException(message: String) : RuntimeException(message)

/** Ready-to-play narration for one rhyme in one voice. */
data class RhymeNarration(
    val rhymeId: Long,
    val voiceKey: String,
    val audioUrl: String,
    val durationSeconds: Int,
    /** True when existing audio was reused (no provider call). */
    val cached: Boolean,
    val lyricsVersion: Int,
    /** Real word timings for this exact audio (see [RhymeWordTimingService]); empty unless [timingStatus] is READY. */
    val timingStatus: RhymeTimingStatus = RhymeTimingStatus.UNAVAILABLE,
    val words: List<com.tamixa.application.port.narration.AlignedWord> = emptyList(),
)

/**
 * Spoken (not sung) rhyme narration with the stock narrator or a parent's saved cloned voice.
 *
 * Reuses the story narration stack: [TTSService] with voice keys "default" / "cloned:{voiceProfileId}" (the cloned
 * strategy picks HeyGen / Google / ElevenLabs / … for that profile), the same S3 narration storage and the same
 * signed /audio links. Audio is cached per rhyme + voice + lyrics version + narration config + provider/model, so
 * replays and other children of the same parent never regenerate it. Cloned files are named cloned_{id}.mp3 so the
 * existing voice-deletion cleanup removes them too, and the /audio proxy requires a signature to play them.
 */
@Service
class RhymeNarrationService(
    private val rhymes: RhymeRepositoryPort,
    private val audios: RhymeAudioRepositoryPort,
    private val voiceRepository: com.tamixa.application.port.VoiceRepositoryPort,
    private val subscriptionGuard: SubscriptionGuard,
    private val appProperties: AppProperties,
    private val audioLinkSigner: AudioLinkSigner,
    @Autowired(required = false) private val ttsService: TTSService?,
    @Autowired(required = false) private val audioStorage: AudioStorageService?,
    @Autowired(required = false) private val s3SignedUrlGenerator: S3SignedUrlGenerator?,
    @Value("\${app.narration.tts-provider:tamixa}") private val narratorProvider: String = "tamixa",
    @Value("\${app.narration.elevenlabs-voice-id:}") private val narratorVoiceId: String = "",
    @Value("\${app.voice-cloning.eleven-labs-model:eleven_multilingual_v2}") private val clonedModel: String = "eleven_multilingual_v2",
    @Autowired(required = false) private val wordTimings: RhymeWordTimingService? = null,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val locks = ConcurrentHashMap<String, Any>()

    /**
     * Returns playable narration, generating it once if needed.
     * @param voiceProfileId parent's saved voice, or null for the stock narrator
     * @param requirePublished false only for admin previews
     */
    fun narrate(rhymeId: Long, parentId: Long?, voiceProfileId: Long?, requirePublished: Boolean = true): RhymeNarration {
        val rhyme = rhymes.findById(rhymeId)?.takeIf { it.isPublished || !requirePublished }
            ?: throw RhymeNotFoundException(rhymeId)
        val voiceKey = resolveVoiceKey(parentId, voiceProfileId)
        subscriptionGuard.enforcePremiumVoiceAccess(voiceKey, parentId, rhyme.language)
        val (provider, model) = providerAndModel(voiceKey)
        val cacheKey = "${rhyme.id}|$voiceKey|${rhyme.lyricsVersion}|$NARRATION_CONFIG|$provider|$model"

        audios.find(rhyme.id, voiceKey, rhyme.lyricsVersion, NARRATION_CONFIG, provider, model)
            ?.takeIf { it.status == RhymeAudioStatus.READY }
            ?.let { return it.toNarration(rhyme, cached = true) }

        // One generation per key at a time; a second request waits and then reuses the result.
        synchronized(locks.computeIfAbsent(cacheKey) { Any() }) {
            try {
                audios.find(rhyme.id, voiceKey, rhyme.lyricsVersion, NARRATION_CONFIG, provider, model)
                    ?.takeIf { it.status == RhymeAudioStatus.READY }
                    ?.let { return it.toNarration(rhyme, cached = true) }
                return generate(rhyme, voiceKey, voiceProfileId, provider, model).toNarration(rhyme, cached = false)
            } finally {
                locks.remove(cacheKey)
            }
        }
    }

    private fun generate(rhyme: Rhyme, voiceKey: String, voiceProfileId: Long?, provider: String, model: String): RhymeAudio {
        val tts = ttsService ?: throw RhymeNarrationUnavailableException("Narration is not configured on this server")
        val storage = audioStorage ?: throw RhymeNarrationUnavailableException("Audio storage is not configured")
        if (voiceKey == DEFAULT_VOICE && narratorProvider.lowercase() in PLACEHOLDER_PROVIDERS) {
            throw RhymeNarrationUnavailableException("The narrator voice is not configured (NARRATION_TTS_PROVIDER=$narratorProvider)")
        }
        val started = System.nanoTime()
        val bytes = try {
            tts.synthesize(narrationScript(rhyme.lyrics), rhyme.language, voiceKey)
        } catch (e: Exception) {
            log.warn("Rhyme narration provider error rhymeId={} voice={}: {}", rhyme.id, voiceKey, e.message)
            null
        }
        if (bytes == null || bytes.isEmpty()) {
            throw RhymeNarrationUnavailableException("The voice service could not narrate this rhyme right now. Please try again.")
        }
        val key = storageKey(rhyme, voiceKey, provider, model)
        if (!storage.putNarrationObject(key, bytes, "audio/mpeg")) {
            throw RhymeNarrationUnavailableException("Could not save the narration audio")
        }
        val duration = Mp3DurationReader.durationSecondsOrNull(bytes) ?: estimateSeconds(bytes)
        val audio = RhymeAudio(
            rhymeId = rhyme.id,
            voiceProfileId = voiceProfileId,
            voiceKey = voiceKey,
            lyricsVersion = rhyme.lyricsVersion,
            narrationConfig = NARRATION_CONFIG,
            provider = provider,
            model = model,
            storagePath = key,
            durationSeconds = duration,
        )
        val saved = try {
            audios.save(audio)
        } catch (e: DataIntegrityViolationException) {
            // Another server instance cached it first; use theirs.
            audios.find(rhyme.id, voiceKey, rhyme.lyricsVersion, NARRATION_CONFIG, provider, model) ?: throw e
        }
        log.info(
            "Rhyme narrated rhymeId={} voice={} provider={} bytes={} durationSec={} ms={}",
            rhyme.id, voiceKey, provider, bytes.size, duration, (System.nanoTime() - started) / 1_000_000,
        )
        return saved
    }

    /**
     * Word-timing status of the stock narrator's cached audio for [rhyme] (admin list): null when it was never
     * narrated. Does not start narration or alignment.
     */
    fun narratorTimingStatus(rhyme: Rhyme): RhymeTimingStatus? {
        val audio = narratorAudio(rhyme) ?: return null
        return wordTimings?.storedStatus(audio) ?: RhymeTimingStatus.UNAVAILABLE
    }

    /** Duration of the stock narrator's cached audio (library cards); null when it was never narrated. */
    fun narratorDurationSeconds(rhyme: Rhyme): Int? = narratorAudio(rhyme)?.durationSeconds?.takeIf { it > 0 }

    private fun narratorAudio(rhyme: Rhyme): RhymeAudio? {
        val (provider, model) = providerAndModel(DEFAULT_VOICE)
        return audios.find(rhyme.id, DEFAULT_VOICE, rhyme.lyricsVersion, NARRATION_CONFIG, provider, model)
            ?.takeIf { it.status == RhymeAudioStatus.READY }
    }

    /** "default", or "cloned:{id}" after checking the profile belongs to [parentId] and has a provider voice. */
    private fun resolveVoiceKey(parentId: Long?, voiceProfileId: Long?): String {
        if (voiceProfileId == null) return DEFAULT_VOICE
        val pid = parentId ?: throw RhymeVoiceNotAvailableException("Sign in to use a saved voice")
        val profile = voiceRepository.findByIdAndParentId(voiceProfileId, pid)
            ?: throw RhymeVoiceNotAvailableException("That voice was not found")
        val usable = !profile.elevenlabsVoiceId.isNullOrBlank() || !profile.googleVoiceCloningKey.isNullOrBlank() ||
            !profile.heygenVoiceId.isNullOrBlank() || !profile.fishAudioModelId.isNullOrBlank() ||
            !profile.referenceAudioPath.isNullOrBlank()
        if (!usable) throw RhymeVoiceNotAvailableException("That voice is still being prepared")
        return "$CLONED_PREFIX${profile.id}"
    }

    private fun providerAndModel(voiceKey: String): Pair<String, String> =
        if (voiceKey.startsWith(CLONED_PREFIX)) "cloned-voice" to clonedModel.take(80)
        else narratorProvider.lowercase().take(40) to narratorVoiceId.ifBlank { "default" }.take(80)

    private fun storageKey(rhyme: Rhyme, voiceKey: String, provider: String, model: String): String {
        val variant = sha256("$NARRATION_CONFIG|$provider|$model").take(8)
        val file = if (voiceKey.startsWith(CLONED_PREFIX)) "cloned_${voiceKey.removePrefix(CLONED_PREFIX)}" else "narrator"
        val lang = rhyme.language.replace(Regex("[^a-z0-9-]"), "_").ifBlank { "en" }
        return "stories/rhymes/${rhyme.id}/$lang/v${rhyme.lyricsVersion}-$variant/$file.mp3"
    }

    private fun RhymeAudio.toNarration(rhyme: Rhyme, cached: Boolean): RhymeNarration {
        val timings = wordTimings?.timingsFor(rhyme, this) ?: RhymeTimings(RhymeTimingStatus.UNAVAILABLE)
        return RhymeNarration(
            rhymeId = rhyme.id,
            voiceKey = voiceKey,
            audioUrl = playableUrl(storagePath),
            durationSeconds = durationSeconds,
            cached = cached,
            lyricsVersion = lyricsVersion,
            timingStatus = timings.status,
            words = timings.words,
        )
    }

    /** Short-lived link: presigned S3 in production, signed /audio proxy link on local / emulator setups. */
    private fun playableUrl(key: String): String {
        val base = appProperties.audio.publicBaseUrl.trimEnd('/')
        val local = base.contains("10.0.2.2") || base.contains("localhost") || base.contains("127.0.0.1")
        if (!local && appProperties.storage.type == "s3" && s3SignedUrlGenerator != null) {
            s3SignedUrlGenerator.signUrl(key, 10L.coerceAtMost(appProperties.cdn.signedUrlExpiryMinutes))?.let { return it.toString() }
        }
        val raw = "$base/audio/$key"
        return if (audioLinkSigner.requiresSignature(key)) "$raw?${audioLinkSigner.signatureQuery(key)}" else raw
    }

    companion object {
        const val DEFAULT_VOICE = "default"
        private const val CLONED_PREFIX = "cloned:"
        /** Bump when [narrationScript] changes so existing audio is regenerated with the new pacing. */
        const val NARRATION_CONFIG = "spoken-v1"
        /** Providers that play one canned clip for everything — not real narration. */
        private val PLACEHOLDER_PROVIDERS = setOf("tamixa", "sample", "simulated")

        /**
         * Rhythmic spoken reading: a short pause after each line, a longer one between verses. Lines without end
         * punctuation get a comma (or a full stop at the end of a verse) so voices that ignore SSML still pause.
         */
        fun narrationScript(lyrics: String): String {
            val verses = RhymeService.normalizeLyrics(lyrics).split(Regex("\n\\s*\n")).map { v ->
                v.lines().map { it.trim() }.filter { it.isNotEmpty() }
            }.filter { it.isNotEmpty() }
            val body = verses.joinToString("\n<break time=\"900ms\"/>\n") { lines ->
                lines.mapIndexed { i, line ->
                    val end = if (line.last().isLetterOrDigit()) (if (i == lines.lastIndex) "." else ",") else ""
                    escapeXml(line + end)
                }.joinToString("\n<break time=\"350ms\"/>\n")
            }
            return "<speak>\n$body\n</speak>"
        }

        private fun escapeXml(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

        private fun sha256(s: String): String =
            MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

        /** 128 kbps MP3 fallback when the header can't be read. */
        private fun estimateSeconds(bytes: ByteArray) = (bytes.size * 8 / 128_000).coerceAtLeast(1)
    }
}
