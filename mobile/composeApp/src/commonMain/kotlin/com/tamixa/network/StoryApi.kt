package com.tamixa.network

import com.tamixa.util.TamixaConstants
import com.tamixa.util.TamixaLog
import com.tamixa.domain.LibraryStoriesPageResponse
import com.tamixa.domain.LibraryStoryResponse
import com.tamixa.domain.toStory
import com.tamixa.domain.GenerateStoryRequest
import com.tamixa.domain.GenerationTopicResponse
import com.tamixa.domain.StoriesPageResponse
import com.tamixa.domain.Story
import com.tamixa.domain.StoryStatus
import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.timeout
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.*

/** Extended timeout for cloned voice (on-demand TTS can take 60–90s). */
private const val CLONED_VOICE_REQUEST_TIMEOUT_MS = 120_000L
/** Transcription + matching takes a few seconds; past this the child just taps. */
private const val VOICE_ANSWER_TIMEOUT_MS = 25_000L

/** Max pages when aggregating GET /stories/library (50 × LIBRARY_PAGE_SIZE stories cap). */
private const val MAX_LIBRARY_LIST_PAGES = 50

/** Voice option from GET /stories/{id}/voices */
@kotlinx.serialization.Serializable
data class VoiceOptionDto(val voiceProfile: String, val isPremium: Boolean, val displayLabel: String? = null)

@kotlinx.serialization.Serializable
internal data class VoicesResponseDto(val voices: List<VoiceOptionDto>)

@kotlinx.serialization.Serializable
internal data class VoicePreferenceResponseDto(
    val voiceProfile: String,
    val playbackMode: String = "default"
)

@kotlinx.serialization.Serializable
internal data class VoicePreferenceRequestDto(
    val voiceProfile: String,
    val playbackMode: String = "default"
)

@kotlinx.serialization.Serializable
internal data class LifeSkillChoiceRequestDto(
    val libraryStoryId: Long,
    val childId: Long,
    val segmentId: String,
    val choiceId: String,
    val skillDeltas: Map<String, Int>? = null,
)

@kotlinx.serialization.Serializable
data class LifeSkillCountersResponseDto(
    val childId: Long,
    val wisdom: Int,
    val social: Int,
    val money: Int,
    val balance: Int,
    val copyForParents: String = "",
)

@kotlinx.serialization.Serializable
internal data class DigitalSurvivalDevPrepareResponseDto(
    val message: String = "",
    val storiesUpdated: Int? = null,
    val translationsCreated: Int? = null,
    val narrationsUpserted: Int? = null,
    val next: String? = null,
)

@kotlinx.serialization.Serializable
internal data class LimitReachedResponseDto(
    val status: String = "LIMIT_REACHED",
    val remaining: Int = 0,
    val upgradeRequired: Boolean = true,
    val recommendedPlan: String = "PREMIUM"
)

/**
 * HTTP 400 from POST /stories/generate with optional structured [apiCode] (matches backend `ApiErrorCodes`).
 */
class StoryGenerateBadRequestException(
    val apiCode: String?,
    message: String,
) : RuntimeException(message)

/** Result of [StoryApi.prepareDigitalSurvivalDevE2eSeed] (dev backend only). */
data class PrepareDigitalSurvivalDevE2eResult(
    val success: Boolean,
    val message: String,
)

class StoryApi(private val client: HttpClient) {
    suspend fun generate(request: GenerateStoryRequest): Story {
        return try {
            client.post("${ApiConfig.API_VERSION}/stories/generate") {
                setBody(request)
            }.body()
        } catch (e: ResponseException) {
            when (e.response.status.value) {
                400 -> {
                    val body = try {
                        e.response.body<ApiErrorResponse>()
                    } catch (_: Exception) {
                        null
                    }
                    val code = body?.code?.trim()?.takeIf { it.isNotEmpty() }
                    val msg = body?.message?.trim()?.takeIf { it.isNotEmpty() } ?: ""
                    throw StoryGenerateBadRequestException(apiCode = code, message = msg)
                }
                402 -> {
                    val body = try {
                        e.response.body<LimitReachedResponseDto>()
                    } catch (_: Exception) {
                        LimitReachedResponseDto()
                    }
                    throw LimitReachedException(
                        message = "Story limit reached. Upgrade for unlimited stories.",
                        recommendedPlan = body.recommendedPlan
                    )
                }
                422 -> {
                    val msg = try {
                        e.response.body<ApiErrorResponse>().message
                    } catch (_: Exception) {
                        ""
                    }
                    throw ContentModerationFailureException(
                        msg.ifBlank { "Content could not be created. Try different theme or wording." }
                    )
                }
                503 -> {
                    val msg = try {
                        e.response.body<ApiErrorResponse>().message
                    } catch (_: Exception) {
                        ""
                    }
                    throw StoryValidationServiceUnavailableException(
                        msg.ifBlank { "Validation service temporarily unavailable. Please try again." }
                    )
                }
                else -> throw e
            }
        }
    }

    /** Fetch single generated story by id (parent's own story). */
    suspend fun getGeneratedStoryById(id: Long): com.tamixa.domain.Story? =
        try {
            val resp = client.get("${ApiConfig.API_VERSION}/stories/$id")
            if (resp.status.value in 200..299) resp.body<com.tamixa.domain.StoryApiResponse>().toStory()
            else null
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getGeneratedStoryById(id=$id) failed", e)
            null
        }

    /** Fetch parent's AI-generated stories from server (paginated). */
    suspend fun getMyStories(page: Int = 0, size: Int = TamixaConstants.MY_STORIES_PAGE_SIZE): StoriesPageResponse =
        try {
            val resp = client.get("${ApiConfig.API_VERSION}/stories") {
                parameter("page", page)
                parameter("size", size)
            }
            if (resp.status.value in 200..299) resp.body()
            else StoriesPageResponse(content = emptyList(), totalElements = 0, totalPages = 0, first = true, last = true)
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getMyStories failed", e)
            StoriesPageResponse(content = emptyList(), totalElements = 0, totalPages = 0, first = true, last = true)
        }

    /**
     * Fetches curated stories approved for delivery (`narration_approved_at` set on master for Tamil).
     * Loads **all pages** from GET /stories/library (not only page 0) so lists beyond [LIBRARY_PAGE_SIZE] appear.
     */
    suspend fun getLibraryStories(
        language: String = TamixaConstants.DEFAULT_LANGUAGE,
        theme: String? = null,
        learnHub: Boolean = false
    ): List<LibraryStoryResponse> =
        try {
            val all = mutableListOf<LibraryStoryResponse>()
            val size = TamixaConstants.LIBRARY_PAGE_SIZE
            var page = 0
            while (page < MAX_LIBRARY_LIST_PAGES) {
                val resp = client.get("${ApiConfig.API_VERSION}/stories/library") {
                    parameter("language", language)
                    parameter("page", page)
                    parameter("size", size)
                    theme?.takeIf { it.isNotBlank() }?.let { parameter("theme", it) }
                    if (learnHub) parameter("learnHub", "true")
                }
                if (resp.status.value !in 200..299) {
                    if (page == 0) {
                        TamixaLog.w("StoryApi", "getLibraryStories status=${resp.status.value}")
                    }
                    break
                }
                val paged = resp.body<LibraryStoriesPageResponse>()
                all.addAll(paged.content)
                if (paged.last || paged.content.isEmpty()) break
                page++
            }
            all
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getLibraryStories failed", e)
            emptyList()
        }

    suspend fun getGenerationTopics(): List<GenerationTopicResponse> =
        try {
            val resp = client.get("${ApiConfig.API_VERSION}/stories/generation-topics")
            if (resp.status.value in 200..299) resp.body()
            else emptyList()
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getGenerationTopics failed", e)
            emptyList()
        }

    suspend fun getLibraryStoryById(id: Long, language: String = TamixaConstants.DEFAULT_LANGUAGE): LibraryStoryResponse? {
        return try {
            val resp = client.get("${ApiConfig.API_VERSION}/stories/library/$id") {
                parameter("language", language)
            }
            if (resp.status.value !in 200..299) null else resp.body()
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getLibraryStoryById(id=$id) failed", e)
            null
        }
    }

    /**
     * Dev backend only: publishes Digital Survival Flyway seeds for parent library E2E.
     * No auth (Spring dev profile): /api/v1/dev/ routes are permitAll.
     */
    suspend fun prepareDigitalSurvivalDevE2eSeed(): PrepareDigitalSurvivalDevE2eResult =
        try {
            val resp = client.post("${ApiConfig.API_VERSION}/dev/digital-survival/prepare-e2e-seed") { }
            val parsed = runCatching { resp.body<DigitalSurvivalDevPrepareResponseDto>() }.getOrNull()
            if (resp.status.value in 200..299) {
                val body = parsed ?: DigitalSurvivalDevPrepareResponseDto(message = "OK")
                val detail =
                    listOfNotNull(
                        body.storiesUpdated?.let { "stories=$it" },
                        body.translationsCreated?.let { "translations=$it" },
                        body.narrationsUpserted?.let { "narrations=$it" },
                    ).joinToString(", ")
                val msg =
                    if (detail.isNotEmpty() && body.message.isNotBlank()) {
                        "${body.message} ($detail)"
                    } else if (body.message.isNotBlank()) {
                        body.message
                    } else {
                        "OK"
                    }
                PrepareDigitalSurvivalDevE2eResult(success = true, message = msg)
            } else {
                val fallback =
                    parsed?.message?.trim()?.takeIf { it.isNotEmpty() }
                        ?: runCatching { resp.body<ApiErrorResponse>().message.trim() }
                            .getOrNull()
                            ?.takeIf { it.isNotEmpty() }
                        ?: "HTTP ${resp.status.value}"
                PrepareDigitalSurvivalDevE2eResult(success = false, message = fallback)
            }
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "prepareDigitalSurvivalDevE2eSeed failed", e)
            PrepareDigitalSurvivalDevE2eResult(
                success = false,
                message = e.message?.take(200)?.trim()?.ifEmpty { null } ?: "Request failed",
            )
        }

    /** Records a choice from an interactive library episode (soft stats / audit; no scores returned). */
    suspend fun recordLifeSkillChoice(
        libraryStoryId: Long,
        childId: Long,
        segmentId: String,
        choiceId: String,
        skillDeltas: Map<String, Int>?,
    ): Boolean =
        try {
            val resp = client.post("${ApiConfig.API_VERSION}/edu/life-skill-choices") {
                contentType(ContentType.Application.Json)
                setBody(
                    LifeSkillChoiceRequestDto(
                        libraryStoryId = libraryStoryId,
                        childId = childId,
                        segmentId = segmentId,
                        choiceId = choiceId,
                        skillDeltas = skillDeltas,
                    )
                )
            }
            resp.status.value in 200..299
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "recordLifeSkillChoice failed", e)
            false
        }

    /**
     * Warms HTTP cache / connection for branch audio while the choice overlay is visible.
     * [urls] should already be absolute (caller resolves relative paths against [ApiConfig]).
     */
    suspend fun prefetchInteractiveSegmentAudio(urls: List<String>) {
        val distinct = urls.asSequence().map { it.trim() }.filter { it.startsWith("http://") || it.startsWith("https://") }.distinct().toList()
        if (distinct.isEmpty()) return
        distinct.forEach { url ->
            try {
                client.get(url) {
                    timeout { requestTimeoutMillis = 25_000 }
                    // Default request headers ask for JSON only; audio responses would get 406 without this.
                    accept(ContentType.Audio.Any)
                    accept(ContentType.Any)
                }.body<ByteArray>()
            } catch (e: Exception) {
                TamixaLog.w("StoryApi", "prefetchInteractiveSegmentAudio failed", e)
            }
        }
    }

    /**
     * One interactive segment spoken in the parent's own voice ([voiceProfile] "cloned:<id>").
     * The server makes it on first request (several seconds), then reuses it. [StreamUrlResult.NotFound] means
     * "play the default-voice segment instead" (voice service failed, offline, or not available for this story).
     */
    suspend fun getInteractiveSegmentVoiceUrl(
        storyId: Long,
        language: String,
        segmentId: String,
        voiceProfile: String,
    ): StreamUrlResult =
        try {
            val resp = client.get("${ApiConfig.API_VERSION}/stories/library/$storyId/interactive-segments/${segmentId.encodeURLPathPart()}/audio-url") {
                parameter("language", language)
                parameter("voiceProfile", voiceProfile)
                timeout {
                    requestTimeoutMillis = CLONED_VOICE_REQUEST_TIMEOUT_MS
                    socketTimeoutMillis = CLONED_VOICE_REQUEST_TIMEOUT_MS
                }
            }
            when (resp.status.value) {
                402 -> StreamUrlResult.UpgradeRequired
                in 200..299 -> resp.body<Map<String, String>>()["url"]?.takeIf { it.isNotBlank() }
                    ?.let { StreamUrlResult.Url(it) } ?: StreamUrlResult.NotFound
                else -> {
                    TamixaLog.w("StoryApi", "Interactive segment in own voice unavailable (storyId=$storyId, segment=$segmentId, HTTP ${resp.status.value})")
                    StreamUrlResult.NotFound
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getInteractiveSegmentVoiceUrl(storyId=$storyId, segment=$segmentId) failed", e)
            StreamUrlResult.NotFound
        }

    /** Soft pillar counters for the signed-in parent’s child (practice signals, not grades). */
    suspend fun getLifeSkillCounters(childId: Long): LifeSkillCountersResponseDto? =
        try {
            val resp = client.get("${ApiConfig.API_VERSION}/edu/life-skill-choices/counters") {
                parameter("childId", childId)
            }
            if (resp.status.value in 200..299) resp.body() else null
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getLifeSkillCounters failed", e)
            null
        }

    suspend fun getFavorites(): List<FavoriteStoryDto> =
        try {
            client.get("${ApiConfig.API_VERSION}/favorites").bodyIfSuccess() ?: emptyList()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getFavorites failed", e)
            emptyList()
        }

    suspend fun addFavorite(storyId: Long, storySource: String = TamixaConstants.STORY_SOURCE_GENERATED) {
        client.post("${ApiConfig.API_VERSION}/favorites/$storyId?storySource=$storySource") { }
    }

    suspend fun removeFavorite(storyId: Long) {
        client.delete("${ApiConfig.API_VERSION}/favorites/$storyId")
    }

    suspend fun isFavorite(storyId: Long): Boolean =
        try {
            val body = client.get("${ApiConfig.API_VERSION}/favorites/$storyId/check").bodyIfSuccess<FavoriteCheckDto>()
            body?.isFavorite == true
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "isFavorite(storyId=$storyId) failed", e)
            false
        }

    @kotlinx.serialization.Serializable
    data class VoiceAnswerResult(val choiceId: String? = null, val heardText: String = "", val method: String = "none")

    /**
     * Sends a child's spoken answer (AAC .m4a) to the question at the end of [segmentId]. The server transcribes it in
     * memory and returns the matched answer (or none); the recording is not stored. Null on network/server failure.
     */
    suspend fun sendInteractiveVoiceAnswer(
        storyId: Long,
        language: String,
        segmentId: String,
        audioBytes: ByteArray,
    ): VoiceAnswerResult? =
        try {
            val resp = client.post(
                "${ApiConfig.API_VERSION}/stories/library/$storyId/interactive-segments/${segmentId.encodeURLPathPart()}/voice-answer"
            ) {
                parameter("language", language)
                setBody(MultiPartFormDataContent(formData {
                    append("audio", audioBytes, Headers.build {
                        append(HttpHeaders.ContentType, "audio/mp4")
                        append(HttpHeaders.ContentDisposition, "filename=\"answer.m4a\"")
                    })
                }))
                timeout {
                    requestTimeoutMillis = VOICE_ANSWER_TIMEOUT_MS
                    socketTimeoutMillis = VOICE_ANSWER_TIMEOUT_MS
                }
            }
            if (resp.status.value in 200..299) {
                resp.body<VoiceAnswerResult>()
            } else {
                TamixaLog.w("StoryApi", "Voice answer failed (storyId=$storyId, segment=$segmentId, HTTP ${resp.status.value})")
                null
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "Voice answer request failed (storyId=$storyId, segment=$segmentId)", e)
            null
        }

    /**
     * Upload family voice recording for a story.
     * @param audioBytes MP3 or AAC audio bytes
     * @param isAac true if AAC/MP4 from in-app recorder
     * @return true on success, false on failure
     */
    suspend fun uploadFamilyVoice(storyId: Long, language: String = TamixaConstants.DEFAULT_LANGUAGE, audioBytes: ByteArray, isAac: Boolean = false): Boolean =
        try {
            val (contentType, filename) = if (isAac) "audio/mp4" to "voice.m4a" else "audio/mpeg" to "voice.mp3"
            val resp = client.post("${ApiConfig.API_VERSION}/stories/$storyId/upload-family-voice") {
                parameter("language", language)
                setBody(MultiPartFormDataContent(formData {
                    append("file", audioBytes, Headers.build {
                        append(HttpHeaders.ContentType, contentType)
                        append(HttpHeaders.ContentDisposition, "filename=\"$filename\"")
                    })
                }))
            }
            resp.status.value in 200..299
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "uploadFamilyVoice(storyId=$storyId) failed", e)
            false
        }

    /**
     * Delete family voice recording for a story.
     * @return true on success, false on failure
     */
    suspend fun deleteFamilyVoice(storyId: Long, language: String = TamixaConstants.DEFAULT_LANGUAGE): Boolean =
        try {
            val resp = client.delete("${ApiConfig.API_VERSION}/stories/$storyId/delete-family-voice") {
                parameter("language", language)
            }
            resp.status.value in 200..299
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "deleteFamilyVoice(storyId=$storyId) failed", e)
            false
        }

    /** Fetch available voices for a story (default, calm, etc.) with premium flags. */
    suspend fun getAvailableVoices(storyId: Long, language: String = TamixaConstants.DEFAULT_LANGUAGE): List<VoiceOptionDto> =
        try {
            val resp = client.get("${ApiConfig.API_VERSION}/stories/$storyId/voices") {
                parameter("language", language)
            }
            if (resp.status.value in 200..299) resp.body<VoicesResponseDto>().voices
            else {
                TamixaLog.w("StoryApi", "getAvailableVoices(storyId=$storyId) status=${resp.status.value}")
                emptyList()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            emptyList()
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getAvailableVoices(storyId=$storyId) failed", e)
            emptyList()
        }

    /** Fetch saved voice and playback mode preference. Returns Pair(voiceProfile, playbackMode). */
    suspend fun getVoicePreference(storyId: Long, storySource: String = "library"): Pair<String, String> =
        try {
            val resp = client.get("${ApiConfig.API_VERSION}/stories/$storyId/voice-preference") {
                parameter("storySource", storySource.take(20).ifEmpty { "library" })
            }
            if (resp.status.value in 200..299) {
                val b = resp.body<VoicePreferenceResponseDto>()
                Pair(b.voiceProfile, b.playbackMode.takeIf { it in setOf("default", "my_voice", "avatar") } ?: "default")
            } else Pair(TamixaConstants.VOICE_PROFILE_DEFAULT, "default")
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getVoicePreference(storyId=$storyId) failed", e)
            Pair(TamixaConstants.VOICE_PROFILE_DEFAULT, "default")
        }

    /** Save voice and playback mode preference for this story. */
    suspend fun setVoicePreference(storyId: Long, storySource: String, voiceProfile: String, playbackMode: String = "default") {
        try {
            val mode = playbackMode.takeIf { it in setOf("default", "my_voice", "avatar") } ?: "default"
            client.put("${ApiConfig.API_VERSION}/stories/$storyId/voice-preference") {
                parameter("storySource", storySource.take(20).ifEmpty { "library" })
                contentType(io.ktor.http.ContentType.Application.Json)
                setBody(VoicePreferenceRequestDto(voiceProfile.trim().ifEmpty { TamixaConstants.VOICE_PROFILE_DEFAULT }, mode))
            }
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "setVoicePreference(storyId=$storyId) failed", e)
        }
    }

    /**
     * Fetch short-lived signed URL for audio streaming (CDN mode).
     * @param voiceProfile Optional; e.g. "calm" for premium, "cloned:123" for parent's voice. null = default.
     * @param playbackMode default | my_voice | avatar. Only "avatar" triggers avatar video generation. "my_voice" = audio only.
     * @return StreamUrlResult.Url on success, StreamUrlResult.UpgradeRequired on 402, null on 404
     */
    suspend fun getStreamUrl(
        storyId: Long,
        language: String = TamixaConstants.DEFAULT_LANGUAGE,
        voiceProfile: String? = null,
        storySource: String? = null,
        playbackMode: String? = null
    ): StreamUrlResult =
        try {
            val resp = client.get("${ApiConfig.API_VERSION}/stories/$storyId/stream-url") {
                parameter("language", language)
                voiceProfile?.takeIf { it != TamixaConstants.VOICE_PROFILE_DEFAULT }?.let { parameter("voiceProfile", it) }
                storySource?.takeIf { it in listOf("library", "generated") }?.let { parameter("storySource", it) }
                playbackMode?.takeIf { it in setOf("default", "my_voice", "avatar") }?.let { parameter("playbackMode", it) }
                if (voiceProfile?.startsWith("cloned:") == true) {
                    // First play generates the narration server-side (often 30–60s) with no bytes sent meanwhile,
                    // so the global 30s socket timeout must be raised too or we silently fall back to the default voice.
                    timeout {
                        requestTimeoutMillis = CLONED_VOICE_REQUEST_TIMEOUT_MS
                        socketTimeoutMillis = CLONED_VOICE_REQUEST_TIMEOUT_MS
                    }
                }
            }
            when (resp.status.value) {
                402 -> StreamUrlResult.UpgradeRequired
                in 200..299 -> {
                    val body = resp.body<StreamUrlResponse>()
                    StreamUrlResult.Url(
                        body.streamUrl,
                        body.avatarUrl,
                        body.avatarVideoUrl,
                        body.avatarStatus,
                        body.voiceFallback,
                        body.wordTimings,
                        body.durationSeconds,
                        body.narrativeScenes,
                        body.hostStoryClipUrl
                    )
                }
                else -> StreamUrlResult.NotFound
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            StreamUrlResult.NotFound
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getStreamUrl(storyId=$storyId, voice=$voiceProfile) failed", e)
            StreamUrlResult.NotFound
        }

    sealed class StreamUrlResult {
        data class Url(
            val url: String,
            val avatarUrl: String? = null,
            val avatarVideoUrl: String? = null,
            val avatarStatus: String? = null,
            val voiceFallback: Boolean = false,
            val wordTimings: List<WordTiming>? = null,
            val durationSeconds: Int? = null,
            val narrativeScenes: List<NarrativeSceneVisual>? = null,
            /** Optional muted loop video (e.g. host); main playback stays story audio. */
            val hostStoryClipUrl: String? = null
        ) : StreamUrlResult()
        data object UpgradeRequired : StreamUrlResult()
        data object NotFound : StreamUrlResult()
    }

    /**
     * Fetch conversational (rewritten) narration script for TTS fallback.
     * When backend audio stream fails, mobile uses device TTS—this script sounds warm instead of dry.
     * @return Script text or null on failure
     */
    suspend fun getNarrationScript(storyId: Long, language: String = TamixaConstants.DEFAULT_LANGUAGE): String? =
        try {
            val resp = client.get("${ApiConfig.API_VERSION}/stories/$storyId/narration-script") {
                parameter("language", language)
            }
            if (resp.status.value in 200..299) resp.body<NarrationScriptResponse>().script
            else null
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getNarrationScript(storyId=$storyId) failed", e)
            null
        }

    /** Regenerate AI cover for a story (still image provider is server-side: OpenAI or Gemini). */
    suspend fun regenerateCover(storyId: Long): Story =
        client.post("${ApiConfig.API_VERSION}/stories/$storyId/regenerate-cover").requireBodyOrThrow()

    /** Remix a story with a tweak (e.g. "make the dragon friendly"). */
    suspend fun remix(storyId: Long, remixInstruction: String): Story =
        client.post("${ApiConfig.API_VERSION}/stories/$storyId/remix") {
            setBody(RemixRequest(remixInstruction))
        }.requireBodyOrThrow()

    suspend fun getRecommended(childId: Long? = null, language: String = TamixaConstants.DEFAULT_LANGUAGE, limit: Int = TamixaConstants.RECOMMENDED_LIMIT): List<RecommendedStoryDto> =
        try {
            client.get("${ApiConfig.API_VERSION}/stories/recommended") {
                parameter("language", language)
                parameter("limit", limit)
                childId?.let { parameter("childId", it) }
            }.bodyIfSuccess() ?: emptyList()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getRecommended failed", e)
            emptyList()
        }

    suspend fun savePlaybackPosition(storyId: Long, storySource: String, positionSeconds: Int, childId: Long? = null) {
        client.post("${ApiConfig.API_VERSION}/playback/position") {
            setBody(
                SavePlaybackPositionRequest(
                    storyId = storyId,
                    storySource = storySource,
                    positionSeconds = positionSeconds,
                    childId = childId
                )
            )
        }
    }

    /** Interactive stories: saves the scene to resume at, finished activities and completion (null = unchanged). */
    suspend fun saveInteractiveProgress(
        storyId: Long,
        storySource: String,
        positionSeconds: Int,
        currentSegmentId: String? = null,
        completedActivities: List<String>? = null,
        completed: Boolean? = null,
    ) {
        try {
            client.post("${ApiConfig.API_VERSION}/playback/position") {
                setBody(
                    SavePlaybackPositionRequest(
                        storyId = storyId,
                        storySource = storySource,
                        positionSeconds = positionSeconds.coerceAtLeast(0),
                        currentSegmentId = currentSegmentId,
                        completedActivities = completedActivities,
                        completed = completed,
                    )
                )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "saveInteractiveProgress(storyId=$storyId) failed", e)
        }
    }

    /** Interactive stories: where the child left off; null when nothing is saved or the request fails. */
    suspend fun getInteractiveProgress(storyId: Long, storySource: String): InteractiveProgress? =
        try {
            client.get("${ApiConfig.API_VERSION}/playback/position") {
                parameter("storyId", storyId)
                parameter("storySource", storySource)
            }.bodyIfSuccess<PlaybackPositionResponse>()?.let {
                InteractiveProgress(it.currentSegmentId, it.completedActivities, it.completed)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getInteractiveProgress(storyId=$storyId) failed", e)
            null
        }

    suspend fun getPlaybackPosition(storyId: Long, storySource: String = TamixaConstants.STORY_SOURCE_GENERATED): Int =
        try {
            client.get("${ApiConfig.API_VERSION}/playback/position") {
                parameter("storyId", storyId)
                parameter("storySource", storySource)
            }.bodyIfSuccess<PlaybackPositionResponse>()?.positionSeconds ?: 0
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getPlaybackPosition(storyId=$storyId) failed", e)
            0
        }

    suspend fun getRecentPlayback(limit: Int = TamixaConstants.RECENT_PLAYBACK_LIMIT): List<PlaybackPositionDto> =
        try {
            client.get("${ApiConfig.API_VERSION}/playback/recent") { parameter("limit", limit) }.bodyIfSuccess()
                ?: emptyList()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getRecentPlayback failed", e)
            emptyList()
        }

    /** Title, cover, and progress from the server — use for dashboard "Continue listening" without N+1 story fetches. */
    suspend fun getRecentPlaybackEnriched(limit: Int = TamixaConstants.RECENT_PLAYBACK_LIMIT): List<PlaybackPositionEnrichedDto> =
        try {
            client.get("${ApiConfig.API_VERSION}/playback/recent") {
                parameter("limit", limit)
                parameter("enriched", true)
            }.bodyIfSuccess() ?: emptyList()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "getRecentPlaybackEnriched failed", e)
            emptyList()
        }

    suspend fun searchStories(q: String, language: String = TamixaConstants.DEFAULT_LANGUAGE, page: Int = 0, size: Int = TamixaConstants.SEARCH_PAGE_SIZE): SearchStoriesResponse =
        try {
            client.get("${ApiConfig.API_VERSION}/stories/search") {
                parameter("q", q)
                parameter("language", language)
                parameter("page", page)
                parameter("size", size)
            }.bodyIfSuccess() ?: SearchStoriesResponse(content = emptyList(), totalElements = 0)
        } catch (e: Exception) {
            TamixaLog.w("StoryApi", "searchStories(q=$q) failed", e)
            SearchStoriesResponse(content = emptyList(), totalElements = 0)
        }

    /** Report streaming metrics (latency, buffering, completion) for observability. */
    suspend fun reportStreamAnalytics(
        storyId: Long,
        streamStartLatencyMs: Double? = null,
        bufferingEvent: Boolean? = null,
        completed: Boolean? = null
    ) {
        runCatching {
            client.post("${ApiConfig.API_VERSION}/stories/stream/analytics") {
                setBody(
                    StreamAnalyticsRequest(
                        storyId = storyId,
                        streamStartLatencyMs = streamStartLatencyMs,
                        bufferingEvent = bufferingEvent,
                        completed = completed
                    )
                )
            }
        }.onFailure { e ->
            TamixaLog.w("StoryApi", "reportStreamAnalytics(storyId=$storyId) failed", e)
        }
    }
}

@kotlinx.serialization.Serializable
data class RecommendedStoryDto(
    val storyId: Long,
    val storySource: String,
    val title: String,
    val theme: String,
    val age: Int,
    val reason: String
)

@kotlinx.serialization.Serializable
data class PlaybackPositionDto(
    val storyId: Long,
    val storySource: String,
    val positionSeconds: Int,
    val updatedAt: String
)

@kotlinx.serialization.Serializable
data class PlaybackPositionEnrichedDto(
    val storyId: Long,
    val storySource: String,
    val positionSeconds: Int,
    val updatedAt: String,
    val title: String,
    val coverImageUrl: String? = null,
    val progress: Double? = null
)

/** READY [Story] for carousel rows from enriched playback (avoids extra GET /story per row). */
fun PlaybackPositionEnrichedDto.toContinueListeningStory(language: String): Story {
    val isLibrary = storySource.equals("library", ignoreCase = true)
    val p = progress
    val durationMinutes: Double = when {
        p != null && p > 0.001 -> (positionSeconds / 60.0) / p
        positionSeconds > 0 -> kotlin.math.max(positionSeconds / 60.0 * 1.25, 1.0)
        else -> 5.0
    }.coerceIn(1.0, 240.0)
    return Story(
        id = storyId,
        parentId = if (isLibrary) 0L else 1L,
        childId = null,
        content = "",
        theme = title,
        language = language,
        age = 5,
        childName = "",
        wordCount = 0,
        readingTimeMinutes = durationMinutes,
        title = title,
        moral = null,
        status = StoryStatus.READY,
        audioFileUrl = null,
        coverImageUrl = coverImageUrl,
        coverVideoUrl = null,
        createdAt = updatedAt
    )
}

@kotlinx.serialization.Serializable
internal data class PlaybackPositionResponse(
    val positionSeconds: Int,
    val currentSegmentId: String? = null,
    val completedActivities: List<String> = emptyList(),
    val completed: Boolean = false,
)

/** Where the child is in an interactive story: the scene to resume at and the activities already finished. */
data class InteractiveProgress(
    val currentSegmentId: String?,
    val completedActivities: List<String>,
    val completed: Boolean,
)

/** POST /playback/position body; field names match backend SavePositionRequest (null = leave unchanged). */
@kotlinx.serialization.Serializable
internal data class SavePlaybackPositionRequest(
    val storyId: Long,
    val storySource: String,
    val positionSeconds: Int,
    val childId: Long? = null,
    val currentSegmentId: String? = null,
    val completedActivities: List<String>? = null,
    val completed: Boolean? = null,
)

@kotlinx.serialization.Serializable
internal data class RemixRequest(val remixInstruction: String)

/** Word-level timing for transcript sync (from TTS or voice transcription). */
@kotlinx.serialization.Serializable
data class WordTiming(val word: String, val startSec: Double, val endSec: Double)

@kotlinx.serialization.Serializable
internal data class StreamUrlResponse(
    val streamUrl: String,
    val avatarUrl: String? = null,
    val avatarVideoUrl: String? = null,
    val avatarStatus: String? = null,
    val voiceFallback: Boolean = false,
    val wordTimings: List<WordTiming>? = null,
    val durationSeconds: Int? = null,
    val narrativeScenes: List<NarrativeSceneVisual>? = null,
    val hostStoryClipUrl: String? = null
)

@kotlinx.serialization.Serializable
internal data class NarrationScriptResponse(val script: String)

@kotlinx.serialization.Serializable
internal data class StreamAnalyticsRequest(
    val storyId: Long,
    val streamStartLatencyMs: Double? = null,
    val bufferingEvent: Boolean? = null,
    val completed: Boolean? = null
)

@kotlinx.serialization.Serializable
data class FavoriteStoryDto(val storyId: Long, val storySource: String)

@kotlinx.serialization.Serializable
internal data class FavoriteCheckDto(val storyId: Long, val isFavorite: Boolean)

@kotlinx.serialization.Serializable
data class SearchStoryItemDto(
    val storyId: Long,
    val storySource: String,
    val title: String? = null,
    val theme: String,
    val language: String,
    val age: Int,
    val childName: String,
    val wordCount: Int,
    val readingTimeMinutes: Double,
    val coverImageUrl: String? = null,
    val coverVideoUrl: String? = null,
    val status: String
)

@kotlinx.serialization.Serializable
data class SearchStoriesResponse(
    val content: List<SearchStoryItemDto>,
    val totalElements: Long
)
