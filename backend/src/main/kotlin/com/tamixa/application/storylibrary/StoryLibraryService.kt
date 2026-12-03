package com.tamixa.application.storylibrary

import com.tamixa.api.admin.LibraryStoryMapper
import com.tamixa.api.admin.LibraryStoryMapper.toResponse
import com.tamixa.api.admin.dto.LibraryStoryListingResponse
import com.tamixa.api.admin.dto.LibraryStoryResponse
import com.tamixa.api.admin.dto.TranslationContentEntryDto
import com.tamixa.common.ScriptLanguage
import com.tamixa.application.narration.StoryProcessingService
import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.port.StoryLibraryEventPublisherPort
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.StoryTranslationRepositoryPort
import com.tamixa.application.port.OpenAIPort
import com.tamixa.application.port.TtsMetadataCachePort
import com.tamixa.application.port.narration.StoryNarrationAudioRepositoryPort
import com.tamixa.application.port.narration.StoryNarrationScriptRepositoryPort
import com.tamixa.application.story.ContentModerationException
import com.tamixa.application.story.ModerationContext
import com.tamixa.application.story.StoryModerationService
import com.tamixa.application.story.StoryPromptTemplates
import com.tamixa.application.story.StoryPromptBuilder
import com.tamixa.application.stream.CoverImageUrlResolver
import com.tamixa.application.translation.TranslationService
import com.tamixa.infrastructure.persistence.FavoriteStoryJpaRepository
import com.tamixa.infrastructure.persistence.LibraryStoryLanguageReviewEntity
import com.tamixa.infrastructure.persistence.LibraryStoryLanguageReviewJpaRepository
import com.tamixa.infrastructure.persistence.StoryAnalyticsJpaRepository
import com.tamixa.infrastructure.persistence.StoryFeedbackJpaRepository
import com.tamixa.infrastructure.persistence.StoryPlaybackPositionJpaRepository
import com.tamixa.domain.TranslationPipelineStatus
import com.tamixa.domain.narration.NarrationAudioStatus
import com.tamixa.domain.narration.StoryNarrationScript
import com.tamixa.domain.narration.ToneMode
import com.tamixa.domain.LibraryStory
import com.tamixa.domain.StoryTranslation
import com.tamixa.infrastructure.config.AppProperties
import com.tamixa.infrastructure.observability.StoryPipelineMetrics
import com.tamixa.infrastructure.observability.PipelineProgressTracker
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import com.tamixa.application.library.LibraryStoryIllustrationService
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Lazy
import org.springframework.core.task.TaskExecutor
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper

@Service
class StoryLibraryService(
    private val repository: StoryLibraryRepositoryPort,
    private val eventPublisher: StoryLibraryEventPublisherPort,
    private val storyTranslationRepository: StoryTranslationRepositoryPort,
    private val openAI: OpenAIPort,
    private val storyPromptBuilder: StoryPromptBuilder,
    private val objectMapper: ObjectMapper,
    private val narrationAudioRepository: StoryNarrationAudioRepositoryPort,
    private val narrationScriptRepository: StoryNarrationScriptRepositoryPort,
    @Autowired(required = false) private val s3Client: S3Client?,
    @Autowired(required = false) private val ttsMetadataCache: TtsMetadataCachePort?,
    private val favoriteStoryJpaRepository: FavoriteStoryJpaRepository,
    private val storyAnalyticsJpaRepository: StoryAnalyticsJpaRepository,
    private val storyPlaybackPositionJpaRepository: StoryPlaybackPositionJpaRepository,
    private val storyFeedbackJpaRepository: StoryFeedbackJpaRepository,
    private val libraryStoryLanguageReviewJpaRepository: LibraryStoryLanguageReviewJpaRepository,
    private val appProperties: AppProperties,
    private val coverImageUrlResolver: CoverImageUrlResolver,
    private val progressTracker: PipelineProgressTracker,
    @Qualifier("triggerPipelineExecutor") private val triggerPipelineExecutor: TaskExecutor,
    @Lazy private val storyProcessingService: StoryProcessingService,
    private val storyModeration: StoryModerationService,
    private val translationService: TranslationService,
    @Lazy private val libraryStoryIllustrationService: LibraryStoryIllustrationService,
    private val storyPipelineMetrics: StoryPipelineMetrics,
    /** Resolves this service lazily so [applyAdminTranslationEditsInNewTransaction] runs through the Spring proxy (REQUIRES_NEW). */
    private val storyLibrarySelf: ObjectProvider<StoryLibraryService>,
    /** Used to verify interactive segment objects exist before rewriting graph URLs to a non-master locale. */
    private val proxyStorage: ObjectProvider<ProxyStoragePort>,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val updateSlowWarnMs = 10_000L
    private val updateSlowErrorMs = 20_000L

    companion object {
        private val languageAliases = mapOf(
            "tamil" to "ta", "english" to "en", "hindi" to "hi",
            "telugu" to "te", "kannada" to "kn", "malayalam" to "ml", "bengali" to "bn"
        )
        /**
         * Non-primary locales list via [story_translations]; standalone [LibraryStory] rows in that same language
         * (e.g. English DSG pilots) must be merged in. Cap avoids unbounded memory on huge catalogs.
         */
        private const val NON_PRIMARY_TRANSLATION_MERGE_CAP = 15_000
        private const val NON_PRIMARY_NATIVE_LANGUAGE_CAP = 1_000
        /** Tamil Unicode U+0B80–U+0BFF. When serving non-Tamil, reject title/moral that contain Tamil (wrong-language data). */
        private val TAMIL_SCRIPT = Regex("[\u0B80-\u0BFF]")
        /** Devanagari (Hindi, etc.) U+0900–U+097F. */
        private val DEVANAGARI_SCRIPT = Regex("[\u0900-\u097F]")
        /** Telugu U+0C00–U+0C7F. */
        private val TELUGU_SCRIPT = Regex("[\u0C00-\u0C7F]")
        /** Kannada U+0C80–U+0CFF. */
        private val KANNADA_SCRIPT = Regex("[\u0C80-\u0CFF]")
        /** Malayalam U+0D00–U+0D7F. */
        private val MALAYALAM_SCRIPT = Regex("[\u0D00-\u0D7F]")
        /** Script-to-language mapping for content-based language inference. Check in order; first match wins. */
        private val SCRIPT_TO_LANG = listOf(
            TAMIL_SCRIPT to "ta",
            MALAYALAM_SCRIPT to "ml",
            KANNADA_SCRIPT to "kn",
            TELUGU_SCRIPT to "te",
            DEVANAGARI_SCRIPT to "hi"
        )

        /**
         * Library locales exposed in admin (Other languages + graph locale). Keep aligned with admin
         * `LIBRARY_TAB_LANGUAGES` so per-locale payloads are never dropped when env `TRANSLATION_TARGET_LANGUAGES` is trimmed.
         */
        private val LIBRARY_CATALOG_LANGUAGE_CODES = listOf("ta", "en", "hi", "te", "kn", "ml")
    }

    /**
     * Languages admin may send for translation rows and per-locale interactive graphs.
     * Union of catalog, configured pipeline source/targets, and the story master language.
     */
    private fun libraryAdminAllowedLanguageCodes(effectiveMasterLang: String): List<String> {
        val pipelineSource =
            appProperties.translationPipeline.sourceLanguage.trim().lowercase().take(10).ifBlank { "ta" }
        val pipelineTargets =
            appProperties.translationPipeline.targetLanguages.split(",")
                .map { it.trim().lowercase().take(10) }
                .filter { it.isNotBlank() }
        val master = effectiveMasterLang.trim().lowercase().take(10).ifBlank { "ta" }
        return (LIBRARY_CATALOG_LANGUAGE_CODES + listOf(pipelineSource, master) + pipelineTargets).distinct()
    }

    /** Infers language from content script when a supported Indic script is detected. Returns null for English or ambiguous. */
    private fun inferLanguageFromScript(content: String): String? {
        if (content.isBlank()) return null
        for ((script, lang) in SCRIPT_TO_LANG) {
            if (script.containsMatchIn(content)) return lang
        }
        return null
    }

    private fun rejectIfTamilWhenNotTa(text: String?, language: String): String? {
        if (text.isNullOrBlank()) return text
        if (language.trim().lowercase() == "ta") return text
        return if (TAMIL_SCRIPT.containsMatchIn(text)) {
            log.debug("Serving lang={}: title/moral contained Tamil script (wrong-language data), returning empty", language)
            null
        } else text
    }

    /**
     * Prefer per-locale parent metadata on [StoryTranslation] when present; otherwise master fields,
     * stripping Tamil script when the playback locale is not Tamil ([rejectIfTamilWhenNotTa]).
     */
    private fun resolvedParentDiscussionPromptsForPlayback(
        translation: StoryTranslation?,
        masterPrompts: List<String>?,
        effectiveLang: String,
    ): List<String>? {
        val fromTr = translation?.parentDiscussionPrompts
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
        if (!fromTr.isNullOrEmpty()) return fromTr
        return masterPrompts
            ?.mapNotNull { p -> rejectIfTamilWhenNotTa(p, effectiveLang)?.trim()?.takeIf { it.isNotBlank() } }
            ?.takeIf { it.isNotEmpty() }
    }

    private fun resolvedParentContentNoteForPlayback(
        translation: StoryTranslation?,
        masterNote: String?,
        effectiveLang: String,
    ): String? =
        translation?.parentContentNote?.trim()?.takeIf { it.isNotBlank() }
            ?: rejectIfTamilWhenNotTa(masterNote, effectiveLang)

    private fun resolvedSpeakAlongForPlayback(
        translation: StoryTranslation?,
        masterSpeak: String?,
        effectiveLang: String,
    ): String? =
        translation?.speakAlongPrompt?.trim()?.takeIf { it.isNotBlank() }
            ?: rejectIfTamilWhenNotTa(masterSpeak, effectiveLang)

    private fun effectiveLanguage(language: String): String {
        val normalized = language.trim().lowercase()
        return languageAliases[normalized] ?: normalized
    }

    /**
     * Requested locale matches configured [com.tamixa.infrastructure.config.AppProperties.TranslationPipelineProperties.sourceLanguage]:
     * list/search themes use `library_stories` as canonical rows instead of `story_translations`.
     */
    private fun isPrimaryCatalogLanguage(effectiveLang: String): Boolean {
        val primary = appProperties.translationPipeline.sourceLanguage.trim().lowercase().take(10)
        return effectiveLang.equals(primary, ignoreCase = true)
    }

    /** Sanitize pipeline error for admin display; avoid leaking paths or internal details. */
    private fun sanitizeErrorForDisplay(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var s = raw.trim().take(250)
        // Redact absolute file paths
        s = Regex("""(?:/[\w.-]+){2,}""").replace(s) { if (it.value.length > 30) "[path redacted]" else it.value }
        s = Regex("""[A-Za-z]:\\[^\s]{20,}""").replace(s) { "[path redacted]" }
        return s.take(250)
    }

    private fun normalizeForCompare(value: String?): String =
        value?.trim()?.replace(Regex("\\s+"), " ") ?: ""

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { b -> "%02x".format(b.toInt() and 0xff) }
    }

    /**
     * Stable fingerprint of editable text for a language (title, body, moral, narration script).
     * For the **pipeline source** language, hashes **both** library master and `story_translations` row when present:
     * draft saves only update `library_stories` (translation sync runs on PUBLISHED), so using translation alone
     * missed Tamil edits and kept review badges green.
     * Other languages use the translation row only.
     */
    private fun fingerprintLanguageContent(
        story: LibraryStory,
        languageLower: String,
        pipelineSourceLangLower: String,
        translations: List<StoryTranslation>
    ): String {
        val lang = languageLower.trim().lowercase()
        val source = pipelineSourceLangLower.trim().lowercase()
        val isSource = lang == source
        val t = translations.find { it.language.trim().lowercase() == lang }
        val scriptText = t?.let { narrationScriptRepository.findByTranslationId(it.id)?.scriptText }
        val raw = if (isSource) {
            val masterBundle = listOf(
                normalizeForCompare(story.title),
                normalizeForCompare(story.content),
                normalizeForCompare(story.moral)
            ).joinToString("\u001e")
            val transBundle = if (t != null) {
                listOf(
                    normalizeForCompare(t.title),
                    normalizeForCompare(t.content),
                    normalizeForCompare(t.moral),
                    normalizeForCompare(t.parentContentNote),
                    normalizeForCompare(t.speakAlongPrompt),
                    normalizeForCompare(t.parentDiscussionPrompts?.joinToString("|")),
                ).joinToString("\u001e")
            } else {
                ""
            }
            val masterParent = listOf(
                normalizeForCompare(story.parentContentNote),
                normalizeForCompare(story.speakAlongPrompt),
                normalizeForCompare(story.parentDiscussionPrompts?.joinToString("|")),
            ).joinToString("\u001e")
            listOf(masterBundle, transBundle, normalizeForCompare(scriptText), masterParent).joinToString("\u001f")
        } else {
            val title: String?
            val content: String
            val moral: String?
            if (t != null) {
                title = t.title
                content = t.content
                moral = t.moral
            } else {
                title = null
                content = ""
                moral = null
            }
            listOf(
                normalizeForCompare(title),
                normalizeForCompare(content),
                normalizeForCompare(moral),
                normalizeForCompare(scriptText),
                normalizeForCompare(t?.parentContentNote),
                normalizeForCompare(t?.speakAlongPrompt),
                normalizeForCompare(t?.parentDiscussionPrompts?.joinToString("|")),
            ).joinToString("\u001e")
        }
        return sha256Hex(raw.toByteArray(StandardCharsets.UTF_8))
    }

    private fun hasTranslationContentChanged(
        existing: StoryTranslation?,
        incomingContent: String,
        incomingTitle: String?,
        incomingMoral: String?
    ): Boolean {
        if (existing == null) return true
        return normalizeForCompare(existing.content) != normalizeForCompare(incomingContent) ||
            normalizeForCompare(existing.title) != normalizeForCompare(incomingTitle) ||
            normalizeForCompare(existing.moral) != normalizeForCompare(incomingMoral)
    }

    /**
     * Resolves audio URL for display from story_narration_audio.
     * Used when library story audio_file_url is null but pipeline has stored audio.
     */
    fun resolveAudioFileUrlForDisplay(masterStoryId: Long, language: String): String? =
        resolveAudioFileUrl(masterStoryId, language)

    /**
     * Returns the storage path (S3 key) for narration audio, or null if not found.
     * Used by admin stream endpoint to fetch and serve audio bytes.
     */
    fun getNarrationStoragePath(masterStoryId: Long, language: String): String? =
        resolveAudioFileUrl(masterStoryId, language)?.takeIf { it.startsWith("stories/") }

    /**
     * When [com.tamixa.infrastructure.config.AppProperties.TranslationPipelineProperties.masterOnlyNarration] is true,
     * audio is always taken from the story's master language row (or legacy master `audio_file_url`), regardless of [requestedLanguage].
     */
    private fun audioLanguageForPlayback(masterStoryId: Long, requestedLanguage: String): String {
        val req = requestedLanguage.trim().lowercase().take(10)
        if (!appProperties.translationPipeline.masterOnlyNarration) return req
        val master = repository.findById(masterStoryId) ?: return req
        return master.language.trim().lowercase().take(10).ifEmpty { req }
    }

    /**
     * Resolves canonical audio path from story_narration_audio (and legacy master `audio_file_url` when applicable).
     * Ensures mobile and admin always play the same narrated audio.
     */
    private fun resolveAudioFileUrl(masterStoryId: Long, language: String): String? {
        val audioLang = audioLanguageForPlayback(masterStoryId, language)
        val translation = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, audioLang)
        if (translation != null) {
            // Prefer latest READY default-voice row. Some stories can have historical FAILED rows for the same
            // (translationId, voiceProfile), and fetching a single row can incorrectly return a stale non-READY entry.
            val narration = narrationAudioRepository.findAllByTranslationId(translation.id)
                .asSequence()
                .filter { it.voiceProfile == "default" }
                .filter { it.status == NarrationAudioStatus.READY && it.audioUrl.isNotBlank() }
                .maxByOrNull { it.createdAt }
            if (narration != null) return narration.audioUrl
        }
        // Legacy master column: only when serving master-language audio for all locales (see masterOnlyNarration).
        // When flag is off, behavior unchanged: no narration on the requested row ⇒ null (callers add ta-specific fallbacks).
        if (!appProperties.translationPipeline.masterOnlyNarration) return null
        val master = repository.findById(masterStoryId) ?: return null
        val masterLang = master.language.trim().lowercase().take(10)
        if (masterLang.isNotEmpty() && audioLang.equals(masterLang, ignoreCase = true)) {
            return master.audioFileUrl?.takeIf { it.isNotBlank() }
        }
        return null
    }

    /**
     * Returns playable audio URL for mobile: full URL when publicBaseUrl is set, else raw path.
     * Narration paths (stories/...) become {base}/audio/{path}?v={createdAt} for cache busting.
     */
    private fun resolvePlayableAudioUrl(masterStoryId: Long, language: String): String? {
        val path = resolveAudioFileUrl(masterStoryId, language) ?: return null
        val audioLang = audioLanguageForPlayback(masterStoryId, language)
        return pathToPlayableUrl(path, masterStoryId, audioLang)
    }

    private fun pathToPlayableUrl(path: String, masterStoryId: Long, language: String): String {
        val base = appProperties.audio.publicBaseUrl.trimEnd('/')
        return when {
            path.startsWith("stories/") && base.isNotBlank() -> {
                val cacheBust = runCatching {
                    val t = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, language) ?: return@runCatching null
                    narrationAudioRepository.findByTranslationIdAndVoiceProfile(t.id, "default")?.createdAt?.toEpochMilli()
                }.getOrNull()
                val suffix = cacheBust?.let { "?v=$it" } ?: ""
                "$base/audio/$path$suffix"
            }
            else -> path
        }
    }

    /**
     * Create library story from text. Audio is generated asynchronously via TTS pipeline.
     * Admin uploads text only; system generates audio automatically.
     * Validates: min word count, Tamil script (for ta), duplicate title, category required.
     */
    @Transactional
    fun create(
        title: String?,
        content: String,
        theme: String,
        category: String? = null,
        language: String = "ta",
        age: Int,
        childName: String = "Child",
        moral: String?,
        audioFileUrl: String? = null,  // Ignored; system generates audio from text
        status: String = "DRAFT",
        coverImageUrl: String? = null,
        emotionMode: String? = null,
        storyOwner: String? = null,
        convertPromptUsed: String? = null,
        /** When set (e.g. from bulk JSON estimated_duration), used instead of word-count-derived reading time. */
        estimatedReadingMinutes: Double? = null,
        parentDiscussionPrompts: List<String>? = null,
        parentContentNote: String? = null,
        speakAlongPrompt: String? = null,
        interactiveGraphJson: String? = null,
        postStoryMission: String? = null,
        postStoryResourceUrl: String? = null,
        coverVideoUrl: String? = null,
        translationContentEntries: Map<String, TranslationContentEntryDto>? = null,
        translationInteractiveGraphEntries: Map<String, String>? = null,
    ): LibraryStory {
        // Validation: category/theme required (enforced by @NotBlank on theme)
        // Min word count
        StoryLibraryValidation.validateMinWordCount(content).getOrElse { throw it }
        // Script validation: ensure content matches selected language (bulk generator + manual create)
        StoryLibraryValidation.validateScriptForLanguage(content, language).getOrElse { throw it }
        requireTitlesInLanguage(title, language.trim().lowercase().take(10), translationContentEntries)
        // Duplicate title (when title provided)
        title?.takeIf { it.isNotBlank() }?.let { t ->
            if (repository.existsByTitle(t)) {
                throw IllegalArgumentException("A story with this title already exists")
            }
        }

        val wordCount = content.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        val readingTimeMinutes =
            (estimatedReadingMinutes?.coerceIn(0.5, StoryLibraryValidation.LIBRARY_STORY_READING_TIME_MAX_MINUTES))
                ?: StoryLibraryValidation.readingTimeMinutesFromWordCount(wordCount)
        val now = java.time.Instant.now()
        val effectiveStatus = status?.take(20)?.uppercase()?.let { 
            when (it) {
                "DRAFT" -> com.tamixa.domain.LibraryStoryStatus.DRAFT
                "PUBLISHED" -> com.tamixa.domain.LibraryStoryStatus.PUBLISHED
                else -> com.tamixa.domain.LibraryStoryStatus.DRAFT
            }
        } ?: com.tamixa.domain.LibraryStoryStatus.DRAFT
        val effectiveEmotion = emotionMode?.trim()?.uppercase()?.take(20)
            ?.let { if (it in listOf("CALM", "SOOTHING", "ADVENTUROUS")) it else "CALM" } ?: "CALM"
        val prompts = parentDiscussionPrompts
            ?.mapNotNull { it.trim().takeIf { s -> s.isNotBlank() }?.take(400) }
            ?.take(10)
            ?.takeIf { it.isNotEmpty() }
        val graphJson = StoryLibraryValidation.normalizeInteractiveGraphJson(interactiveGraphJson)
        StoryLibraryValidation.validateInteractiveGraphThemeAlignment(theme, category, graphJson)
        val mission = postStoryMission?.trim()?.take(8000)?.takeIf { it.isNotBlank() }
        val resourceUrl = postStoryResourceUrl?.trim()?.take(512)?.takeIf { it.isNotBlank() }
        val story = LibraryStory(
            id = 0,
            title = title,
            content = content,
            theme = theme,
            category = category?.trim()?.take(100) ?: theme,
            language = language.trim().lowercase().take(10).ifEmpty { "ta" },
            age = StoryLibraryValidation.coerceLibraryStoryAge(age),
            childName = childName.ifBlank { "Child" }.take(255),
            wordCount = wordCount,
            readingTimeMinutes = readingTimeMinutes,
            moral = moral,
            audioFileUrl = null,  // System generates via TTS pipeline
            status = effectiveStatus,
            coverImageUrl = coverImageUrl?.take(512),
            coverVideoUrl = coverVideoUrl?.takeIf { it.isNotBlank() }?.take(512),
            createdAt = now,
            updatedAt = now,
            storyOwner = storyOwner?.trim()?.takeIf { it.isNotBlank() }?.take(255),
            convertPromptUsed = convertPromptUsed?.trim()?.takeIf { it.isNotBlank() }?.take(8000),
            emotionMode = effectiveEmotion,
            narrationApprovedAt = null,
            deletedAt = null,
            parentDiscussionPrompts = prompts,
            parentContentNote = parentContentNote?.trim()?.takeIf { it.isNotBlank() }?.take(4000),
            speakAlongPrompt = speakAlongPrompt?.trim()?.takeIf { it.isNotBlank() }?.take(500),
            interactiveGraphJson = graphJson,
            postStoryMission = mission,
            postStoryResourceUrl = resourceUrl,
        )
        val saved = repository.save(story)
        // Create initial story_translation row for the story's language so content is visible in admin (all languages) and pipeline has a row to update
        val initialTranslation = StoryTranslation(
            id = 0,
            masterStoryId = saved.id,
            language = saved.language,
            title = saved.title,
            content = saved.content,
            moral = saved.moral,
            wordCount = saved.wordCount,
            readingTimeMinutes = saved.readingTimeMinutes,
            createdAt = now,
            status = TranslationPipelineStatus.PENDING,
            retryCount = 0,
            lastError = null,
            narrationApprovedAt = null,
            parentContentNote = saved.parentContentNote?.trim()?.takeIf { it.isNotBlank() }?.take(4000),
            speakAlongPrompt = saved.speakAlongPrompt?.trim()?.takeIf { it.isNotBlank() }?.take(500),
            parentDiscussionPrompts = saved.parentDiscussionPrompts
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.takeIf { it.isNotEmpty() },
        )
        storyTranslationRepository.save(initialTranslation)
        seedSecondaryLocalesAfterLibraryStoryCreate(saved, translationContentEntries, translationInteractiveGraphEntries)
        eventPublisher.publishLibraryStoryCreated(saved.id, saved.content, saved.status.name)
        log.info("Library story created id={} language={} status={}", saved.id, saved.language, saved.status)
        return saved
    }

    /**
     * After master + primary translation row exist, optionally create other locale rows / graphs from admin create payload.
     */
    private fun seedSecondaryLocalesAfterLibraryStoryCreate(
        saved: LibraryStory,
        translationContentEntries: Map<String, TranslationContentEntryDto>?,
        translationInteractiveGraphEntries: Map<String, String>?,
    ) {
        if (translationContentEntries.isNullOrEmpty() && translationInteractiveGraphEntries.isNullOrEmpty()) return
        val masterLang = saved.language.trim().lowercase().take(10)
        val allowedLangs = libraryAdminAllowedLanguageCodes(masterLang)
        val category = saved.category ?: saved.theme
        if (!translationContentEntries.isNullOrEmpty()) {
            for ((lang, entry) in translationContentEntries) {
                val langNorm = lang.trim().lowercase().take(10)
                if (langNorm.isBlank() || langNorm !in allowedLangs || langNorm == masterLang) continue
                val hasText = entry.content.isNotBlank() || !entry.title.isNullOrBlank() || !entry.moral.isNullOrBlank()
                if (hasText) {
                    updateTranslationContent(saved.id, langNorm, entry.title, entry.content.takeIf { it.isNotBlank() }, entry.moral)
                }
                patchTranslationPostEpisode(saved.id, langNorm, entry.postStoryMission, entry.postStoryResourceUrl)
                patchTranslationParentFacing(
                    saved.id,
                    langNorm,
                    entry.parentContentNote,
                    entry.parentDiscussionPrompts,
                    entry.speakAlongPrompt,
                )
            }
        }
        if (!translationInteractiveGraphEntries.isNullOrEmpty()) {
            for ((lang, raw) in translationInteractiveGraphEntries) {
                val langNorm = lang.trim().lowercase().take(10)
                if (langNorm.isBlank() || langNorm !in allowedLangs || langNorm == masterLang) continue
                updateTranslationInteractiveGraphForAdmin(saved.id, langNorm, raw, saved.theme, category)
            }
        }
    }

    fun findById(id: Long): LibraryStory? = repository.findById(id)

    /**
     * Refuses a story title, or a per-language title, written in another language than its story
     * (e.g. a Telugu title on a Tamil story) — such titles otherwise reach review and the app unnoticed.
     */
    private fun requireTitlesInLanguage(
        masterTitle: String?,
        masterLang: String,
        translationEntries: Map<String, TranslationContentEntryDto>?,
    ) {
        if (!masterTitle.isNullOrBlank() && !ScriptLanguage.matches(masterTitle, masterLang)) {
            throw IllegalArgumentException(ScriptLanguage.titleMismatchMessage(masterTitle, masterLang))
        }
        translationEntries?.forEach { (lang, entry) ->
            val t = entry.title
            if (!t.isNullOrBlank() && !ScriptLanguage.matches(t, lang)) {
                throw IllegalArgumentException("${ScriptLanguage.nameOf(lang)} version: ${ScriptLanguage.titleMismatchMessage(t, lang)}")
            }
        }
    }

    private val preApprovalStatuses = setOf(
        com.tamixa.domain.LibraryStoryStatus.DRAFT,
        com.tamixa.domain.LibraryStoryStatus.SUBMITTED,
        com.tamixa.domain.LibraryStoryStatus.TRANSLATING,
        com.tamixa.domain.LibraryStoryStatus.TRANSLATION_FAILED,
        com.tamixa.domain.LibraryStoryStatus.CONTENT_REVIEW,
    )

    /**
     * Maintenance normalization: an approved story still in a pre-approval status (draft / translation / content
     * review) moves to AUDIO_REVIEW. It never publishes: going live is the admin's Publish action after audio review.
     */
    @Transactional
    fun normalizeMasterStatusesForApprovedStories(pageSize: Int = 200): Map<String, Any> {
        var page = 0
        var scanned = 0
        var changed = 0
        val changedIds = mutableListOf<Long>()
        while (true) {
            val result = repository.findAll(PageRequest.of(page, pageSize.coerceIn(20, 500)))
            scanned += result.numberOfElements
            result.content.forEach { story ->
                if (story.narrationApprovedAt != null && story.status in preApprovalStatuses) {
                    repository.updateStatus(story.id, com.tamixa.domain.LibraryStoryStatus.AUDIO_REVIEW)
                    changed++
                    changedIds += story.id
                }
            }
            if (result.isLast) break
            page++
        }
        return mapOf(
            "scanned" to scanned,
            "changed" to changed,
            "changedIds" to changedIds
        )
    }

    /**
     * Resolves language for admin edit form when no language param is given.
     * When master content has an Indic script that differs from story.language (e.g. bulk-generated Hindi story
     * edited to Tamil, or vice versa), return the inferred language so edit form loads the correct content.
     */
    fun resolveLanguageForAdminEdit(story: LibraryStory): String {
        val storyLang = story.language.trim().lowercase().take(10).ifEmpty { "ta" }
        val content = story.content?.trim().orEmpty()
        val inferred = inferLanguageFromScript(content)
        return if (inferred != null && inferred != storyLang) {
            log.debug("Admin edit story id={}: content has {} script, resolving language {} -> {}", story.id, inferred, storyLang, inferred)
            inferred
        } else storyLang
    }

    /**
     * After bulk create (or any master in [masterLanguage]), pre-fill [StoryTranslation] rows for all pipeline
     * target languages so the admin sees every language without waiting for the narration pipeline.
     * Uses the master's actual language as the translation source—not only [AppProperties.translationPipeline.sourceLanguage],
     * so env overrides (e.g. EN source) cannot mismatch Tamil/Hindi masters and yield empty or wrong translations.
     */
    private fun seedTranslationsForPipelineTargets(
        masterStoryId: Long,
        masterLanguage: String,
        title: String?,
        content: String,
        moral: String?
    ) {
        if (appProperties.translationPipeline.masterOnlyNarration) {
            log.debug("Skipping bulk translation seed masterStoryId={} (master-only-narration)", masterStoryId)
            return
        }
        val sourceLang = masterLanguage.trim().lowercase().take(10).ifBlank {
            appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        }
        val targets = appProperties.translationPipeline.targetLanguages
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() && it != sourceLang }
        if (targets.isEmpty()) return
        val now = java.time.Instant.now()
        val masterRow = repository.findById(masterStoryId)
        for (targetLang in targets) {
            try {
                if (storyTranslationRepository.existsByMasterStoryIdAndLanguage(masterStoryId, targetLang)) {
                    continue
                }
                val result = translationService.translateIfNeeded(
                    sourceLang = sourceLang,
                    targetLang = targetLang,
                    title = title,
                    content = content,
                    moral = moral,
                    parentContentNote = masterRow?.parentContentNote,
                    parentDiscussionPrompts = masterRow?.parentDiscussionPrompts,
                    speakAlongPrompt = masterRow?.speakAlongPrompt,
                )
                if (result.content.isBlank()) {
                    log.warn("Bulk seed translation returned empty content masterStoryId={} lang={}", masterStoryId, targetLang)
                    continue
                }
                val wordCount = result.content.split(Regex("\\s+")).filter { it.isNotBlank() }.size
                val readingTimeMinutes = (wordCount / 150.0).coerceIn(1.0, 30.0)
                storyTranslationRepository.save(
                    StoryTranslation(
                        id = 0,
                        masterStoryId = masterStoryId,
                        language = targetLang,
                        title = result.title,
                        content = result.content.take(50_000),
                        moral = result.moral?.take(2000),
                        wordCount = wordCount,
                        readingTimeMinutes = readingTimeMinutes,
                        createdAt = now,
                        status = TranslationPipelineStatus.PENDING,
                        retryCount = 0,
                        lastError = null,
                        narrationApprovedAt = null,
                        parentContentNote = result.parentContentNote?.take(4000),
                        speakAlongPrompt = result.speakAlongPrompt?.take(500),
                        parentDiscussionPrompts = result.parentDiscussionPrompts,
                    )
                )
                log.debug("Bulk seed translation saved masterStoryId={} lang={}", masterStoryId, targetLang)
            } catch (e: Exception) {
                log.warn(
                    "Bulk seed translation failed masterStoryId={} lang={}: {}",
                    masterStoryId,
                    targetLang,
                    e.message
                )
            }
        }
    }

    /**
     * @param progressCallback When set (e.g. for async jobs), called after each story with current index and result so far.
     */
    fun generateBulkStoriesWithTemplatePrompt(
        languages: List<String>,
        categories: List<String>,
        totalStories: Int,
        publish: Boolean,
        storyOwner: String?,
        /** Optional; same allowlist as parent generate; woven into bulk template via [StoryPromptBuilder.learningFocusLineForBulk]. */
        learningFocus: String? = null,
        progressCallback: ((currentIndex: Int, total: Int, createdCount: Int, failedCount: Int, created: List<Map<String, Any?>>, failed: List<Map<String, Any?>>) -> Unit)? = null
    ): Map<String, Any> {
        // Always Tamil masters (pipeline source). Request `languages` is ignored; all other app languages are filled via translation seed below.
        languages.map { effectiveLanguage(it) }.distinct().filter { it.isNotBlank() && it != "ta" }.takeIf { it.isNotEmpty() }?.let {
            log.debug("Bulk generation: ignoring requested languages {} (masters are always Tamil)", it)
        }
        val safeLanguages = listOf("ta")
        val safeCategories = StoryCategories.normalize(categories)
            .ifEmpty { StoryCategories.canonical }
        val requestedTotal = totalStories.coerceIn(1, 25)
        val bulkMaxTokens = appProperties.openai.bulkMaxTokens.coerceIn(512, 8192)

        val status = if (publish) StoryStatus.PUBLISHED else StoryStatus.DRAFT
        val created = mutableListOf<Map<String, Any?>>()
        val failed = mutableListOf<Map<String, Any?>>()
        var totalRequested = 0
        val combinations = mutableListOf<Pair<String, String>>()
        safeLanguages.forEach { lang ->
            safeCategories.forEach { category ->
                combinations.add(lang to category)
            }
        }

        repeat(requestedTotal) { idx ->
            totalRequested++
            val (language, category) = combinations[idx % combinations.size]
            log.info("Bulk story generation {}/{} lang={} category={}", idx + 1, requestedTotal, language, category)
            val prompt = buildBulkGenerationPrompt(language, category, idx, learningFocus)
            try {
                val raw = openAI.generateStory(prompt, bulkMaxTokens)
                val json = objectMapper.readTree(raw)
                val title = json.path("title").asText("").trim().ifBlank { "$category Story ${idx + 1}" }
                val themeFromJson = json.path("theme").asText("").trim().ifBlank { category }
                // Use the requested category (what we sent in the prompt) so saved stories match the user's selection; do not use AI-returned category which may be translated or wrong.
                val categoryToSave = category.take(100)
                val storyText = extractStoryTextFromBulkJson(json)
                val moral = json.path("moral").asText("").trim().ifBlank { null }
                if (storyText.isBlank()) throw IllegalArgumentException("Model returned empty story_text")
                val estimatedMinutes = parseEstimatedMinutesFromBulkJson(json)

                storyModeration.moderateBeforeSave(
                    storyText,
                    ModerationContext(promptId = "bulk-$idx", language = language, age = 7)
                )

                val titleCandidates = buildList {
                    add(title.take(255))
                    add("${title.take(220)} (${idx + 1})".take(255))
                    val stamp = System.currentTimeMillis() % 1_000_000L
                    add("${title.take(180)} (${idx + 1}) #$stamp".take(255))
                }.distinct()
                var saved: LibraryStory? = null
                var duplicateError: IllegalArgumentException? = null
                for (candidate in titleCandidates) {
                    try {
                        saved = create(
                            title = candidate,
                            content = storyText.take(50_000),
                            theme = themeFromJson.take(100),
                            category = categoryToSave,
                            language = language,
                            age = 7,
                            childName = "Child",
                            moral = moral?.take(500),
                            status = status,
                            storyOwner = storyOwner,
                            convertPromptUsed = prompt,
                            estimatedReadingMinutes = estimatedMinutes
                        )
                        break
                    } catch (e: IllegalArgumentException) {
                        if (e.message?.contains("already exists") == true) {
                            duplicateError = e
                            continue
                        }
                        throw e
                    }
                }
                val resolved = saved ?: throw (duplicateError
                    ?: IllegalStateException("Bulk story save failed after duplicate-title retries"))
                seedTranslationsForPipelineTargets(resolved.id, resolved.language, resolved.title, resolved.content, resolved.moral)
                created.add(
                    mapOf(
                        "id" to resolved.id,
                        "language" to language,
                        "category" to categoryToSave,
                        "title" to (resolved.title ?: ""),
                        "readingTimeMinutes" to resolved.readingTimeMinutes
                    )
                )
            } catch (e: ContentModerationException) {
                log.warn("Bulk story rejected by moderation idx={} lang={} category={}: {}", idx, language, category, e.message)
                failed.add(
                    mapOf(
                        "language" to language,
                        "category" to category,
                        "error" to ("content_moderation: " + (e.message?.take(200) ?: "rejected"))
                    )
                )
            } catch (e: Exception) {
                failed.add(
                    mapOf(
                        "language" to language,
                        "category" to category,
                        "error" to (e.message ?: "generation_failed")
                    )
                )
            }
            progressCallback?.invoke(idx + 1, requestedTotal, created.size, failed.size, created.toList(), failed.toList())
        }

        return mapOf(
            "requested" to totalRequested,
            "createdCount" to created.size,
            "failedCount" to failed.size,
            "publish" to publish,
            "created" to created,
            "failed" to failed
        )
    }

    /** Language code to display name and explicit instruction so the model outputs in the correct language with that language's own grammar and style. */
    private fun bulkPromptLanguageInstruction(code: String): String {
        val normalized = code.trim().lowercase()
        val name = when (normalized) {
            "ta" -> "Tamil"
            "en" -> "English"
            "hi" -> "Hindi"
            "te" -> "Telugu"
            "kn" -> "Kannada"
            "ml" -> "Malayalam"
            else -> code
        }
        val base = "CRITICAL — Output language: $name (code: $normalized). You MUST write this story entirely in $name. Every field—title, category, theme, story_text, moral—must be in $name only. Do not mix languages. Use correct $name grammar, vocabulary, and that language's own natural style as used by native speakers."
        val grammarStyleAndVocab = when (normalized) {
            "ta" -> " Tamil: use Tamil script (Unicode); proper verb forms (past/present/future suffixes), subject-object-verb order. Vocabulary: use everyday Tamil words and native terms; prefer Tamil words over English loanwords where natural; age-appropriate, simple words for children; avoid literal English translation. Use correct pronouns and number agreement."
            "en" -> " English: use standard English grammar (subject-verb-object), correct tense and agreement. Vocabulary: clear, everyday words; age-appropriate and easy to narrate; natural conversational storytelling."
            "hi" -> " Hindi: use Devanagari script; correct Hindi verb conjugation and postpositions; natural word order and honorifics. Vocabulary: common Hindi words and expressions; prefer native Hindi vocabulary where natural; age-appropriate; conversational audiobook style."
            "te" -> " Telugu: use Telugu script; correct Telugu verb forms and case suffixes; natural SOV order. Vocabulary: everyday Telugu words; native terms and expressions; age-appropriate; write as a native Telugu speaker would tell a story."
            "kn" -> " Kannada: use Kannada script; correct Kannada verb conjugation and case markers; natural word order. Vocabulary: common Kannada words; native expressions; age-appropriate; natural storytelling rhythm."
            "ml" -> " Malayalam: use Malayalam script; correct verb forms and agglutination; natural word order. Vocabulary: everyday Malayalam words; native vocabulary; age-appropriate; avoid literal translation from other languages."
            else -> ""
        }
        return base + grammarStyleAndVocab
    }

    /** Extract story_text from bulk-generation JSON; supports root or nested (e.g. data.story_text) so content is not lost. */
    private fun extractStoryTextFromBulkJson(json: com.fasterxml.jackson.databind.JsonNode): String {
        val atRoot = json.path("story_text").asText("").trim()
        if (atRoot.isNotBlank()) return atRoot
        val fromData = json.path("data").path("story_text").asText("").trim()
        if (fromData.isNotBlank()) return fromData
        val fromStory = json.path("story").path("story_text").asText("").trim()
        if (fromStory.isNotBlank()) return fromStory
        return ""
    }

    /**
     * Parses estimated narration duration from bulk JSON into minutes.
     * Accepts: number (seconds or minutes), or string like "10 min", "8 minutes", "600" (seconds).
     */
    private fun parseEstimatedMinutesFromBulkJson(json: com.fasterxml.jackson.databind.JsonNode): Double? {
        val secondsNode = json.path("estimated_duration_seconds")
        if (!secondsNode.isMissingNode && secondsNode.isNumber) {
            val sec = secondsNode.asDouble()
            if (sec > 0) return (sec / 60.0).coerceIn(0.5, 30.0)
        }
        val raw = json.path("estimated_duration").asText("").trim()
        if (raw.isBlank()) return null
        val numMatch = Regex("""(\d+(?:\.\d+)?)""").find(raw) ?: return null
        val value = numMatch.groupValues[1].toDoubleOrNull() ?: return null
        if (value <= 0) return null
        val isSeconds = raw.contains("sec", ignoreCase = true) || (!raw.contains("min", ignoreCase = true) && value >= 60)
        return if (isSeconds) (value / 60.0).coerceIn(0.5, 30.0) else value.coerceIn(0.5, 30.0)
    }

    private fun bulkLearningFocusSection(learningFocus: String?): String {
        val line = storyPromptBuilder.learningFocusLineForBulk(learningFocus)
        if (line.isBlank()) return ""
        return """
## Editor-selected learning focus (apply to every story in this request)
$line
Integrate this emphasis clearly in plot and dialogue in addition to the general educational guidelines above; do not contradict safety, cultural, or tone rules.

""".trimIndent()
    }

    private fun buildBulkGenerationPrompt(language: String, category: String, index: Int, learningFocus: String? = null): String {
        val combinedSituation = combinedSituations[index % combinedSituations.size]
        val languageInstruction = bulkPromptLanguageInstruction(language)
        val langReminder = "Remember: write the entire story and all JSON string fields in the output language specified at the top—no mixing of languages."
        val focusSection = bulkLearningFocusSection(learningFocus)
        val basePrompt = """
$languageInstruction

## Role & mandate
You are Tamixa's story designer. Generate one publication-ready story for the mobile storytelling app. Quality and safety are non-negotiable. Every story must be suitable for TTS, family listening, and Indian family-viewing standards.

## Primary structure & clarity (vocabulary is the top priority)
English is the structural reference. When the output language is not English, use the same sentence clarity (short, clear sentences; one idea per sentence; clear subject and action), then write in the target language so every sentence stays clear and easy to narrate.
• **Vocabulary first:** prefer simple, everyday words a child listener already knows in the output language. Clarity beats sounding literary; avoid rare or textbook-heavy phrasing. If you use a less common word, make its meaning obvious from context in one hearing.
• One idea per sentence. Clear subject and verb. Short to medium length. No run-ons. Natural connectors (Then… So… But… or equivalent). Every sentence easy to read aloud in one pass.
• Warm storytelling tone; no jargon. Sound like natural spoken storytelling in the output language—not literal translation phrasing or stiff textbook style.

## Continuity & narrative flow (mandatory — no gaps, no missing scenes)
• One clear timeline from opening to ending; cause and effect must be easy to follow. When time or place changes, use an explicit transition in the output language (next day, after a while, meanwhile, or natural equivalents)—never jump without orienting the listener.
• **No missing scenes:** do not skip beats or leave resolutions off-stage. Every narrative step the listener needs must appear on the page—problem, attempts, emotional turns, and resolution—with no unexplained jumps.
• No plot gaps: do not leap from problem to resolution without the key steps the story needs. Every important character or thread is introduced, developed, and closed or clearly handed off.
• Dialogue and narration must flow together: each block follows logically from the previous; no abrupt scene cuts or missing beats.

Category: {category}
Combined Situation: {combinedSituation}

## Quality bar
• Publication-ready: prose that would pass editorial review. Intellectually rich: thought-provoking, meaningful; moral that feels earned.
• Mild conflict resolved peacefully; positive, satisfying ending. Title: catchy and specific (not generic like "A Friendship Story"). Moral: one short sentence; positive value; age-appropriate; not preachy.
• Appeal to both children and adults—engaging for kids, satisfying and thoughtful for elders. Layered meaning, subtle lessons (kindness, courage, honesty, belonging).

## Tone & voice (Tamixa voice)
• Magical, comforting, and joyful. Warm, friendly, emotionally gentle. Like a trusted parent, teacher, or grandparent. No sarcasm, cynicism, or fear.
• Narration: short blocks (1–3 sentences); natural transitions ("Once upon a time…", "One day…", "Then…", "After that…" or equivalent). Dialogue simple and sparse; every sentence natural when read aloud.

## Educational perspective (Tamixa differentiator — build learning into every story)
• Build learning naturally into the plot; do not lecture. Competitors focus on entertainment only; Tamixa stories support cognitive, social-emotional, and language growth.
• Age band for this bulk prompt: assume approx. age ~7 (use ages 5–7 guidance).
• Age-banded learning design (ages 5–7): empathy and naming feelings, simple problem-solving, sequencing (first, then, last), include 2–3 "wonder words" in context.
• SEL (social-emotional learning): include 1–2 situations where characters name their feelings (happy, worried, brave, kind, proud, grateful) in the output language. Show kind or brave choices; resolve conflict through talking and understanding, not force.
• Wonder words: weave in 2–4 age-appropriate new or rich words used clearly in context. Use each word at least twice so the listener can infer meaning. No glossary needed—meaning clear from the story.
• Inference-friendly narrative: include at least one moment that rewards paying attention—e.g. a character's choice that makes sense given what happened earlier, or a gentle "what might happen next?" beat. No quizzes; the story itself should invite thinking. Avoid spelling everything out; allow the child to connect dots.
• One clear problem, one satisfying resolution: one main challenge per story. Resolution must be earned (character effort, help from others, or a lesson learned). Supports comprehension and gives a clear takeaway.
• NEP / life skills alignment: support critical thinking (characters weighing options), collaboration (helping each other), cultural awareness (respect, diversity), and values (honesty, sharing, courage) implicitly in the plot, not preachy.

{bulkLearningFocusSection}
## Storytelling Script format (story_text)
• Narrator + dialogue. Use "Character: dialogue text" or clear attribution. MUST include inline markers throughout: [Pause 500ms], [Pause 1s], [Happy tone], [Soft voice], [Warm tone], [Calm], [Whisper], [Excited]. Use them at natural break points, before/after dialogue, and at emotional beats. SSML/OpenAI TTS ready. Same requirement for every language.

## Cultural context (Indian)
• Draw on Indian folklore and mythology where appropriate: Tenali Rama–style wit and wisdom, Panchatantra-style animal tales and morals, regional folktales. Use festival themes in the output language when they fit—e.g. Diwali, Pongal, Onam, Ugadi—with names, customs, and terms in the native language (Tamil, Hindi, Telugu, Kannada, Malayalam). Keep retellings family-friendly and respectful of all communities.
• Prefer Indian village / town / nature settings. Culturally familiar names and values: kindness, friendship, honesty, courage, respect for elders. Stories should feel rooted in Indian cultural soil while inclusive for all audiences.

## Security & compliance (mandatory — zero tolerance)
• Child safety: Suitable for minors (including under 12). No violence, gore, horror, abuse, fear-inducing or distressing scenes. No dangerous or easily imitable behaviour. No self-harm, suicide, or substance use (drugs, alcohol).
• Indian compliance: Align with accepted Indian standards for children's storytelling and family viewing. Do not disparage or stereotype any religion, community, region, or language. No political messaging. No content that could be deemed hateful, discriminatory, or inflammatory under Indian norms.
• Positive values only: Respect for elders, friendship, honesty, sharing, inclusivity. Conflicts resolved peacefully. No bullying, humiliation, or negative stereotyping.
• Never include: violence, weapons, death, war, politics, religious conflict, drugs, alcohol, self-harm, advertising, brand names, real celebrities, real sensitive places, adult or romantic themes. Story must be purely fictional and uplifting.

## Length & output (target ~7–8 minutes TTS)
• Aim for **about 7–8 minutes** of narration: typically **~${StoryPromptTemplates.FULL_LENGTH_WORDS_MIN}–${StoryPromptTemplates.FULL_LENGTH_WORDS_MAX} words** of speakable content in the output language (excluding TTS marker tokens), at a moderate, clear pace for children.
• Set **estimated_duration_seconds** in JSON to match (e.g. **~${StoryPromptTemplates.FULL_LENGTH_ESTIMATED_DURATION_SECONDS_MIN}–${StoryPromptTemplates.FULL_LENGTH_ESTIMATED_DURATION_SECONDS_MAX} seconds**)—must be consistent with story length.
$langReminder
## Output contract (strict)
Return only a single valid JSON object. No markdown, no code fence, no explanatory text.
Keys exactly: "title", "category", "theme", "moral", "story_text", "estimated_duration_seconds".
- title: Catchy, specific to the story; reflects theme or main idea. Not generic.
- category: One of the standard categories that best fits the story.
- theme: Short theme phrase in the story's language.
- story_text: Full narrative in Storytelling Script format (narrator + dialogue) with tone markers; magical, comforting, joyful; SSML/OpenAI TTS ready.
- moral: One short sentence; positive value; age-appropriate; earned by the story.
- estimated_duration_seconds: Number only (e.g. 420 for ~7 minutes).
Before responding: confirm no prohibited content; confirm language and grammar; confirm JSON is valid and complete.

{
"title": "",
"category": "",
"theme": "",
"story_text": "",
"moral": "",
"estimated_duration_seconds": 0
}
""".trimIndent()
        return basePrompt
            .replace("{bulkLearningFocusSection}", focusSection)
            .replace("{category}", category)
            .replace("{combinedSituation}", combinedSituation)
    }

    private val combinedSituations = listOf(
        "A village festival day mixed with a riverside nature walk and helping neighbors",
        "A small town school event mixed with a home garden challenge and friendship misunderstanding",
        "A farm morning mixed with a temple street celebration and family teamwork",
        "A rainy day in town mixed with a village market visit and caring for animals",
        "A hill-side picnic mixed with a local library activity and learning honesty",
        "A train trip to grandparents mixed with a town park clean-up and kindness to strangers",
        "A forest-edge trail mixed with a kite festival and courage to speak the truth",
        "A beach sunrise mixed with a craft fair in town and sharing responsibility",
        "A harvest field visit mixed with a storytelling night and helping younger children",
        "A community cooking day mixed with a village sports game and respectful teamwork"
    )

    /**
     * Admin editors should show the conversational script only when the pipeline has moved past rewrite
     * and the row is not re-queued (e.g. after submit-for-review invalidation → PENDING → show source text).
     */
    private fun preferNarratedScriptForAdminEditor(
        scriptText: String?,
        translationStatus: TranslationPipelineStatus?
    ): Boolean {
        if (scriptText.isNullOrBlank()) return false
        val st = translationStatus ?: return false
        return when (st) {
            TranslationPipelineStatus.PENDING,
            TranslationPipelineStatus.TRANSLATING,
            TranslationPipelineStatus.TRANSLATION_FAILED,
            TranslationPipelineStatus.REWRITING,
            TranslationPipelineStatus.REWRITE_FAILED -> false
            else -> true
        }
    }

    /** Effective graph JSON for playback: per-translation overlay when set, otherwise master. */
    private fun resolvedInteractiveGraphJson(master: LibraryStory, translation: StoryTranslation?): String? {
        val overlay = translation?.interactiveGraphJson?.trim()?.takeIf { it.isNotBlank() }
        val base = master.interactiveGraphJson?.trim()?.takeIf { it.isNotBlank() }
        return overlay ?: base
    }

    private fun overlayInteractiveGraphNode(translation: StoryTranslation?) =
        LibraryStoryMapper.parseInteractiveGraphJson(translation?.interactiveGraphJson)

    private fun resolvedPostStoryMission(translation: StoryTranslation?, master: LibraryStory): String? =
        translation?.postStoryMission?.trim()?.takeIf { it.isNotBlank() } ?: master.postStoryMission

    private fun resolvedPostStoryResourceUrl(translation: StoryTranslation?, master: LibraryStory): String? =
        translation?.postStoryResourceUrl?.trim()?.takeIf { it.isNotBlank() } ?: master.postStoryResourceUrl

    /**
     * Updates per-locale post-episode fields only. Does not reset translation pipeline or narration approval.
     * Null mission or url means leave that column unchanged; a non-null value (including blank after trim) updates or clears the override.
     */
    private fun patchTranslationPostEpisode(masterStoryId: Long, language: String, mission: String?, url: String?) {
        if (mission == null && url == null) return
        val tr = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, language) ?: run {
            log.warn("Skipping translation post-episode patch: no row masterStoryId={} lang={}", masterStoryId, language)
            return
        }
        val newMission =
            if (mission == null) tr.postStoryMission
            else mission.trim().take(8000).takeIf { it.isNotBlank() }
        val newUrl =
            if (url == null) tr.postStoryResourceUrl
            else url.trim().take(512).takeIf { it.isNotBlank() }
        if (normalizeForCompare(newMission) == normalizeForCompare(tr.postStoryMission) &&
            normalizeForCompare(newUrl) == normalizeForCompare(tr.postStoryResourceUrl)
        ) {
            return
        }
        storyTranslationRepository.save(tr.copy(postStoryMission = newMission, postStoryResourceUrl = newUrl))
        log.info("Updated translation post-episode fields masterStoryId={} lang={}", masterStoryId, language)
    }

    /**
     * Updates per-locale parent-facing fields only. Null = leave unchanged; blank after trim clears string fields;
     * [parentDiscussionPrompts] empty list clears prompts.
     */
    private fun patchTranslationParentFacing(
        masterStoryId: Long,
        language: String,
        parentContentNote: String?,
        parentDiscussionPrompts: List<String>?,
        speakAlongPrompt: String?,
    ) {
        if (parentContentNote == null && parentDiscussionPrompts == null && speakAlongPrompt == null) return
        val tr = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, language) ?: run {
            log.warn("Skipping parent-facing patch: no translation row masterStoryId={} lang={}", masterStoryId, language)
            return
        }
        val newNote =
            if (parentContentNote == null) tr.parentContentNote
            else parentContentNote.trim().take(4000).takeIf { it.isNotBlank() }
        val newSpeak =
            if (speakAlongPrompt == null) tr.speakAlongPrompt
            else speakAlongPrompt.trim().take(500).takeIf { it.isNotBlank() }
        val newPrompts = when {
            parentDiscussionPrompts == null -> tr.parentDiscussionPrompts
            parentDiscussionPrompts.isEmpty() -> null
            else -> parentDiscussionPrompts.map { it.trim() }.filter { it.isNotBlank() }.takeIf { it.isNotEmpty() }
        }
        if (normalizeForCompare(newNote) == normalizeForCompare(tr.parentContentNote) &&
            normalizeForCompare(newSpeak) == normalizeForCompare(tr.speakAlongPrompt) &&
            normalizeForCompare(newPrompts?.joinToString("|")) == normalizeForCompare(tr.parentDiscussionPrompts?.joinToString("|"))
        ) {
            return
        }
        storyTranslationRepository.save(
            tr.copy(
                parentContentNote = newNote,
                speakAlongPrompt = newSpeak,
                parentDiscussionPrompts = newPrompts,
            )
        )
        log.info("Updated translation parent-facing fields masterStoryId={} lang={}", masterStoryId, language)
    }

    private fun interactiveSegmentStorageKeyExists(): (String) -> Boolean {
        val port = proxyStorage.getIfAvailable() ?: return { false }
        return { key -> port.getContentLength(key) != null }
    }

    /**
     * When a locale has translated text but no [StoryTranslation.interactiveGraphJson], we reuse the master's graph.
     * Segment [audioUrl] values then still point at the master's language prefix (e.g. .../stories/{id}/ta/...).
     *
     * @param requireExistingSegmentAudioForRewrite when true (parent playback), rewrite to [localeLang] only if the
     * target storage key exists so clients do not 404. When false (admin editor), always rewrite paths so the JSON
     * matches the selected source language even before English (etc.) segment TTS is uploaded.
     */
    /**
     * Interactive graph for [localeLang]. For parent playback ([requireExistingSegmentAudioForRewrite]) a graph whose
     * narration/answers are in another language is dropped, so the story plays as a normal narrated story instead
     * (e.g. English questions left on a story regenerated in Tamil). The admin editor still gets it to fix it.
     */
    private fun interactiveGraphJsonNodeForLocale(
        master: LibraryStory,
        translation: StoryTranslation?,
        localeLang: String,
        requireExistingSegmentAudioForRewrite: Boolean,
    ): JsonNode? {
        if (!requireExistingSegmentAudioForRewrite) {
            return interactiveGraphJsonNodeForLocaleUnchecked(master, translation, localeLang, requireExistingSegmentAudioForRewrite = false)
        }
        // Check the language first, on the graph without the storage lookups: the rewrite only changes segment
        // audio paths, never the spoken text. A graph in another language is dropped anyway, so this skips one
        // storage request per segment for it (about 40 for a long episode, which made the library list take ~13 s).
        val unchecked = interactiveGraphJsonNodeForLocaleUnchecked(master, translation, localeLang, requireExistingSegmentAudioForRewrite = false)
            ?: return null
        val lang = effectiveLanguage(localeLang)
        val spoken = interactiveGraphSpokenText(unchecked)
        if (spoken.isNotBlank() && !ScriptLanguage.matches(spoken, lang)) {
            log.warn(
                "Interactive part of story id={} is in {} but playback language is {}; serving it as a normal story",
                master.id, ScriptLanguage.nameOf(ScriptLanguage.detect(spoken)), lang
            )
            return null
        }
        return interactiveGraphJsonNodeForLocaleUnchecked(master, translation, localeLang, requireExistingSegmentAudioForRewrite = true)
    }

    private fun interactiveGraphJsonNodeForLocaleUnchecked(
        master: LibraryStory,
        translation: StoryTranslation?,
        localeLang: String,
        requireExistingSegmentAudioForRewrite: Boolean,
    ): JsonNode? {
        val raw = resolvedInteractiveGraphJson(master, translation) ?: return null
        val parsed = LibraryStoryMapper.parseInteractiveGraphJson(raw) ?: return null
        val masterLang = master.language.trim().lowercase().take(10).ifEmpty {
            appProperties.translationPipeline.sourceLanguage.trim().lowercase().take(10)
        }
        val target = effectiveLanguage(localeLang).trim().lowercase().take(10)
        val hasTranslationOverlay = translation?.interactiveGraphJson?.trim()?.isNotBlank() == true
        if (hasTranslationOverlay) {
            return InteractiveGraphImages.withMasterImageUrls(parsed, master.interactiveGraphJson)
        }
        if (target == masterLang) {
            return parsed
        }
        val exists: (String) -> Boolean =
            if (requireExistingSegmentAudioForRewrite) {
                interactiveSegmentStorageKeyExists()
            } else {
                { true }
            }
        return InteractiveGraphPlaybackPathRewrite.rewriteSegmentAudioStorageLanguage(
            parsed,
            master.id,
            masterLang,
            target,
            exists,
        )
    }

    private fun interactiveGraphJsonNodeForPlayback(
        master: LibraryStory,
        translation: StoryTranslation?,
        playbackLang: String,
    ): JsonNode? = interactiveGraphJsonNodeForLocale(master, translation, playbackLang, requireExistingSegmentAudioForRewrite = true)

    /** Narration text and answer labels of an interactive graph, joined; blank when the graph has none. */
    private fun interactiveGraphSpokenText(graph: JsonNode): String =
        graph.path("segments").elements().asSequence().flatMap { seg ->
            sequenceOf(seg.path("text").asText("")) +
                seg.path("choices").elements().asSequence().map { it.path("label").asText("") }
        }.filter { it.isNotBlank() }.joinToString(" ")

    /**
     * Why [publishStory] would refuse this story, as a message for the admin; null when it can be published.
     */
    fun publishBlockReason(id: Long): String? {
        val story = repository.findById(id) ?: return "Story #$id was not found."
        if (story.status != com.tamixa.domain.LibraryStoryStatus.AUDIO_REVIEW) {
            return "Story #$id is in status ${story.status}; only stories in audio review (approved, audio generated) can be published."
        }
        if (resolveAudioFileUrl(id, story.language) == null) return "Story #$id has no narration audio yet."
        interactiveGraphLanguageProblem(story)?.let { return it }
        interactiveActivityProblem(story)?.let { return it }
        return null
    }

    /** Message when an activity (game) of the story can't be played by the app, else null. */
    private fun interactiveActivityProblem(story: LibraryStory): String? {
        val problems = InteractiveActivityValidator.problems(story.interactiveGraphJson)
        if (problems.isEmpty()) return null
        return "Story #${story.id} has activities the app can't play: " + problems.take(5).joinToString("; ") +
            (if (problems.size > 5) " (and ${problems.size - 5} more)" else "") + ". Fix them in the story editor before publishing."
    }

    /** Message when the story's own interactive part is written in another language than the story, else null. */
    private fun interactiveGraphLanguageProblem(story: LibraryStory): String? {
        val graph = LibraryStoryMapper.parseInteractiveGraphJson(story.interactiveGraphJson) ?: return null
        val spoken = interactiveGraphSpokenText(graph)
        if (spoken.isBlank() || ScriptLanguage.matches(spoken, story.language)) return null
        return "The interactive questions of story #${story.id} are in ${ScriptLanguage.nameOf(ScriptLanguage.detect(spoken))} " +
            "but the story is ${ScriptLanguage.nameOf(story.language)}. Update the segment scripts, answers and segment audio " +
            "in the editor (or remove the interactive part) before publishing."
    }

    fun findByIdAndLanguage(
        id: Long,
        language: String,
        /** When true (admin GET), segment audio URLs are rewritten to [language] even if files are not in storage yet. */
        interactiveGraphForAdminEditor: Boolean = false,
    ): LibraryStoryResponse? {
        val effectiveLang = effectiveLanguage(language)
        val master = repository.findById(id) ?: return null
        val masterLang = master.language.trim().lowercase().take(10).ifEmpty {
            appProperties.translationPipeline.sourceLanguage.trim().lowercase().take(10)
        }
        val igRequireStorage = !interactiveGraphForAdminEditor
        return when {
            effectiveLang.equals(masterLang, ignoreCase = true) -> {
                val masterTranslation = storyTranslationRepository.findByMasterStoryIdAndLanguage(id, effectiveLang)
                val narratedContent = masterTranslation?.let { narrationScriptRepository.findByTranslationId(it.id)?.scriptText?.takeIf { it.isNotBlank() } }
                // Prefer translation row, then master (canonical after edits), then pipeline script —
                // old narrated script must not mask freshly submitted master/translation text.
                val displayContent = masterTranslation?.content?.takeIf { it.isNotBlank() }
                    ?: master.content.takeIf { it.isNotBlank() }
                    ?: narratedContent
                    ?: ""
                val sourceContent = masterTranslation?.content?.takeIf { it.isNotBlank() }
                    ?: master.content.takeIf { it.isNotBlank() }
                    ?: ""
                val preferNarrated = preferNarratedScriptForAdminEditor(narratedContent, masterTranslation?.status)
                val displayTitle = masterTranslation?.title?.takeIf { it.isNotBlank() } ?: master.title
                val canonicalAudio = resolvePlayableAudioUrl(id, effectiveLang)
                    ?: (master.audioFileUrl?.takeIf { it.isNotBlank() }
                        ?.let { if (it.startsWith("stories/")) pathToPlayableUrl(it, id, effectiveLang) else it })
                master.toResponse(
                    coverImageUrlResolver.resolveCoverPath(master.coverImageUrl),
                    coverImageUrlResolver.resolveCoverVideoPath(master.coverVideoUrl)
                ).copy(
                    title = displayTitle,
                    content = displayContent,
                    language = effectiveLang,
                    wordCount = masterTranslation?.wordCount ?: master.wordCount,
                    readingTimeMinutes = masterTranslation?.readingTimeMinutes ?: master.readingTimeMinutes,
                    moral = masterTranslation?.moral?.takeIf { it.isNotBlank() } ?: master.moral,
                    audioFileUrl = canonicalAudio,
                    narratedContent = narratedContent,
                    sourceContent = sourceContent,
                    preferNarratedContentForEditor = preferNarrated,
                    interactiveGraph = interactiveGraphJsonNodeForLocale(
                        master,
                        masterTranslation,
                        effectiveLang,
                        igRequireStorage,
                    ),
                    translationInteractiveGraphOverlay = overlayInteractiveGraphNode(masterTranslation),
                    postStoryMission = resolvedPostStoryMission(masterTranslation, master),
                    postStoryResourceUrl = resolvedPostStoryResourceUrl(masterTranslation, master),
                    parentDiscussionPrompts = resolvedParentDiscussionPromptsForPlayback(
                        masterTranslation,
                        master.parentDiscussionPrompts,
                        effectiveLang,
                    ),
                    parentContentNote = resolvedParentContentNoteForPlayback(
                        masterTranslation,
                        master.parentContentNote,
                        effectiveLang,
                    ),
                    speakAlongPrompt = resolvedSpeakAlongForPlayback(
                        masterTranslation,
                        master.speakAlongPrompt,
                        effectiveLang,
                    ),
                )
            }
            else -> {
                val translation = storyTranslationRepository.findByMasterStoryIdAndLanguage(id, effectiveLang)
                val narratedFromScript = translation?.let {
                    narrationScriptRepository.findByTranslationId(it.id)?.scriptText?.takeIf { it.isNotBlank() }
                }
                val contentToServe = translation?.content?.takeIf { it.isNotBlank() } ?: narratedFromScript
                if (translation != null && !contentToServe.isNullOrBlank()) {
                    log.debug("Serving translation id={} lang={} translationId={}", id, effectiveLang, translation.id)
                    val narratedContent = narratedFromScript
                    val sourceContent = translation.content?.takeIf { it.isNotBlank() } ?: ""
                    val preferNarrated = preferNarratedScriptForAdminEditor(narratedFromScript, translation.status)
                    return LibraryStoryResponse(
                        id = master.id,
                        title = rejectIfTamilWhenNotTa(translation.title, effectiveLang) ?: "",
                        content = contentToServe,
                        theme = master.theme,
                        category = master.category,
                        language = effectiveLang,
                        age = master.age,
                        childName = master.childName,
                        wordCount = translation.wordCount,
                        readingTimeMinutes = translation.readingTimeMinutes,
                        moral = rejectIfTamilWhenNotTa(translation.moral, effectiveLang) ?: "",
                        audioFileUrl = resolvePlayableAudioUrl(id, effectiveLang),
                        status = master.status.name,
                        coverImageUrl = coverImageUrlResolver.resolveCoverPath(master.coverImageUrl),
                        coverVideoUrl = coverImageUrlResolver.resolveCoverVideoPath(master.coverVideoUrl),
                        createdAt = master.createdAt,
                        modifiedAt = master.updatedAt,
                        storyOwner = master.storyOwner,
                        convertPromptUsed = master.convertPromptUsed,
                        emotionMode = master.emotionMode,
                        narrationApprovedAt = master.narrationApprovedAt,
                        narratedContent = narratedContent,
                        sourceContent = sourceContent,
                        preferNarratedContentForEditor = preferNarrated,
                        regeneratePromptLocked = master.regeneratePromptLocked,
                        regeneratePromptLockApproved = master.regeneratePromptLockApproved,
                        regeneratePromptUnlockRequestedAt = master.regeneratePromptUnlockRequestedAt,
                        parentDiscussionPrompts = resolvedParentDiscussionPromptsForPlayback(
                            translation,
                            master.parentDiscussionPrompts,
                            effectiveLang,
                        ),
                        parentContentNote = resolvedParentContentNoteForPlayback(
                            translation,
                            master.parentContentNote,
                            effectiveLang,
                        ),
                        speakAlongPrompt = resolvedSpeakAlongForPlayback(
                            translation,
                            master.speakAlongPrompt,
                            effectiveLang,
                        ),
                        interactiveGraph = interactiveGraphJsonNodeForLocale(
                            master,
                            translation,
                            effectiveLang,
                            igRequireStorage,
                        ),
                        translationInteractiveGraphOverlay = overlayInteractiveGraphNode(translation),
                        postStoryMission = resolvedPostStoryMission(translation, master),
                        postStoryResourceUrl = resolvedPostStoryResourceUrl(translation, master),
                    )
                }
                // No row or blank text: still surface script-only rows so admin sees pipeline output
                val narratedContent = narratedFromScript
                val fallbackBody = translation?.content?.takeIf { it.isNotBlank() } ?: narratedFromScript ?: ""
                val sourceContent = translation?.content?.takeIf { it.isNotBlank() } ?: ""
                val preferNarrated = preferNarratedScriptForAdminEditor(narratedFromScript, translation?.status)
                master.toResponse(
                    coverImageUrlResolver.resolveCoverPath(master.coverImageUrl),
                    coverImageUrlResolver.resolveCoverVideoPath(master.coverVideoUrl)
                ).copy(
                    title = rejectIfTamilWhenNotTa(translation?.title, effectiveLang) ?: "",
                    content = fallbackBody,
                    moral = rejectIfTamilWhenNotTa(translation?.moral, effectiveLang) ?: "",
                    wordCount = translation?.wordCount ?: 0,
                    readingTimeMinutes = translation?.readingTimeMinutes ?: 0.0,
                    language = effectiveLang,
                    audioFileUrl = null,
                    narratedContent = narratedContent,
                    sourceContent = sourceContent,
                    preferNarratedContentForEditor = preferNarrated,
                    parentDiscussionPrompts = resolvedParentDiscussionPromptsForPlayback(
                        translation,
                        master.parentDiscussionPrompts,
                        effectiveLang,
                    ),
                    parentContentNote = resolvedParentContentNoteForPlayback(
                        translation,
                        master.parentContentNote,
                        effectiveLang,
                    ),
                    speakAlongPrompt = resolvedSpeakAlongForPlayback(
                        translation,
                        master.speakAlongPrompt,
                        effectiveLang,
                    ),
                    interactiveGraph = interactiveGraphJsonNodeForLocale(
                        master,
                        translation,
                        effectiveLang,
                        igRequireStorage,
                    ),
                    translationInteractiveGraphOverlay = overlayInteractiveGraphNode(translation),
                    postStoryMission = resolvedPostStoryMission(translation, master),
                    postStoryResourceUrl = resolvedPostStoryResourceUrl(translation, master),
                )
            }
        }
    }

    fun findAll(page: Int, size: Int): Page<LibraryStory> =
        repository.findAll(PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100)))

    /**
     * Listing with projection (no content). Use for list views.
     */
    fun findListingByLanguage(language: String, page: Int, size: Int): Page<LibraryStoryListingResponse> {
        val effectiveLang = effectiveLanguage(language)
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        return when {
            isPrimaryCatalogLanguage(effectiveLang) -> repository.findListingByLanguage(effectiveLang, pageable).map { listing ->
                LibraryStoryListingResponse(
                    id = listing.id,
                    title = listing.title,
                    theme = listing.theme,
                    language = effectiveLang,
                    age = listing.age,
                    childName = listing.childName,
                    wordCount = listing.wordCount,
                    readingTimeMinutes = listing.readingTimeMinutes,
                    audioFileUrl = resolvePlayableAudioUrl(listing.id, effectiveLang),
                    status = listing.status,
                    coverImageUrl = coverImageUrlResolver.resolveCoverPath(listing.coverImageUrl),
                    coverVideoUrl = coverImageUrlResolver.resolveCoverVideoPath(listing.coverVideoUrl),
                    createdAt = listing.createdAt
                )
            }
            else -> {
                val translations = storyTranslationRepository.findListingByLanguage(effectiveLang, pageable)
                val masterIds = translations.content.map { it.masterStoryId }.distinct()
                val masters = repository.findListingByIdIn(masterIds).associateBy { it.id }
                val content = translations.content.map { t ->
                    val master = masters[t.masterStoryId]!!
                    LibraryStoryListingResponse(
                        id = master.id,
                        title = rejectIfTamilWhenNotTa(t.title, effectiveLang) ?: "",
                        theme = master.theme,
                        language = effectiveLang,
                        age = master.age,
                        childName = master.childName,
                        wordCount = t.wordCount,
                        readingTimeMinutes = t.readingTimeMinutes,
                        audioFileUrl = resolvePlayableAudioUrl(t.masterStoryId, effectiveLang),
                        status = master.status,
                        coverImageUrl = coverImageUrlResolver.resolveCoverPath(master.coverImageUrl),
                        coverVideoUrl = coverImageUrlResolver.resolveCoverVideoPath(master.coverVideoUrl),
                        createdAt = master.createdAt
                    )
                }
                PageImpl(content, translations.pageable, translations.totalElements)
            }
        }
    }

    /**
     * Same as findListingByLanguage but only stories approved for delivery (narrationApprovedAt set).
     * Used by the public API so only human-verified stories appear on the app.
     */
    fun findListingByLanguageApprovedOnly(language: String, page: Int, size: Int): Page<LibraryStoryListingResponse> {
        val effectiveLang = effectiveLanguage(language)
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        return when {
            isPrimaryCatalogLanguage(effectiveLang) -> repository.findListingByLanguageAndNarrationApproved(effectiveLang, pageable).map { listing ->
                LibraryStoryListingResponse(
                    id = listing.id,
                    title = listing.title,
                    theme = listing.theme,
                    language = effectiveLang,
                    age = listing.age,
                    childName = listing.childName,
                    wordCount = listing.wordCount,
                    readingTimeMinutes = listing.readingTimeMinutes,
                    audioFileUrl = resolvePlayableAudioUrl(listing.id, effectiveLang),
                    status = listing.status,
                    coverImageUrl = coverImageUrlResolver.resolveCoverPath(listing.coverImageUrl),
                    coverVideoUrl = coverImageUrlResolver.resolveCoverVideoPath(listing.coverVideoUrl),
                    createdAt = listing.createdAt
                )
            }
            else -> {
                val translations =
                    if (appProperties.translationPipeline.masterOnlyNarration) {
                        storyTranslationRepository.findListingByLanguageAndMasterNarrationApprovedWithMasterAudio(
                            effectiveLang,
                            pageable
                        )
                    } else {
                        storyTranslationRepository.findListingByLanguageAndMasterNarrationApproved(effectiveLang, pageable)
                    }
                val masterIds = translations.content.map { it.masterStoryId }.distinct()
                val masters = repository.findListingByIdIn(masterIds).associateBy { it.id }
                val content = translations.content.map { t ->
                    val master = masters[t.masterStoryId]!!
                    LibraryStoryListingResponse(
                        id = master.id,
                        title = rejectIfTamilWhenNotTa(t.title, effectiveLang) ?: "",
                        theme = master.theme,
                        language = effectiveLang,
                        age = master.age,
                        childName = master.childName,
                        wordCount = t.wordCount,
                        readingTimeMinutes = t.readingTimeMinutes,
                        audioFileUrl = resolvePlayableAudioUrl(t.masterStoryId, effectiveLang),
                        status = master.status,
                        coverImageUrl = coverImageUrlResolver.resolveCoverPath(master.coverImageUrl),
                        coverVideoUrl = coverImageUrlResolver.resolveCoverVideoPath(master.coverVideoUrl),
                        createdAt = master.createdAt
                    )
                }
                PageImpl(content, translations.pageable, translations.totalElements)
            }
        }
    }

    /**
     * Distinct themes (categories) for approved stories in a language.
     * Primary catalog ([isPrimaryCatalogLanguage]): from master rows. Other locales: translation-based queries.
     * Used by GET /stories/library/categories.
     */
    fun getCategories(language: String): List<String> {
        val effectiveLang = effectiveLanguage(language)
        val base = if (isPrimaryCatalogLanguage(effectiveLang)) {
            repository.findDistinctThemesByNarrationApproved(effectiveLang)
        } else if (appProperties.translationPipeline.masterOnlyNarration) {
            repository.findDistinctThemesByNarrationApprovedAndTranslationLanguageWithMasterAudio(effectiveLang)
        } else {
            repository.findDistinctThemesByNarrationApprovedAndTranslationLanguage(effectiveLang)
        }
        val funLaneFirst = listOf("Fun stories", "Funny Stories")
        val presentFun = funLaneFirst.filter { want -> base.any { it.equals(want, ignoreCase = true) } }
        val rest = base.filter { b -> funLaneFirst.none { it.equals(b, ignoreCase = true) } }
        return presentFun + rest
    }

    private fun toLibraryResponseFromApprovedNativeMaster(effectiveLang: String, story: LibraryStory): LibraryStoryResponse {
        val canonicalAudio = resolvePlayableAudioUrl(story.id, effectiveLang)
            ?: (story.audioFileUrl?.takeIf { u -> u.isNotBlank() }
                ?.let { p -> if (p.startsWith("stories/")) pathToPlayableUrl(p, story.id, effectiveLang) else p })
        val tr = storyTranslationRepository.findByMasterStoryIdAndLanguage(story.id, effectiveLang)
        return story.toResponse(
            coverImageUrlResolver.resolveCoverPath(story.coverImageUrl),
            coverImageUrlResolver.resolveCoverVideoPath(story.coverVideoUrl),
        ).copy(
            audioFileUrl = canonicalAudio,
            interactiveGraph = interactiveGraphJsonNodeForPlayback(story, tr, effectiveLang),
            translationInteractiveGraphOverlay = overlayInteractiveGraphNode(tr),
            postStoryMission = resolvedPostStoryMission(tr, story),
            postStoryResourceUrl = resolvedPostStoryResourceUrl(tr, story),
            parentDiscussionPrompts = resolvedParentDiscussionPromptsForPlayback(
                tr,
                story.parentDiscussionPrompts,
                effectiveLang,
            ),
            parentContentNote = resolvedParentContentNoteForPlayback(tr, story.parentContentNote, effectiveLang),
            speakAlongPrompt = resolvedSpeakAlongForPlayback(tr, story.speakAlongPrompt, effectiveLang),
        )
    }

    private fun toLibraryResponseFromTranslation(effectiveLang: String, t: StoryTranslation): LibraryStoryResponse {
        val master = repository.findById(t.masterStoryId)!!
        return LibraryStoryResponse(
            id = master.id,
            title = rejectIfTamilWhenNotTa(t.title, effectiveLang) ?: "",
            content = t.content,
            theme = master.theme,
            category = master.category,
            language = effectiveLang,
            age = master.age,
            childName = master.childName,
            wordCount = t.wordCount,
            readingTimeMinutes = t.readingTimeMinutes,
            moral = rejectIfTamilWhenNotTa(t.moral, effectiveLang) ?: "",
            audioFileUrl = resolvePlayableAudioUrl(t.masterStoryId, effectiveLang),
            status = master.status.name,
            coverImageUrl = coverImageUrlResolver.resolveCoverPath(master.coverImageUrl),
            coverVideoUrl = coverImageUrlResolver.resolveCoverVideoPath(master.coverVideoUrl),
            createdAt = master.createdAt,
            modifiedAt = master.updatedAt,
            storyOwner = master.storyOwner,
            convertPromptUsed = master.convertPromptUsed,
            emotionMode = master.emotionMode,
            narrationApprovedAt = master.narrationApprovedAt,
            sourceContent = t.content,
            parentDiscussionPrompts = resolvedParentDiscussionPromptsForPlayback(
                t,
                master.parentDiscussionPrompts,
                effectiveLang,
            ),
            parentContentNote = resolvedParentContentNoteForPlayback(t, master.parentContentNote, effectiveLang),
            speakAlongPrompt = resolvedSpeakAlongForPlayback(t, master.speakAlongPrompt, effectiveLang),
            interactiveGraph = interactiveGraphJsonNodeForPlayback(master, t, effectiveLang),
            translationInteractiveGraphOverlay = overlayInteractiveGraphNode(t),
            postStoryMission = resolvedPostStoryMission(t, master),
            postStoryResourceUrl = resolvedPostStoryResourceUrl(t, master),
        )
    }

    /**
     * Merges [library_stories] rows whose language already matches [effectiveLang] into the translation-based listing.
     * Without this, English-native pilots (e.g. Digital Survival) never appear when the primary catalog language is Tamil.
     */
    private fun mergeNonPrimaryLibraryListingWithNativeMasters(
        effectiveLang: String,
        page: Int,
        size: Int,
        pageable: Pageable,
        translationPagedFetcher: (Pageable) -> Page<StoryTranslation>,
        nativePagedFetcher: (Pageable) -> Page<LibraryStory>,
    ): Page<LibraryStoryResponse> {
        val head = translationPagedFetcher(PageRequest.of(0, NON_PRIMARY_TRANSLATION_MERGE_CAP))
        if (!head.isLast) {
            log.warn(
                "Non-primary library translations for language={} exceed merge cap {}; native-language library masters not merged",
                effectiveLang,
                NON_PRIMARY_TRANSLATION_MERGE_CAP,
            )
            val paged = translationPagedFetcher(pageable)
            return PageImpl(
                paged.content.map { toLibraryResponseFromTranslation(effectiveLang, it) },
                paged.pageable,
                paged.totalElements,
            )
        }
        val nativeHead = nativePagedFetcher(PageRequest.of(0, NON_PRIMARY_NATIVE_LANGUAGE_CAP))
        if (!nativeHead.isLast) {
            log.warn(
                "Native-language library rows for language={} exceed cap {}; some native masters omitted from merge",
                effectiveLang,
                NON_PRIMARY_NATIVE_LANGUAGE_CAP,
            )
        }
        val fromTranslations = head.content.map { toLibraryResponseFromTranslation(effectiveLang, it) }
        val fromNative = nativeHead.content.map { toLibraryResponseFromApprovedNativeMaster(effectiveLang, it) }
        val seen = LinkedHashSet<Long>()
        val merged = (fromNative.asSequence() + fromTranslations.asSequence())
            .filter { seen.add(it.id) }
            .sortedByDescending { it.createdAt }
            .toList()
        val fromIndex = page.coerceAtLeast(0) * size.coerceIn(1, 100)
        val slice = merged.drop(fromIndex).take(size.coerceIn(1, 100))
        return PageImpl(slice, pageable, merged.size.toLong())
    }

    /**
     * Same as [findByLanguage] but only stories approved for delivery (`narrationApprovedAt` set)
     * **and** with ready default-voice narration audio for the requested language (or legacy master `audioFileUrl` on primary-catalog masters).
     * Used by the parent app library API so titles in review or awaiting new TTS after a re-edit do not appear until audio exists.
     */
    fun findByLanguageApprovedOnly(
        language: String,
        page: Int,
        size: Int,
        theme: String? = null,
        /** When true, lists stories whose category or theme starts with "Learn" (educational hub). */
        learnHub: Boolean = false,
    ): Page<LibraryStoryResponse> {
        val effectiveLang = effectiveLanguage(language)
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        val effectiveTheme = theme?.trim()?.takeIf { it.isNotBlank() }
        val learnPrefix = "Learn"

        return when {
            isPrimaryCatalogLanguage(effectiveLang) -> {
                val pageResult = when {
                    learnHub -> repository.findByLanguageAndNarrationApprovedLearnPrefix(effectiveLang, learnPrefix, pageable)
                    effectiveTheme != null -> repository.findByLanguageAndNarrationApprovedAndTheme(effectiveLang, effectiveTheme, pageable)
                    else -> repository.findByLanguageAndNarrationApproved(effectiveLang, pageable)
                }
                pageResult.map {
                    val canonicalAudio = resolvePlayableAudioUrl(it.id, effectiveLang)
                        ?: (it.audioFileUrl?.takeIf { u -> u.isNotBlank() }
                            ?.let { p -> if (p.startsWith("stories/")) pathToPlayableUrl(p, it.id, effectiveLang) else p })
                    val tr = storyTranslationRepository.findByMasterStoryIdAndLanguage(it.id, effectiveLang)
                    it.toResponse(
                        coverImageUrlResolver.resolveCoverPath(it.coverImageUrl),
                        coverImageUrlResolver.resolveCoverVideoPath(it.coverVideoUrl)
                    ).copy(
                        audioFileUrl = canonicalAudio,
                        interactiveGraph = interactiveGraphJsonNodeForPlayback(it, tr, effectiveLang),
                        translationInteractiveGraphOverlay = overlayInteractiveGraphNode(tr),
                        parentDiscussionPrompts = resolvedParentDiscussionPromptsForPlayback(
                            tr,
                            it.parentDiscussionPrompts,
                            effectiveLang,
                        ),
                        parentContentNote = resolvedParentContentNoteForPlayback(tr, it.parentContentNote, effectiveLang),
                        speakAlongPrompt = resolvedSpeakAlongForPlayback(tr, it.speakAlongPrompt, effectiveLang),
                    )
                }
            }
            else -> {
                when {
                    learnHub && appProperties.translationPipeline.masterOnlyNarration ->
                        mergeNonPrimaryLibraryListingWithNativeMasters(
                            effectiveLang, page, size, pageable,
                            translationPagedFetcher = { p ->
                                storyTranslationRepository.findByLanguageAndMasterNarrationApprovedWithMasterAudioAndLearnPrefix(
                                    effectiveLang, learnPrefix, p,
                                )
                            },
                            nativePagedFetcher = { p ->
                                repository.findByLanguageAndNarrationApprovedLearnPrefix(effectiveLang, learnPrefix, p)
                            },
                        )
                    learnHub ->
                        mergeNonPrimaryLibraryListingWithNativeMasters(
                            effectiveLang, page, size, pageable,
                            translationPagedFetcher = { p ->
                                storyTranslationRepository.findByLanguageAndMasterNarrationApprovedAndLearnPrefix(
                                    effectiveLang, learnPrefix, p,
                                )
                            },
                            nativePagedFetcher = { p ->
                                repository.findByLanguageAndNarrationApprovedLearnPrefix(effectiveLang, learnPrefix, p)
                            },
                        )
                    appProperties.translationPipeline.masterOnlyNarration && effectiveTheme != null ->
                        mergeNonPrimaryLibraryListingWithNativeMasters(
                            effectiveLang, page, size, pageable,
                            translationPagedFetcher = { p ->
                                storyTranslationRepository.findByLanguageAndMasterNarrationApprovedWithMasterAudioAndTheme(
                                    effectiveLang, effectiveTheme, p,
                                )
                            },
                            nativePagedFetcher = { p ->
                                repository.findByLanguageAndNarrationApprovedAndTheme(effectiveLang, effectiveTheme, p)
                            },
                        )
                    appProperties.translationPipeline.masterOnlyNarration ->
                        mergeNonPrimaryLibraryListingWithNativeMasters(
                            effectiveLang, page, size, pageable,
                            translationPagedFetcher = { p ->
                                storyTranslationRepository.findByLanguageAndMasterNarrationApprovedWithMasterAudio(
                                    effectiveLang,
                                    p,
                                )
                            },
                            nativePagedFetcher = { p ->
                                repository.findByLanguageAndNarrationApproved(effectiveLang, p)
                            },
                        )
                    effectiveTheme != null ->
                        mergeNonPrimaryLibraryListingWithNativeMasters(
                            effectiveLang, page, size, pageable,
                            translationPagedFetcher = { p ->
                                storyTranslationRepository.findByLanguageAndMasterNarrationApprovedAndTheme(
                                    effectiveLang,
                                    effectiveTheme,
                                    p,
                                )
                            },
                            nativePagedFetcher = { p ->
                                repository.findByLanguageAndNarrationApprovedAndTheme(effectiveLang, effectiveTheme, p)
                            },
                        )
                    else ->
                        mergeNonPrimaryLibraryListingWithNativeMasters(
                            effectiveLang, page, size, pageable,
                            translationPagedFetcher = { p ->
                                storyTranslationRepository.findByLanguageAndMasterNarrationApproved(effectiveLang, p)
                            },
                            nativePagedFetcher = { p ->
                                repository.findByLanguageAndNarrationApproved(effectiveLang, p)
                            },
                        )
                }
            }
        }
    }

    /**
     * Primary catalog language: from `library_stories`. Other languages: `story_translations` joined with master + audio.
     */
    fun findByLanguage(language: String, page: Int, size: Int): Page<LibraryStoryResponse> {
        val effectiveLang = effectiveLanguage(language)
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        return when {
            isPrimaryCatalogLanguage(effectiveLang) -> repository.findByLanguage(effectiveLang, pageable).map {
                val canonicalAudio = resolvePlayableAudioUrl(it.id, effectiveLang)
                    ?: (it.audioFileUrl?.takeIf { u -> u.isNotBlank() }
                        ?.let { p -> if (p.startsWith("stories/")) pathToPlayableUrl(p, it.id, effectiveLang) else p })
                val tr = storyTranslationRepository.findByMasterStoryIdAndLanguage(it.id, effectiveLang)
                it.toResponse(
                    coverImageUrlResolver.resolveCoverPath(it.coverImageUrl),
                    coverImageUrlResolver.resolveCoverVideoPath(it.coverVideoUrl)
                ).copy(
                    audioFileUrl = canonicalAudio,
                    interactiveGraph = interactiveGraphJsonNodeForPlayback(it, tr, effectiveLang),
                    translationInteractiveGraphOverlay = overlayInteractiveGraphNode(tr),
                    parentDiscussionPrompts = resolvedParentDiscussionPromptsForPlayback(
                        tr,
                        it.parentDiscussionPrompts,
                        effectiveLang,
                    ),
                    parentContentNote = resolvedParentContentNoteForPlayback(tr, it.parentContentNote, effectiveLang),
                    speakAlongPrompt = resolvedSpeakAlongForPlayback(tr, it.speakAlongPrompt, effectiveLang),
                )
            }
            else -> {
                val translations = storyTranslationRepository.findByLanguage(effectiveLang, pageable)
                val content = translations.content.map { t ->
                    val master = repository.findById(t.masterStoryId)!!
                    LibraryStoryResponse(
                        id = master.id,
                        title = rejectIfTamilWhenNotTa(t.title, effectiveLang) ?: "",
                        content = t.content,
                        theme = master.theme,
                        category = master.category,
                        language = effectiveLang,
                        age = master.age,
                        childName = master.childName,
                        wordCount = t.wordCount,
                        readingTimeMinutes = t.readingTimeMinutes,
                        moral = rejectIfTamilWhenNotTa(t.moral, effectiveLang) ?: "",
                        audioFileUrl = resolvePlayableAudioUrl(t.masterStoryId, effectiveLang),
                        status = master.status.name,
                        coverImageUrl = coverImageUrlResolver.resolveCoverPath(master.coverImageUrl),
                        coverVideoUrl = coverImageUrlResolver.resolveCoverVideoPath(master.coverVideoUrl),
                        createdAt = master.createdAt,
                        modifiedAt = master.updatedAt,
                        storyOwner = master.storyOwner,
                        convertPromptUsed = master.convertPromptUsed,
                        emotionMode = master.emotionMode,
                        narrationApprovedAt = master.narrationApprovedAt,
                        sourceContent = t.content,
                        interactiveGraph = interactiveGraphJsonNodeForPlayback(master, t, effectiveLang),
                        translationInteractiveGraphOverlay = overlayInteractiveGraphNode(t),
                        postStoryMission = resolvedPostStoryMission(t, master),
                        postStoryResourceUrl = resolvedPostStoryResourceUrl(t, master),
                        parentDiscussionPrompts = resolvedParentDiscussionPromptsForPlayback(
                            t,
                            master.parentDiscussionPrompts,
                            effectiveLang,
                        ),
                        parentContentNote = resolvedParentContentNoteForPlayback(t, master.parentContentNote, effectiveLang),
                        speakAlongPrompt = resolvedSpeakAlongForPlayback(t, master.speakAlongPrompt, effectiveLang),
                    )
                }
                PageImpl(content, translations.pageable, translations.totalElements)
            }
        }
    }

    /**
     * Stories pending narration review.
     * Includes SUBMITTED / TRANSLATING (pipeline running) and CONTENT_REVIEW (awaiting approve) — unified statuses since V99.
     * Excludes approved (narrationApprovedAt not null), CHANGES_REQUESTED, REJECTED, DRAFT.
     * Used by admin "Story for review" queue.
     */
    fun findPendingNarrationReview(page: Int, size: Int): Page<LibraryStory> {
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        return repository.findByStatusPublishedAndNarrationApprovedAtNull(pageable)
    }

    /**
     * Approved stories (content approved) for "Story to Speech": trigger TTS pipeline from this queue after approval.
     * Used when audio-after-approval=true so audio is generated only after content approval.
     */
    fun findApprovedForSpeech(page: Int, size: Int): Page<LibraryStory> {
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        return repository.findByNarrationApprovedAtNotNull(pageable)
    }

    fun findAllByStatus(
        status: String?,
        page: Int,
        size: Int,
        narrationApproved: Boolean? = null
    ): Page<LibraryStory> {
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        val statuses = parseLibraryStatusFilter(status)
        return if (statuses.isNotEmpty()) {
            val names = statuses.map { it.name }
            when (narrationApproved) {
                true -> repository.findByStatusInWithProcessingFirstAndNarrationApprovedAtNotNull(names, pageable)
                false -> repository.findByStatusInWithProcessingFirstAndNarrationApprovedAtNull(names, pageable)
                null -> repository.findByStatusInWithProcessingFirst(names, pageable)
            }
        } else {
            when (narrationApproved) {
                true -> repository.findAllWithProcessingFirstAndNarrationApprovedAtNotNull(pageable)
                false -> repository.findAllWithProcessingFirstAndNarrationApprovedAtNull(pageable)
                null -> repository.findAllWithProcessingFirst(pageable)
            }
        }
    }

    /**
     * Parses the admin `status` filter into unified [com.tamixa.domain.LibraryStoryStatus] values.
     * Accepts one value or a comma-separated list (e.g. `APPROVED,AUDIO_GENERATING`).
     * Legacy pre-V99 names are mapped as in the V99 migration: PROCESSING → TRANSLATING, READY → APPROVED.
     * Unknown values → [IllegalArgumentException] (HTTP 400) instead of a 500 from JPA enum binding.
     */
    internal fun parseLibraryStatusFilter(raw: String?): Set<com.tamixa.domain.LibraryStoryStatus> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',').map { it.trim().uppercase() }.filter { it.isNotEmpty() && it != "ALL" }.map { token ->
            when (token) {
                "PROCESSING" -> com.tamixa.domain.LibraryStoryStatus.TRANSLATING
                "READY" -> com.tamixa.domain.LibraryStoryStatus.APPROVED
                else -> runCatching { com.tamixa.domain.LibraryStoryStatus.valueOf(token) }.getOrElse {
                    throw IllegalArgumentException(
                        "Unknown story status '$token'. Allowed: " +
                            com.tamixa.domain.LibraryStoryStatus.entries.joinToString(",") { it.name }
                    )
                }
            }
        }.toSet()
    }

    fun bulkPublish(ids: List<Long>): Int =
        repository.updateStatusBulk(ids, com.tamixa.domain.LibraryStoryStatus.PUBLISHED)

    private val reviewQueueStatuses = listOf(
        com.tamixa.domain.LibraryStoryStatus.CONTENT_REVIEW,
        com.tamixa.domain.LibraryStoryStatus.TRANSLATING,
        com.tamixa.domain.LibraryStoryStatus.SUBMITTED
    )

    /**
     * Request changes: send story back to author. Valid when in review queue (PUBLISHED, PROCESSING, READY) and narrationApprovedAt=null.
     */
    @Transactional
    fun requestChanges(id: Long, notes: String?): Boolean {
        val story = repository.findById(id) ?: return false
        if (story.status !in reviewQueueStatuses || story.narrationApprovedAt != null) return false
        repository.updateStatusAndReviewNotes(id, com.tamixa.domain.LibraryStoryStatus.CHANGES_REQUESTED, notes?.take(2000))
        // Reset review-cycle markers so a future submit/review starts fresh.
        repository.updateRejectMarkedAt(id, null)
        libraryStoryLanguageReviewJpaRepository.deleteByLibraryStoryId(id)
        resetPipelineStateAfterReviewTerminalDecision(id)
        log.info("Story id={} sent back for changes (pipeline statuses reset)", id)
        return true
    }

    /**
     * Reject story in review flow: sets status to REJECTED only (row stays in DB; no delete).
     * Author opens Story library → Edit, updates content, then Submit for review (PUBLISHED) to re-queue.
     * Valid when in review queue (PUBLISHED, PROCESSING, READY) and narrationApprovedAt=null.
     */
    @Transactional
    fun reject(id: Long, notes: String?): Boolean {
        val story = repository.findById(id) ?: return false
        if (story.status !in reviewQueueStatuses || story.narrationApprovedAt != null) return false
        repository.updateStatusAndReviewNotes(id, com.tamixa.domain.LibraryStoryStatus.REJECTED, notes?.take(2000))
        repository.updateRejectMarkedAt(id, null)
        libraryStoryLanguageReviewJpaRepository.deleteByLibraryStoryId(id)
        resetPipelineStateAfterReviewTerminalDecision(id)
        log.info("Story id={} rejected (pipeline statuses reset)", id)
        return true
    }

    /** Set or clear reject-marked flag (admin ticked "Reject this story" in language view). */
    @Transactional
    fun setRejectMarked(id: Long, marked: Boolean): Boolean {
        val story = repository.findById(id) ?: return false
        if (story.status !in reviewQueueStatuses || story.narrationApprovedAt != null) return false
        repository.updateRejectMarkedAt(id, if (marked) java.time.Instant.now() else null)
        log.info("Story id={} reject-marked={}", id, marked)
        return true
    }

    /**
     * Mark narration as approved for final delivery (human verification).
     * Sets narration_approved_at and status=PUBLISHED so the story appears on the app.
     * When [AppProperties.translationPipeline.autoTtsOnApprove] and [audioAfterApproval] are true and audio is still
     * needed, starts background TTS. Default is autoTtsOnApprove=false: use Narration → Generate audio after approval.
     * Valid only when story is in review queue (PUBLISHED, PROCESSING, READY) and not yet approved.
     */
    @Transactional
    fun approveNarration(id: Long): Boolean {
        val story = repository.findById(id) ?: return false
        if (story.status !in reviewQueueStatuses || story.narrationApprovedAt != null) return false
        if (!allPipelineLanguagesReviewed(id, story)) {
            log.warn("Narration approval blocked for story id={} because not all languages are reviewed", id)
            return false
        }
        onContentApproved(id)
        return true
    }

    /**
     * Content approved (either approve action): records the approval and starts audio generation. It does not go
     * live: once audio is ready an admin reviews it in AUDIO_REVIEW and clicks Publish (see publishStory and the
     * PUBLISHED-only app queries).
     */
    private fun onContentApproved(id: Long) {
        repository.updateNarrationApprovedAt(id, java.time.Instant.now())
        repository.updateRejectMarkedAt(id, null)
        val needsAudio = needsPostApprovalNarrationAudio(id)
        if (!needsAudio) {
            repository.updateStatus(id, com.tamixa.domain.LibraryStoryStatus.AUDIO_REVIEW)
            log.info("Content approved for story id={}; audio already ready for all languages, awaiting audio review + Publish", id)
        } else {
            repository.updateStatus(id, com.tamixa.domain.LibraryStoryStatus.APPROVED)
            if (appProperties.translationPipeline.autoTtsOnApprove) {
                log.info("Content approved for story id={}; generating audio (live only after audio review + Publish)", id)
                val startAudio = Runnable {
                    triggerPipelineExecutor.execute {
                        try {
                            storyProcessingService.regenerateNarration(id, null)
                            log.info("Post-approval TTS finished for story id={}", id)
                        } catch (e: Exception) {
                            log.error("Post-approval TTS failed for story id={}: {}", id, e.message, e)
                        }
                    }
                }
                // Start only once the approval is committed, so the pipeline sees it and can't race the status update.
                if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
                    org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                        object : org.springframework.transaction.support.TransactionSynchronization {
                            override fun afterCommit() = startAudio.run()
                        }
                    )
                } else {
                    startAudio.run()
                }
            } else {
                log.info("Content approved for story id={}; auto-tts-on-approve=false, generate audio from Narration", id)
            }
        }
    }

    /**
     * True when any pipeline language still needs synthesized audio after content approval
     * (e.g. [TranslationPipelineStatus.AWAITING_AUDIO], missing narration row, or not READY).
     * When false for all languages, [approveNarration] does not call regenerate (avoids wiping good audio from legacy flows).
     */
    private fun needsPostApprovalNarrationAudio(masterStoryId: Long): Boolean {
        val story = repository.findById(masterStoryId) ?: return false
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val supportedLangs = (listOf(sourceLang) + appProperties.translationPipeline.targetLanguages
            .split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }).distinct()
        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
        if (appProperties.translationPipeline.masterOnlyNarration) {
            val masterLang = story.language.trim().lowercase().take(10).ifEmpty { sourceLang }
            val translation = translations.find { it.language.equals(masterLang, ignoreCase = true) } ?: return true
            if (translation.status == TranslationPipelineStatus.AWAITING_AUDIO) return true
            if (translation.status.isFailed()) return true
            if (!story.audioFileUrl.isNullOrBlank()) return false
            val hasReady = narrationAudioRepository.existsByTranslationIdAndVoiceProfileAndStatus(
                translation.id, "default", NarrationAudioStatus.READY
            )
            return !hasReady
        }
        if (translations.any { it.status == TranslationPipelineStatus.AWAITING_AUDIO }) return true
        for (lang in supportedLangs) {
            val translation = translations.find { it.language.equals(lang, ignoreCase = true) } ?: return true
            if (translation.status.isFailed()) return true
            if (lang == sourceLang && !story.audioFileUrl.isNullOrBlank()) continue
            val hasReady = narrationAudioRepository.existsByTranslationIdAndVoiceProfileAndStatus(
                translation.id, "default", NarrationAudioStatus.READY
            )
            if (!hasReady) return true
        }
        return false
    }

    /**
     * Why [approveNarration] would refuse this story, as a message for the admin; null when it can be approved.
     */
    fun approvalBlockReason(id: Long): String? {
        val story = repository.findById(id) ?: return "Story #$id was not found."
        if (story.narrationApprovedAt != null) {
            return when (story.status) {
                com.tamixa.domain.LibraryStoryStatus.PUBLISHED -> "Story #$id is already approved and live in the app."
                else -> "Story #$id is already approved (status ${story.status}). Review its audio under Stories → Audio and click Publish."
            }
        }
        if (story.status !in reviewQueueStatuses) {
            return "Story #$id is not in review (status ${story.status}). Open it in the editor, generate translations and submit it for review first."
        }
        if (!allPipelineLanguagesReviewed(id, story)) {
            return "Mark every language as reviewed before approving story #$id (some languages are not reviewed yet, or changed after review)."
        }
        return null
    }

    /** True when every pipeline language has a translated script, so the story can be reviewed right away. */
    private fun allPipelineScriptsPresent(masterStoryId: Long): Boolean {
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val supportedLangs = (listOf(sourceLang) + appProperties.translationPipeline.targetLanguages
            .split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }).distinct()
        val byLang = storyTranslationRepository.findByMasterStoryId(masterStoryId).associateBy { it.language.trim().lowercase() }
        return supportedLangs.isNotEmpty() && supportedLangs.all { lang -> byLang[lang]?.content?.isNotBlank() == true }
    }

    private fun allPipelineLanguagesReviewed(masterStoryId: Long, story: LibraryStory): Boolean {
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val supportedLangs = (listOf(sourceLang) + appProperties.translationPipeline.targetLanguages
            .split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }).distinct()
        if (supportedLangs.isEmpty()) return false
        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
        val reviewRows = libraryStoryLanguageReviewJpaRepository.findByLibraryStoryId(masterStoryId)
        val reviewedLangs = reviewRows.map { it.language.trim().lowercase() }.toSet()
        val staleReviewed = reviewRows.mapNotNull { row ->
            val lang = row.language.trim().lowercase()
            val stored = row.contentFingerprint?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val current = fingerprintLanguageContent(story, lang, sourceLang, translations)
            if (current != stored) lang else null
        }.toSet()
        val missingLangs = supportedLangs.filter { it !in reviewedLangs }
        return missingLangs.isEmpty() && staleReviewed.isEmpty()
    }

    /**
     * Approve narration for a single language (per-language human verification).
     */
    @Transactional
    fun approveTranslationNarration(masterStoryId: Long, language: String): Boolean {
        val effectiveLang = effectiveLanguage(language)
        val existing = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, effectiveLang)
            ?: return false
        storyTranslationRepository.updateNarrationApprovedAt(masterStoryId, effectiveLang, java.time.Instant.now())
        log.info("Translation narration approved masterStoryId={} language={}", masterStoryId, effectiveLang)
        return true
    }

    /** Returns which languages have narration approved for a story (for admin list). */
    fun getTranslationNarrationApproval(masterStoryId: Long): Map<String, Boolean> =
        storyTranslationRepository.getNarrationApprovalByMasterStoryId(masterStoryId)

    /**
     * Applies admin-provided narration script text for the story's current language (translation row).
     * [patch] null = omit from JSON, leave script unchanged; empty = delete script; non-empty = upsert.
     */
    private fun applyNarratedContentPatch(masterStoryId: Long, language: String, patch: String?) {
        if (patch == null) return
        val effectiveLang = effectiveLanguage(language)
        val translation = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, effectiveLang)
            ?: run {
                log.warn("Skipping narrated content patch: no translation row for storyId={} lang={}", masterStoryId, effectiveLang)
                return
            }
        val trimmed = patch.trim()
        val existing = narrationScriptRepository.findByTranslationId(translation.id)
        if (trimmed.isEmpty()) {
            if (existing != null) {
                narrationScriptRepository.deleteByTranslationId(translation.id)
                log.info("Removed narration script after empty admin patch translationId={}", translation.id)
            }
            return
        }
        val limited = trimmed.take(50_000)
        if (existing != null) {
            if (normalizeForCompare(existing.scriptText) == normalizeForCompare(limited)) return
            narrationScriptRepository.save(existing.copy(scriptText = limited))
            log.info("Updated narration script from admin patch translationId={}", translation.id)
        } else {
            narrationScriptRepository.save(
                StoryNarrationScript(
                    id = 0L,
                    translationId = translation.id,
                    toneMode = ToneMode.CALM,
                    scriptText = limited,
                    safetyScore = 100,
                    createdAt = java.time.Instant.now()
                )
            )
            log.info("Created narration script from admin patch translationId={}", translation.id)
        }
    }

    /**
     * Update a story translation's title, content, and/or moral (per-language edit).
     * Recomputes wordCount and readingTimeMinutes when content is provided.
     * If no story_translation row exists yet for this language, creates one (from master for source language,
     * or from request body for other languages) so admin edits from Story for review succeed for all languages.
     */
    @Transactional
    fun updateTranslationContent(
        masterStoryId: Long,
        language: String,
        title: String?,
        content: String?,
        moral: String?
    ): Boolean {
        val effectiveLang = effectiveLanguage(language)
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val existing = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, effectiveLang)

        if (existing == null) {
            val master = repository.findById(masterStoryId) ?: return false
            val (newTitle, newContent, newMoral) = if (effectiveLang == sourceLang) {
                // Source language: use master content as default
                Triple(
                    title?.takeIf { it.isNotBlank() } ?: master.title,
                    content?.takeIf { it.isNotBlank() } ?: master.content,
                    moral?.takeIf { it.isNotBlank() } ?: master.moral
                )
            } else {
                // Other languages: require request body (admin is providing/editing the translation)
                val t = title?.takeIf { it.isNotBlank() }
                val c = content?.takeIf { it.isNotBlank() }
                val m = moral?.takeIf { it.isNotBlank() }
                if (c.isNullOrBlank()) return false
                Triple(t ?: "", c, m)
            }
            val wordCount = newContent.split(Regex("\\s+")).filter { it.isNotBlank() }.size
            val readingTimeMinutes = (wordCount / 150.0).coerceAtMost(5.0)
            if (effectiveLang == sourceLang) {
                repository.update(
                    master.copy(
                        title = newTitle,
                        content = newContent,
                        moral = newMoral?.take(2000),
                        wordCount = wordCount,
                        readingTimeMinutes = readingTimeMinutes,
                        updatedAt = java.time.Instant.now()
                    )
                )
            }
            val newTranslation = StoryTranslation(
                id = 0,
                masterStoryId = masterStoryId,
                language = effectiveLang,
                title = newTitle,
                content = newContent,
                moral = newMoral?.take(2000),
                wordCount = wordCount,
                readingTimeMinutes = readingTimeMinutes,
                createdAt = java.time.Instant.now(),
                status = TranslationPipelineStatus.PENDING,
                retryCount = 0,
                lastError = null,
                narrationApprovedAt = null,
                parentContentNote = if (effectiveLang == sourceLang) {
                    master.parentContentNote?.trim()?.takeIf { it.isNotBlank() }?.take(4000)
                } else {
                    null
                },
                speakAlongPrompt = if (effectiveLang == sourceLang) {
                    master.speakAlongPrompt?.trim()?.takeIf { it.isNotBlank() }?.take(500)
                } else {
                    null
                },
                parentDiscussionPrompts = if (effectiveLang == sourceLang) {
                    master.parentDiscussionPrompts
                        ?.map { it.trim() }
                        ?.filter { it.isNotBlank() }
                        ?.takeIf { it.isNotEmpty() }
                } else {
                    null
                },
            )
            storyTranslationRepository.save(newTranslation)
            log.info("Translation created for language masterStoryId={} language={}", masterStoryId, effectiveLang)
            return true
        }

        val newTitle = title?.takeIf { it.isNotBlank() } ?: existing.title
        val newContent = content?.takeIf { it.isNotBlank() } ?: existing.content
        val newMoral = moral?.takeIf { it.isNotBlank() } ?: existing.moral
        val translationChanged = normalizeForCompare(newTitle) != normalizeForCompare(existing.title) ||
            normalizeForCompare(newContent) != normalizeForCompare(existing.content) ||
            normalizeForCompare(newMoral ?: "") != normalizeForCompare(existing.moral ?: "")
        if (!translationChanged) {
            log.debug(
                "Translation unchanged; skipping save masterStoryId={} language={}",
                masterStoryId,
                effectiveLang
            )
            return true
        }
        val wordCount = newContent.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        val readingTimeMinutes = (wordCount / 150.0).coerceAtMost(5.0)
        val updated = StoryTranslation(
            id = existing.id,
            masterStoryId = existing.masterStoryId,
            language = existing.language,
            title = newTitle,
            content = newContent,
            moral = newMoral?.take(2000),
            wordCount = wordCount,
            readingTimeMinutes = readingTimeMinutes,
            createdAt = existing.createdAt,
            status = if (translationChanged) TranslationPipelineStatus.PENDING else existing.status,
            retryCount = if (translationChanged) 0 else existing.retryCount,
            lastError = if (translationChanged) null else existing.lastError,
            narrationApprovedAt = if (translationChanged) null else existing.narrationApprovedAt,
            interactiveGraphJson = existing.interactiveGraphJson,
            postStoryMission = existing.postStoryMission,
            postStoryResourceUrl = existing.postStoryResourceUrl,
            parentContentNote = existing.parentContentNote,
            speakAlongPrompt = existing.speakAlongPrompt,
            parentDiscussionPrompts = existing.parentDiscussionPrompts,
        )
        storyTranslationRepository.save(updated)
        narrationScriptRepository.deleteByTranslationId(existing.id)
        repository.updateNarrationApprovedAt(masterStoryId, null)
        storyLibrarySelf.getObject().invalidateNarrationAudioForLanguages(masterStoryId, listOf(effectiveLang))
        log.info(
            "Translation changed; reset approval/audio state masterStoryId={} language={} and moved translation to PENDING",
            masterStoryId,
            effectiveLang
        )
        log.info("Translation updated masterStoryId={} language={}", masterStoryId, effectiveLang)
        return true
    }

    fun requestRegeneratePromptUnlock(masterStoryId: Long): Boolean {
        if (repository.findById(masterStoryId) == null) return false
        repository.updateRegeneratePromptUnlockRequestedAt(masterStoryId, java.time.Instant.now())
        log.info("Regenerate-with-prompt unlock requested masterStoryId={}", masterStoryId)
        return true
    }

    fun approveRegeneratePromptUnlock(masterStoryId: Long): Boolean {
        if (repository.findById(masterStoryId) == null) return false
        repository.approveRegeneratePromptUnlock(masterStoryId)
        log.info("Regenerate-with-prompt unlock approved masterStoryId={}", masterStoryId)
        return true
    }

    fun bulkUpdateCategory(ids: List<Long>, theme: String): Int =
        repository.updateThemeBulk(ids, theme.trim().take(100))

    /**
     * Clear library story audio_file_url so only story_narration_audio is used for serving.
     * Legacy story_audio table removed; this only clears library_stories.audio_file_url.
     */
    @Transactional
    fun clearLegacyAudio(): Triple<Int, Int, Int> {
        val clearedUrls = repository.clearAllAudioUrls()
        log.info("Legacy audio URLs cleared: library stories audio_file_url cleared={}", clearedUrls)
        return Triple(0, clearedUrls, 0)
    }

    /**
     * Clear narration audio (and S3 objects) for the given languages before republish/regenerate.
     * Deletes story_narration_audio rows, S3 objects, and clears audio_file_url when source lang is included.
     * Uses REQUIRES_NEW so changes commit immediately; pipeline-status API will see PENDING before pipeline runs.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun invalidateNarrationAudioForLanguages(masterStoryId: Long, languages: List<String>): Int {
        if (languages.isEmpty()) return 0
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val masterLang = repository.findById(masterStoryId)?.language?.trim()?.lowercase()?.take(10)
        var totalDeleted = 0
        val allKeys = mutableSetOf<String>()
        val s3Enabled = s3Client != null && appProperties.storage.type == "s3"
        for (lang in languages.distinct()) {
            val translation = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, lang) ?: continue
            val narrationRows = narrationAudioRepository.findAllByTranslationId(translation.id)
            if (s3Enabled) {
                for (row in narrationRows) {
                    val u = row.audioUrl ?: continue
                    val k = when {
                        u.startsWith("stories/") -> u
                        "/stories/" in u -> u.substringAfter("/stories/").let { "stories/$it" }
                        else -> null
                    }
                    if (k != null) allKeys.add(k)
                }
            }
            narrationAudioRepository.deleteByTranslationId(translation.id)
            storyTranslationRepository.atomicStatusUpdate(translation.id, TranslationPipelineStatus.PENDING, null)
            totalDeleted += narrationRows.size
        }
        // Blocking delete avoids a race where async deletion can remove freshly regenerated files
        // that reuse the same S3 keys (e.g. stories/{id}/{lang}/v1.mp3).
        deleteS3KeysBlocking(allKeys, "invalidate-narration masterStoryId=$masterStoryId")
        val clearsMasterLegacyAudio = if (appProperties.translationPipeline.masterOnlyNarration) {
            (masterLang != null && languages.any { it.equals(masterLang, ignoreCase = true) }) ||
                languages.any { it.equals(sourceLang, ignoreCase = true) }
        } else {
            languages.any { it.equals(sourceLang, ignoreCase = true) }
        }
        if (clearsMasterLegacyAudio) {
            repository.clearAudioUrl(masterStoryId)
        }
        progressTracker.clearProcessing(masterStoryId)
        ttsMetadataCache?.invalidateForStory(masterStoryId, languages)
        log.info("Invalidated narration audio for story id={} languages={} (deleted {} rows, S3 objects removed)", masterStoryId, languages, totalDeleted)
        return totalDeleted
    }

    /**
     * Clear stale narration audio for one language when the file is missing in S3 (e.g. after NoSuchKey on preview).
     * Deletes the default-voice narration row and sets translation status to PENDING so pipeline status and next
     * preview request reflect that audio needs to be regenerated.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun clearStaleNarrationAudioForLanguage(masterStoryId: Long, language: String): Boolean {
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val effectiveLang = language.trim().lowercase().take(10)
        val translation = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, effectiveLang) ?: return false
        narrationAudioRepository.deleteByTranslationIdAndVoiceProfile(translation.id, "default")
        storyTranslationRepository.atomicStatusUpdate(translation.id, TranslationPipelineStatus.PENDING, "Audio missing in S3; cleared for regeneration")
        if (effectiveLang == sourceLang) {
            repository.clearAudioUrl(masterStoryId)
        }
        progressTracker.clearProcessing(masterStoryId)
        log.info("Cleared stale narration audio for story id={} lang={} (S3 file missing)", masterStoryId, effectiveLang)
        return true
    }

    /**
     * Clear stale narration by S3 key when the file is missing in storage. Finds the narration row by matching
     * audioUrl to the key (so language param mismatch with DB does not prevent clearing). Use when NoSuchKey
     * occurs so pipeline status stops showing "Done" for that story.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun clearStaleNarrationByStorageKey(masterStoryId: Long, storageKey: String): Boolean {
        if (!storageKey.startsWith("stories/")) return false
        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
        if (translations.isEmpty()) return false
        val translationIds = translations.map { it.id }
        val narrations = narrationAudioRepository.findByTranslationIdInAndVoiceProfile(translationIds, "default")
        val match = narrations.find { it.audioUrl?.trim() == storageKey.trim() } ?: return false
        val translation = translations.find { it.id == match.translationId } ?: return false
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        narrationAudioRepository.deleteByTranslationIdAndVoiceProfile(translation.id, "default")
        storyTranslationRepository.atomicStatusUpdate(translation.id, TranslationPipelineStatus.PENDING, "Audio missing in S3; cleared for regeneration")
        if (translation.language.trim().lowercase() == sourceLang) {
            repository.clearAudioUrl(masterStoryId)
        }
        progressTracker.clearProcessing(masterStoryId)
        log.info("Cleared stale narration by key for story id={} translationId={} key={}", masterStoryId, translation.id, storageKey)
        return true
    }

    /**
     * Reset narration status for a story so it shows as Pending and admin can run "Regenerate audio".
     * Clears all narration rows and translation status for this story (DB only; does not delete from S3).
     * Use when audio is missing in S3 but status still shows "Done" — then run Regenerate audio.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun resetNarrationStatusForStory(masterStoryId: Long): Int {
        if (repository.findById(masterStoryId) == null) return 0
        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
        var cleared = 0
        for (t in translations) {
            narrationAudioRepository.deleteByTranslationId(t.id)
            storyTranslationRepository.atomicStatusUpdate(t.id, TranslationPipelineStatus.PENDING, "Reset for regeneration")
            cleared++
        }
        repository.clearAudioUrl(masterStoryId)
        progressTracker.clearProcessing(masterStoryId)
        log.info("Reset narration status for story id={} ({} translation(s)); ready for Regenerate audio", masterStoryId, cleared)
        return cleared
    }

    /** Reset stuck translations (REWRITING, TRANSLATING, TTS_PROCESSING) to PENDING for a story. Returns count reset. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun resetStuckTranslationsToPending(masterStoryId: Long): Int {
        val stuck = listOf(
            TranslationPipelineStatus.REWRITING,
            TranslationPipelineStatus.TRANSLATING,
            TranslationPipelineStatus.TTS_PROCESSING
        )
        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
            .filter { it.status in stuck }
        translations.forEach {
            storyTranslationRepository.atomicStatusUpdate(it.id, TranslationPipelineStatus.PENDING, null)
        }
        progressTracker.clearProcessing(masterStoryId)
        log.info("Reset {} stuck translation(s) to PENDING for masterStoryId={}", translations.size, masterStoryId)
        return translations.size
    }

    /**
     * Full recovery for one story: clear narration rows, reset translation status to PENDING,
     * clear retry counters/errors, and clear master audio URL so pipeline can rerun cleanly.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun resetNarrationAndRetryStateForStory(masterStoryId: Long): Int {
        if (repository.findById(masterStoryId) == null) return 0
        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
        translations.forEach { t ->
            narrationAudioRepository.deleteByTranslationId(t.id)
            storyTranslationRepository.atomicStatusUpdate(t.id, TranslationPipelineStatus.PENDING, null)
        }
        storyTranslationRepository.resetRetryCountByMasterStoryId(masterStoryId)
        repository.clearAudioUrl(masterStoryId)
        progressTracker.clearProcessing(masterStoryId)
        log.info(
            "Recovered story for full rerun id={} translations={} (status=PENDING, retry=0, errors cleared, audio cleared)",
            masterStoryId,
            translations.size
        )
        return translations.size
    }

    /**
     * Nuclear cleanup: delete ALL narration audio, S3 objects, and clear audio_file_url.
     * Use when cache/audio is corrupted or stale. Pipeline will regenerate on next approval or trigger.
     */
    @Transactional
    fun clearAllNarrationAndAudio(): Map<String, Int> {
        val narrationRows = narrationAudioRepository.findAll()
        val narrationS3Keys = narrationRows.mapNotNull { it.audioUrl?.takeIf { u -> u.startsWith("stories/") } }.toSet()
        var s3NarrationDeleted = 0
        if (s3Client != null && narrationS3Keys.isNotEmpty() && appProperties.storage.type == "s3") {
            val bucket = appProperties.storage.effectiveS3Bucket
            for (key in narrationS3Keys) {
                try {
                    s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build())
                    s3NarrationDeleted++
                } catch (e: Exception) {
                    log.warn("S3 delete failed for narration key={}: {}", key, e.message)
                }
            }
        }
        narrationAudioRepository.deleteAll()
        val (deletedLegacy, clearedUrls, s3LegacyDeleted) = clearLegacyAudio()
        log.info("Clear-all complete: narration_audio deleted={}, S3 narration={}, legacy_audio={}, urls_cleared={}, S3 legacy={}",
            narrationRows.size, s3NarrationDeleted, deletedLegacy, clearedUrls, s3LegacyDeleted)
        return mapOf(
            "narrationAudioDeleted" to narrationRows.size,
            "s3NarrationDeleted" to s3NarrationDeleted,
            "storyAudioDeleted" to deletedLegacy,
            "audioUrlsCleared" to clearedUrls,
            "s3LegacyDeleted" to s3LegacyDeleted
        )
    }

    /**
     * Soft-delete: hides story from app and admin lists; row kept for [AppProperties.libraryStorySoftDelete.retentionDays]
     * (default 30) then removed by [permanentlyPurgeExpiredSoftDeletes]. Cleans favorites/analytics/playback/feedback now.
     */
    @Transactional
    fun deleteById(id: Long): Boolean {
        if (repository.findById(id) == null) return false
        cleanupRelatedData(id)
        progressTracker.clearProcessing(id)
        val now = java.time.Instant.now()
        if (!repository.markSoftDeleted(id, now)) return false
        log.info(
            "Library story id={} soft-deleted at {} (permanent purge after {} days unless restored)",
            id,
            now,
            appProperties.libraryStorySoftDelete.retentionDays
        )
        return true
    }

    /**
     * Bulk soft-delete. Returns count of stories moved to retention.
     */
    @Transactional
    fun deleteByIds(ids: List<Long>): Int {
        if (ids.isEmpty()) return 0
        val existing = ids.filter { repository.findById(it) != null }
        val now = java.time.Instant.now()
        var n = 0
        for (storyId in existing) {
            cleanupRelatedData(storyId)
            progressTracker.clearProcessing(storyId)
            if (repository.markSoftDeleted(storyId, now)) n++
        }
        log.info("Library stories soft-deleted count={} ids={}", n, existing)
        return n
    }

    fun findSoftDeleted(page: Int, size: Int): Page<LibraryStory> {
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        return repository.findSoftDeleted(pageable)
    }

    @Transactional
    fun restoreSoftDeletedLibraryStory(id: Long): Boolean = repository.restoreSoftDeleted(id)

    /**
     * Permanently removes rows soft-deleted longer than retention. Intended for scheduled job.
     * Not transactional as a whole so one failure does not roll back prior deletes.
     */
    fun permanentlyPurgeExpiredSoftDeletes(): Int {
        val days = appProperties.libraryStorySoftDelete.retentionDays.coerceIn(1, 3650)
        val cutoff = java.time.Instant.now().minusSeconds(days * 86400)
        val ids = repository.findIdsSoftDeletedBefore(cutoff)
        var n = 0
        for (id in ids) {
            try {
                repository.hardDeleteById(id)
                n++
                log.info("Library story id={} permanently purged (soft-deleted before {})", id, cutoff)
            } catch (e: Exception) {
                log.error("Permanent purge failed library story id={}", id, e)
            }
        }
        return n
    }

    private fun cleanupRelatedData(storyId: Long) {
        // Do NOT delete family voice recordings: they are the parent's voice profile used for any story.
        favoriteStoryJpaRepository.deleteByStoryIdAndStorySource(storyId, "library")
        storyAnalyticsJpaRepository.deleteByStoryIdAndStorySource(storyId, "library")
        storyPlaybackPositionJpaRepository.deleteByStoryIdAndStorySource(storyId, "library")
        storyFeedbackJpaRepository.deleteByStoryIdAndStorySource(storyId, "library")
    }

    /** Best-effort S3 cleanup off the request thread so admin PUT does not hit multi‑minute client timeouts. */
    private fun deleteS3KeysAsync(keys: Collection<String>, context: String) {
        val client = s3Client
        if (keys.isEmpty() || client == null || appProperties.storage.type != "s3") return
        val bucket = appProperties.storage.effectiveS3Bucket
        val deduped = keys.filter { it.isNotBlank() }.toSet()
        if (deduped.isEmpty()) return
        triggerPipelineExecutor.execute {
            for (key in deduped) {
                try {
                    client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build())
                } catch (e: Exception) {
                    log.warn("Async S3 delete failed context={} key={}: {}", context, key, e.message)
                }
            }
            log.info("Async S3 delete finished context={} keyCount={}", context, deduped.size)
        }
    }

    /** Synchronous/best-effort delete used before immediate regeneration to avoid stale-key races. */
    private fun deleteS3KeysBlocking(keys: Collection<String>, context: String) {
        val client = s3Client
        if (keys.isEmpty() || client == null || appProperties.storage.type != "s3") return
        val bucket = appProperties.storage.effectiveS3Bucket
        val deduped = keys.filter { it.isNotBlank() }.toSet()
        if (deduped.isEmpty()) return
        for (key in deduped) {
            try {
                client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build())
            } catch (e: Exception) {
                log.warn("S3 delete failed context={} key={}: {}", context, key, e.message)
            }
        }
        log.info("S3 delete finished context={} keyCount={}", context, deduped.size)
    }

    /**
     * Removes `library_stories.audio_file_url` and, when it points at our bucket (`stories/...`), deletes that object from S3.
     */
    private fun deleteLegacyMasterAudioAndClearUrl(masterStoryId: Long) {
        val story = repository.findById(masterStoryId) ?: return
        val raw = story.audioFileUrl?.trim()?.takeIf { it.isNotBlank() } ?: run {
            repository.clearAudioUrl(masterStoryId)
            return
        }
        val key = when {
            raw.startsWith("stories/") -> raw
            "/stories/" in raw -> raw.substringAfter("/stories/").let { "stories/$it" }
            else -> null
        }
        repository.clearAudioUrl(masterStoryId)
        if (key != null) {
            deleteS3KeysAsync(listOf(key), "legacy-master-audio masterStoryId=$masterStoryId")
        }
    }

    /**
     * After admin **rejects** or **requests changes**: clear in-memory pipeline claim, remove narration rows
     * (and S3 objects when configured), delete legacy master audio (S3 + DB), and set every translation to `PENDING`
     * with no last error, zero retries, and no per-language narration approval.
     *
     * Preserves translation **text** so localized copy is not lost; only pipeline / audio state is reset so
     * the admin "Pipeline" column and the next submit/review cycle start from a consistent baseline.
     */
    private fun resetPipelineStateAfterReviewTerminalDecision(masterStoryId: Long) {
        progressTracker.clearProcessing(masterStoryId)
        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
        if (translations.isEmpty()) {
            deleteLegacyMasterAudioAndClearUrl(masterStoryId)
            log.debug("Review terminal pipeline reset: masterStoryId={} has no translations", masterStoryId)
            return
        }
        val terminalResetKeys = mutableSetOf<String>()
        val s3Enabled = s3Client != null && appProperties.storage.type == "s3"
        for (t in translations) {
            val narrationRows = narrationAudioRepository.findAllByTranslationId(t.id)
            if (s3Enabled) {
                for (row in narrationRows) {
                    val u = row.audioUrl ?: continue
                    val k = when {
                        u.startsWith("stories/") -> u
                        "/stories/" in u -> u.substringAfter("/stories/").let { "stories/$it" }
                        else -> null
                    }
                    if (k != null) terminalResetKeys.add(k)
                }
            }
            narrationAudioRepository.deleteByTranslationId(t.id)
        }
        deleteS3KeysAsync(terminalResetKeys, "review-terminal-reset masterStoryId=$masterStoryId")
        val bulkUpdated = storyTranslationRepository.resetPipelineStateForMasterStory(masterStoryId)
        deleteLegacyMasterAudioAndClearUrl(masterStoryId)
        ttsMetadataCache?.invalidateForStory(masterStoryId, translations.map { it.language })
        log.info(
            "Review terminal decision: pipeline reset for masterStoryId={} ({} translation(s), {} row(s) set to PENDING)",
            masterStoryId,
            translations.size,
            bulkUpdated
        )
    }

    /** Clears per-language narration rows + S3 (via [invalidateNarrationAudioForLanguages]) or legacy master audio only. */
    private fun clearAllNarrationAudioForReviewResubmit(masterStoryId: Long) {
        val langs = storyTranslationRepository.findByMasterStoryId(masterStoryId)
            .map { it.language.trim().lowercase() }
            .distinct()
        if (langs.isNotEmpty()) {
            // Must go through Spring proxy so REQUIRES_NEW on invalidateNarrationAudioForLanguages is honored.
            storyLibrarySelf.getObject().invalidateNarrationAudioForLanguages(masterStoryId, langs)
        } else {
            deleteLegacyMasterAudioAndClearUrl(masterStoryId)
        }
    }

    /** Deletes narration audio DB rows; S3 objects are removed asynchronously (see [deleteS3KeysAsync]). */
    private fun deleteNarrationAudioRowsAndS3ForTranslations(translations: List<StoryTranslation>) {
        if (translations.isEmpty()) return
        val s3Enabled = s3Client != null && appProperties.storage.type == "s3"
        val allKeys = mutableSetOf<String>()
        for (t in translations) {
            val narrationRows = narrationAudioRepository.findAllByTranslationId(t.id)
            if (s3Enabled) {
                for (row in narrationRows) {
                    val u = row.audioUrl ?: continue
                    val k = when {
                        u.startsWith("stories/") -> u
                        "/stories/" in u -> u.substringAfter("/stories/").let { "stories/$it" }
                        else -> null
                    }
                    if (k != null) allKeys.add(k)
                }
            }
            narrationAudioRepository.deleteByTranslationId(t.id)
        }
        deleteS3KeysAsync(allKeys, "submit-for-review-reset-narration")
    }

    /**
     * Reset pipeline state when story is submitted for review (first, second, or subsequent time).
     * Clears narration audio (including S3), resets translation pipeline state to PENDING, clears legacy master audio,
     * replaced cover assets, and TTS cache hints. Per-language "reviewed" flags are cleared in [update] before this runs.
     *
     * NOTE: do not hard-delete `story_translations` here. The update flow persists per-language edits in
     * [applyAdminTranslationEditsInNewTransaction] (REQUIRES_NEW). Deleting translation rows in this outer transaction
     * can hold row/index locks long enough to block that inner transaction and make submit-for-review appear hung.
     * Does not change library story status (stays PUBLISHED for review queue).
     */
    private fun resetPipelineStateForSubmitForReview(
        masterStoryId: Long,
        storyBeforeSave: LibraryStory,
        storyAfterSave: LibraryStory
    ) {
        progressTracker.clearProcessing(masterStoryId)
        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
        deleteNarrationAudioRowsAndS3ForTranslations(translations)
        ttsMetadataCache?.invalidateForStory(masterStoryId, translations.map { it.language })
        val resetCount = storyTranslationRepository.resetPipelineStateForMasterStory(masterStoryId)
        deleteLegacyMasterAudioAndClearUrl(masterStoryId)
        libraryStoryIllustrationService.deleteReplacedCoverAssets(storyBeforeSave, storyAfterSave)
        log.info(
            "Pipeline state reset for story id={} (submit for review); translation rows set to PENDING={} and status will show PENDING until approval",
            masterStoryId,
            resetCount
        )
    }

    /**
     * Persists admin translation rows + optional narration script patch in a **new** transaction that commits
     * before the outer [update] writes `library_stories`. Otherwise one long transaction holds `story_translations`
     * row locks until the master row is updated, which can block the narration pipeline for minutes and trip the
     * admin client timeout when saving a draft before “Generate translations”.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun applyAdminTranslationEditsInNewTransaction(
        id: Long,
        effectiveLang: String,
        title: String?,
        content: String,
        moral: String?,
        toApply: Map<String, TranslationContentEntryDto>,
        allowedLangs: List<String>,
        narratedContentPatch: String?,
        translationInteractiveGraphEntries: Map<String, String>?,
        graphTheme: String,
        graphCategory: String?,
    ) {
        updateTranslationContent(id, effectiveLang, title, content, moral)
        if (toApply.isNotEmpty()) {
            for ((lang, entry) in toApply) {
                val toApplyLang = lang.trim().lowercase().take(10)
                if (toApplyLang.isBlank() || toApplyLang !in allowedLangs || toApplyLang == effectiveLang) continue
                val hasText = entry.content.isNotBlank() || !entry.title.isNullOrBlank() || !entry.moral.isNullOrBlank()
                if (hasText) {
                    val contentToPersist = entry.content.takeIf { it.isNotBlank() }
                    updateTranslationContent(id, toApplyLang, entry.title, contentToPersist, entry.moral)
                    log.info("Updated translation content for story id={} lang={}", id, toApplyLang)
                }
                patchTranslationPostEpisode(id, toApplyLang, entry.postStoryMission, entry.postStoryResourceUrl)
                patchTranslationParentFacing(
                    id,
                    toApplyLang,
                    entry.parentContentNote,
                    entry.parentDiscussionPrompts,
                    entry.speakAlongPrompt,
                )
            }
        }
        if (!translationInteractiveGraphEntries.isNullOrEmpty()) {
            for ((lang, raw) in translationInteractiveGraphEntries) {
                val langNorm = lang.trim().lowercase().take(10)
                if (langNorm.isBlank() || langNorm !in allowedLangs || langNorm == effectiveLang) continue
                updateTranslationInteractiveGraphForAdmin(id, langNorm, raw, graphTheme, graphCategory)
            }
        }
        applyNarratedContentPatch(id, effectiveLang, narratedContentPatch)
    }

    /**
     * Persists [StoryTranslation.interactiveGraphJson] for a non-master locale.
     * Blank [raw] clears the overlay (inherit master). Graph identical to master normalized JSON is stored as null.
     */
    private fun updateTranslationInteractiveGraphForAdmin(
        masterStoryId: Long,
        language: String,
        raw: String,
        theme: String,
        category: String?,
    ) {
        val tr = storyTranslationRepository.findByMasterStoryIdAndLanguage(masterStoryId, language) ?: run {
            log.warn("Skipping translation interactive graph: no translation row masterStoryId={} lang={}", masterStoryId, language)
            return
        }
        val master = repository.findById(masterStoryId) ?: return
        val normalized =
            if (raw.trim().isEmpty()) {
                null
            } else {
                StoryLibraryValidation.normalizeInteractiveGraphJson(raw)
            }
        val masterNorm = StoryLibraryValidation.normalizeInteractiveGraphJson(master.interactiveGraphJson)
        val toStore =
            if (normalized != null && masterNorm != null && normalizeForCompare(normalized) == normalizeForCompare(masterNorm)) {
                null
            } else {
                normalized
            }
        StoryLibraryValidation.validateInteractiveGraphThemeAlignment(theme, category, toStore)
        if (normalizeForCompare(tr.interactiveGraphJson) == normalizeForCompare(toStore)) return
        storyTranslationRepository.save(tr.copy(interactiveGraphJson = toStore))
        log.info("Updated translation interactive graph masterStoryId={} lang={} cleared={}", masterStoryId, language, toStore == null)
    }

    @Transactional
    fun update(
        id: Long,
        title: String?,
        content: String,
        theme: String,
        category: String? = null,
        language: String,
        age: Int,
        childName: String,
        moral: String?,
        status: String,
        coverImageUrl: String?,
        coverVideoUrl: String? = null,
        emotionMode: String? = null,
        updateNarratedOnly: Boolean = false,
        translationContents: Map<String, String>? = null,
        translationContentEntries: Map<String, TranslationContentEntryDto>? = null,
        /** Per non-master locale: full interactive graph JSON; blank value clears locale overlay (inherit master). */
        translationInteractiveGraphEntries: Map<String, String>? = null,
        convertPromptUsed: String? = null,
        /** When non-null (JSON property present), updates narration script for [language] after save. */
        narratedContentPatch: String? = null,
        /** When null, keep existing master row; when non-null (including empty list), replace normalized prompts. */
        parentDiscussionPrompts: List<String>? = null,
        /** When null, keep existing; when non-null (including blank), replace or clear. */
        parentContentNote: String? = null,
        /** When null, keep existing; when non-null (including blank), replace or clear. */
        speakAlongPrompt: String? = null,
        /** When null, keep existing; when non-blank string, replace graph; blank clears. */
        interactiveGraphJson: String? = null,
        postStoryMission: String? = null,
        postStoryResourceUrl: String? = null,
    ): LibraryStory? {
        val startedNs = System.nanoTime()
        fun elapsedMs(): Long = (System.nanoTime() - startedNs) / 1_000_000
        log.info("Library story update id={} status={} updateNarratedOnly={}", id, status, updateNarratedOnly)
        try {
            val existing = repository.findById(id) ?: return null
            val requestedLang = language.trim().lowercase().take(10).ifEmpty { "ta" }
            val effectiveStatus = status.take(20).uppercase().let { statusStr ->
                when (statusStr) {
                    "DRAFT" -> com.tamixa.domain.LibraryStoryStatus.DRAFT
                    "PUBLISHED" -> com.tamixa.domain.LibraryStoryStatus.PUBLISHED
                    else -> existing.status
                }
            }
            if (effectiveStatus == com.tamixa.domain.LibraryStoryStatus.PUBLISHED) {
                StoryLibraryValidation.validateMinWordCount(content).getOrElse { throw it }
                StoryLibraryValidation.validateScriptForLanguage(content, requestedLang).getOrElse { throw it }
            } else {
                val draftWordCount = content.split(Regex("\\s+")).count { it.isNotBlank() }
                if (draftWordCount < StoryLibraryValidation.MIN_WORD_COUNT) {
                    log.info(
                        "Library story update id={} saved as DRAFT with short content words={} minRequired={}",
                        id,
                        draftWordCount,
                        StoryLibraryValidation.MIN_WORD_COUNT
                    )
                }
            }
            title?.takeIf { it.isNotBlank() }?.let { t ->
                if (repository.existsByTitle(t) && t != existing.title) {
                    throw IllegalArgumentException("A story with this title already exists")
                }
            }
        val wordCount = content.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        val readingTimeMinutes = StoryLibraryValidation.readingTimeMinutesFromWordCount(wordCount)
        // When content has an Indic script that differs from requested language, migrate master language so edit form
        // loads correctly on next open. Supports ta, hi, te, kn, ml. English has no distinctive script; keep requested.
        val inferredLang = inferLanguageFromScript(content)
        val effectiveLang = if (inferredLang != null && inferredLang != requestedLang) {
            log.info("Library story update id={}: content has {} script, migrating master language {} -> {}", id, inferredLang, requestedLang, inferredLang)
            inferredLang
        } else requestedLang
        requireTitlesInLanguage(title?.takeIf { it.isNotBlank() } ?: existing.title, effectiveLang, translationContentEntries)
        val effectiveEmotion = emotionMode?.trim()?.uppercase()?.take(20)
            ?.let { if (it in listOf("CALM", "SOOTHING", "ADVENTUROUS")) it else existing.emotionMode ?: "CALM" }
            ?: (existing.emotionMode ?: "CALM")
        // Preserve existing cover URLs when request sends null/blank so generated AI cover is not lost on publish.
        val effectiveCoverImage = coverImageUrl?.takeIf { it.isNotBlank() }?.take(512) ?: existing.coverImageUrl
        val effectiveCoverVideo = coverVideoUrl?.takeIf { it.isNotBlank() }?.take(512) ?: existing.coverVideoUrl
        val contentSame = normalizeForCompare(existing.content) == normalizeForCompare(content)
        val titleSame = normalizeForCompare(existing.title) == normalizeForCompare(title)
        val moralSame = normalizeForCompare(existing.moral) == normalizeForCompare(moral)
        val sourceContentChanged = !(contentSame && titleSame && moralSame)
        val resolvedParentPrompts = when {
            parentDiscussionPrompts == null -> existing.parentDiscussionPrompts
            parentDiscussionPrompts.isEmpty() -> null
            else ->
                parentDiscussionPrompts
                    .mapNotNull { it.trim().takeIf { s -> s.isNotBlank() }?.take(400) }
                    .take(10)
                    .takeIf { it.isNotEmpty() }
        }
        val resolvedParentNote =
            if (parentContentNote == null) {
                existing.parentContentNote
            } else {
                parentContentNote.trim().take(4000).takeIf { it.isNotBlank() }
            }
        val resolvedSpeakAlong =
            if (speakAlongPrompt == null) {
                existing.speakAlongPrompt
            } else {
                speakAlongPrompt.trim().take(500).takeIf { it.isNotBlank() }
            }
        val resolvedGraph =
            if (interactiveGraphJson == null) {
                existing.interactiveGraphJson
            } else {
                InteractiveGraphImages.preserveImageUrls(
                    StoryLibraryValidation.normalizeInteractiveGraphJson(interactiveGraphJson),
                    existing.interactiveGraphJson,
                )
            }
        val categoryForValidation = category?.trim()?.take(100) ?: existing.category ?: theme.trim().take(100)
        StoryLibraryValidation.validateInteractiveGraphThemeAlignment(theme.trim().take(100), categoryForValidation, resolvedGraph)
        val resolvedMission =
            if (postStoryMission == null) {
                existing.postStoryMission
            } else {
                postStoryMission.trim().take(8000).takeIf { it.isNotBlank() }
            }
        val resolvedResource =
            if (postStoryResourceUrl == null) {
                existing.postStoryResourceUrl
            } else {
                postStoryResourceUrl.trim().take(512).takeIf { it.isNotBlank() }
            }
        val updated = LibraryStory(
            id = existing.id,
            title = title?.takeIf { it.isNotBlank() },
            content = content,
            theme = theme.trim().take(100),
            category = category?.trim()?.take(100) ?: existing.category ?: theme.trim().take(100),
            language = effectiveLang,
            age = StoryLibraryValidation.coerceLibraryStoryAge(age),
            childName = childName.ifBlank { "Child" }.take(255),
            wordCount = wordCount,
            readingTimeMinutes = readingTimeMinutes,
            moral = moral?.takeIf { it.isNotBlank() },
            audioFileUrl = existing.audioFileUrl,
            status = effectiveStatus,
            coverImageUrl = effectiveCoverImage,
            coverVideoUrl = effectiveCoverVideo,
            createdAt = existing.createdAt,
            updatedAt = java.time.Instant.now(),
            storyOwner = existing.storyOwner,
            convertPromptUsed = convertPromptUsed?.trim()?.takeIf { it.isNotBlank() }?.take(8000) ?: existing.convertPromptUsed,
            emotionMode = effectiveEmotion,
            narrationApprovedAt = existing.narrationApprovedAt,
            reviewNotes = existing.reviewNotes,
            rejectMarkedAt = existing.rejectMarkedAt,
            regeneratePromptLocked = existing.regeneratePromptLocked,
            regeneratePromptLockApproved = existing.regeneratePromptLockApproved,
            regeneratePromptUnlockRequestedAt = existing.regeneratePromptUnlockRequestedAt,
            deletedAt = existing.deletedAt,
            parentDiscussionPrompts = resolvedParentPrompts,
            parentContentNote = resolvedParentNote,
            speakAlongPrompt = resolvedSpeakAlong,
            interactiveGraphJson = resolvedGraph,
            postStoryMission = resolvedMission,
            postStoryResourceUrl = resolvedResource,
        )
        val metadataChanged =
            normalizeForCompare(existing.theme) != normalizeForCompare(updated.theme) ||
                normalizeForCompare(existing.category) != normalizeForCompare(updated.category) ||
                normalizeForCompare(existing.coverImageUrl) != normalizeForCompare(updated.coverImageUrl) ||
                normalizeForCompare(existing.coverVideoUrl) != normalizeForCompare(updated.coverVideoUrl) ||
                normalizeForCompare(existing.emotionMode) != normalizeForCompare(updated.emotionMode) ||
                existing.age != updated.age ||
                normalizeForCompare(existing.childName) != normalizeForCompare(updated.childName) ||
                existing.parentDiscussionPrompts != updated.parentDiscussionPrompts ||
                normalizeForCompare(existing.parentContentNote) != normalizeForCompare(updated.parentContentNote) ||
                normalizeForCompare(existing.speakAlongPrompt) != normalizeForCompare(updated.speakAlongPrompt) ||
                normalizeForCompare(existing.interactiveGraphJson) != normalizeForCompare(updated.interactiveGraphJson) ||
                normalizeForCompare(existing.postStoryMission) != normalizeForCompare(updated.postStoryMission) ||
                normalizeForCompare(existing.postStoryResourceUrl) != normalizeForCompare(updated.postStoryResourceUrl)
        // Persist `library_stories` last: updating the master row first used to hold that row lock through
        // translation sync, S3 cleanup (submit-for-review), and LLM/TTS windows — blocking other writers and
        // matching admin client timeouts (Generate translations saves draft before rebuild).
        val allowedLangs = libraryAdminAllowedLanguageCodes(effectiveLang)
        val existingTranslationsByLang = storyTranslationRepository.findByMasterStoryId(id).associateBy { it.language }
        // When submitted for review: preserve existing other-language content if request did not send translationContents/translationContentEntries
        val toApply: Map<String, TranslationContentEntryDto> = when {
            !translationContentEntries.isNullOrEmpty() -> translationContentEntries.mapValues { (_, v) ->
                TranslationContentEntryDto(
                    v.content.trim().take(50_000),
                    v.title?.trim()?.takeIf { it.isNotBlank() },
                    v.moral?.trim()?.takeIf { it.isNotBlank() },
                    v.postStoryMission?.trim()?.take(8000),
                    v.postStoryResourceUrl?.trim()?.take(512),
                )
            }.filter { (_, v) ->
                v.content.isNotBlank() || !v.title.isNullOrBlank() || !v.moral.isNullOrBlank() ||
                    v.postStoryMission != null || v.postStoryResourceUrl != null
            }
            // Legacy: translationContents has only content per lang; do NOT use master title/moral for other languages
            !translationContents.isNullOrEmpty() -> translationContents.mapValues { (lang, c) ->
                val tr = storyTranslationRepository.findByMasterStoryIdAndLanguage(id, lang.trim().lowercase())
                TranslationContentEntryDto(
                    c.trim().take(50_000),
                    tr?.title?.takeIf { it.isNotBlank() },
                    tr?.moral?.takeIf { it.isNotBlank() }
                )
            }.filter { (_, v) -> v.content.isNotBlank() }
            // No implicit "copy all other languages on submit" fallback.
            // Translations now remain in-place during submit-for-review reset, so upserting every language
            // here only adds lock/write pressure and slows Tamil-only submit flows.
            else -> emptyMap()
        }
        val changedTargetLanguages = toApply.mapNotNull { (lang, entry) ->
            val normalizedLang = lang.trim().lowercase().take(10)
            if (normalizedLang.isBlank() || normalizedLang !in allowedLangs || normalizedLang == effectiveLang) return@mapNotNull null
            if (entry.content.isBlank() && entry.title.isNullOrBlank() && entry.moral.isNullOrBlank()) return@mapNotNull null
            val existingTranslation = existingTranslationsByLang[normalizedLang]
            val compareContent = when {
                entry.content.isNotBlank() -> entry.content
                else -> existingTranslation?.content.orEmpty()
            }
            if (compareContent.isBlank() && entry.title.isNullOrBlank() && entry.moral.isNullOrBlank()) return@mapNotNull null
            if (hasTranslationContentChanged(existingTranslation, compareContent, entry.title, entry.moral)) normalizedLang else null
        }.distinct()
        val shouldClearNarrationApproval = effectiveStatus == com.tamixa.domain.LibraryStoryStatus.PUBLISHED &&
            existing.narrationApprovedAt != null &&
            (
                !appProperties.translationPipeline.keepNarrationApprovalOnMetadataOnlyPublishedUpdate ||
                    sourceContentChanged ||
                    changedTargetLanguages.isNotEmpty()
                )
        val updatedWithApprovalPolicy = if (shouldClearNarrationApproval) {
            updated.copy(narrationApprovedAt = null)
        } else updated
        // When submitted for review: block if pipeline running or content unchanged
        if (effectiveStatus == com.tamixa.domain.LibraryStoryStatus.PUBLISHED) {
            val claimMaxAge = appProperties.translationPipeline.claimMaxAgeMinutes.coerceIn(5, 60)
            if (progressTracker.clearStuckIfOlderThan(id, claimMaxAge)) {
                log.info(
                    "Cleared stale in-memory pipeline marker for story id={} (age > {} min) before submit-for-review check",
                    id,
                    claimMaxAge
                )
            }
            progressTracker.getProcessingLanguage(id)?.let { lang ->
                throw PipelineRunningException("Pipeline is already running for this story (currently processing $lang). Please wait for it to complete before submitting again.", lang)
            }
            if (existing.status in listOf(com.tamixa.domain.LibraryStoryStatus.CONTENT_REVIEW, com.tamixa.domain.LibraryStoryStatus.TRANSLATING, com.tamixa.domain.LibraryStoryStatus.SUBMITTED)) {
                if (!sourceContentChanged && changedTargetLanguages.isEmpty() && !metadataChanged) {
                    throw ContentUnchangedException()
                }
            }
            // New review cycle: clear "Have reviewed" per-language flags from the prior cycle.
            libraryStoryLanguageReviewJpaRepository.deleteByLibraryStoryId(id)
            val requiresFullReset = existing.status == com.tamixa.domain.LibraryStoryStatus.DRAFT || sourceContentChanged
            val audioAfterApproval = appProperties.translationPipeline.audioAfterApproval
            when {
                requiresFullReset && !audioAfterApproval -> {
                    resetPipelineStateForSubmitForReview(id, existing, updatedWithApprovalPolicy)
                }
                requiresFullReset && audioAfterApproval -> {
                    log.info(
                        "Submit for review story id={}: audio-after-approval=true; clearing narration files, translations kept",
                        id
                    )
                    clearAllNarrationAudioForReviewResubmit(id)
                    libraryStoryIllustrationService.deleteReplacedCoverAssets(existing, updatedWithApprovalPolicy)
                }
                changedTargetLanguages.isNotEmpty() -> {
                    invalidateNarrationAudioForLanguages(id, changedTargetLanguages)
                    libraryStoryIllustrationService.deleteReplacedCoverAssets(existing, updatedWithApprovalPolicy)
                }
                else -> {
                    log.info(
                        "Submit for review story id={}: clearing all narration audio for new review cycle (metadata-only or minor resubmit)",
                        id
                    )
                    clearAllNarrationAudioForReviewResubmit(id)
                    libraryStoryIllustrationService.deleteReplacedCoverAssets(existing, updatedWithApprovalPolicy)
                }
            }
            log.info(
                "Library story update id={} submit-review phase complete in {}ms (requiresFullReset={} changedTargetLanguages={})",
                id,
                elapsedMs(),
                requiresFullReset,
                changedTargetLanguages.size
            )
        }
        // Keep `story_translations` in sync with master for [effectiveLang] on every save (draft, published, etc.).
        // Separate transaction commits translation row locks before we update `library_stories` (see [applyAdminTranslationEditsInNewTransaction]).
        storyLibrarySelf.getObject().applyAdminTranslationEditsInNewTransaction(
            id = id,
            effectiveLang = effectiveLang,
            title = title,
            content = content,
            moral = moral,
            toApply = toApply,
            allowedLangs = allowedLangs,
            narratedContentPatch = narratedContentPatch,
            translationInteractiveGraphEntries = translationInteractiveGraphEntries?.takeIf { it.isNotEmpty() },
            graphTheme = updated.theme,
            graphCategory = updated.category,
        )
        log.info(
            "Library story update id={} translation-sync complete in {}ms (effectiveLang={} toApply={})",
            id,
            elapsedMs(),
            effectiveLang,
            toApply.size
        )
            // The editor sends status PUBLISHED for "Submit for review" (and when editing an approved story). Since the
            // unified workflow, review happens in SUBMITTED / CONTENT_REVIEW and only the Publish action goes live:
            // a not-approved story enters the review queue; an approved one keeps its status (edits never publish).
            val workflowStatus = when {
                effectiveStatus != com.tamixa.domain.LibraryStoryStatus.PUBLISHED -> effectiveStatus
                updatedWithApprovalPolicy.narrationApprovedAt != null -> existing.status
                allPipelineScriptsPresent(id) -> com.tamixa.domain.LibraryStoryStatus.CONTENT_REVIEW
                else -> com.tamixa.domain.LibraryStoryStatus.SUBMITTED
            }
            if (workflowStatus != effectiveStatus) {
                log.info("Library story update id={}: requested {} stored as {}", id, effectiveStatus, workflowStatus)
            }
            val saved = repository.update(updatedWithApprovalPolicy.copy(status = workflowStatus))
            val totalMs = elapsedMs()
            storyPipelineMetrics.recordAdminStoryUpdateLatency(totalMs, scope = "service", outcome = "success", status = effectiveStatus.name)
            when {
                totalMs >= updateSlowErrorMs -> log.error(
                    "Library story update id={} VERY_SLOW total={}ms status={} effectiveLang={} toApply={} changedTargetLanguages={}",
                    id, totalMs, effectiveStatus, effectiveLang, toApply.size, changedTargetLanguages.size
                )
                totalMs >= updateSlowWarnMs -> log.warn(
                    "Library story update id={} SLOW total={}ms status={} effectiveLang={} toApply={} changedTargetLanguages={}",
                    id, totalMs, effectiveStatus, effectiveLang, toApply.size, changedTargetLanguages.size
                )
                else -> log.info(
                    "Library story update id={} completed in {}ms status={} effectiveLang={}",
                    id, totalMs, effectiveStatus, effectiveLang
                )
            }
            return saved
        } catch (e: Exception) {
            storyPipelineMetrics.recordAdminStoryUpdateLatency(elapsedMs(), scope = "service", outcome = "error", status = status)
            log.error(
                "Library story update id={} FAILED after {}ms status={} error={}",
                id, elapsedMs(), status, e.message, e
            )
            throw e
        }
    }

    /**
     * Search library stories by theme, title, content, or moral (case-insensitive).
     * Returns stories that have content available in the requested language (via master or translation).
     * Language-agnostic: finds stories regardless of master language if they have translations.
     */
    fun search(query: String, language: String, page: Int, size: Int): Page<LibraryStoryResponse> {
        if (query.isBlank()) return PageImpl(emptyList(), PageRequest.of(0, size.coerceIn(1, 50)), 0)
        val effectiveLang = effectiveLanguage(language)
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 50))
        
        // Search in translations for the requested language (primary search)
        // This finds stories that have content in the requested language
        val translationResults = storyTranslationRepository.searchByContent(query, effectiveLang, pageable)
        
        // Get master stories for the found translations
        val masterStoryIds = translationResults.content.map { it.masterStoryId }.toSet()
        val stories = masterStoryIds.mapNotNull { repository.findById(it) }
        
        // Map to responses with cover URLs and audio for the requested language
        val responses = stories.map {
            val coverPath = coverImageUrlResolver.resolveCoverPath(it.coverImageUrl)
            val audioUrl = resolvePlayableAudioUrl(it.id, effectiveLang)
            it.toResponse(coverPath, coverImageUrlResolver.resolveCoverVideoPath(it.coverVideoUrl))
                .copy(audioFileUrl = it.audioFileUrl?.takeIf { u -> u.isNotBlank() } ?: audioUrl)
        }
        
        log.info("Search query='{}' language='{}' returned {} results", query, effectiveLang, responses.size)
        
        return PageImpl(responses, pageable, translationResults.totalElements)
    }

    /**
     * Batch pipeline status for multiple stories. Reduces N HTTP requests to 1 when admin polls.
     */
    fun getPipelineStatusByStoryIds(masterStoryIds: List<Long>): Map<Long, Map<String, String>> {
        if (masterStoryIds.isEmpty()) return emptyMap()
        return masterStoryIds.associateWith { getPipelineStatusByStoryId(it) }
            .filterValues { it.isNotEmpty() }
    }

    /**
     * Returns pipeline status for admin UX.
     * Keys: per-language (ta, hi, en, ...), processing (current lang), overallStatus, progress.
     * overallStatus: COMPLETED (all audio done) | TRANSLATING_LANGUAGES | TTS_PROCESSING | FINALIZING_STORY | FAILED
     * progress: 0-100
     * Uses batch fetches to avoid N+1 queries when polling multiple stories.
     */
    fun getPipelineStatusByStoryId(masterStoryId: Long): Map<String, String> {
        val story = repository.findById(masterStoryId) ?: return emptyMap()
        val result = mutableMapOf<String, String>()
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()

        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
        val supportedLangs = (listOf(sourceLang) + appProperties.translationPipeline.targetLanguages
            .split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }).distinct()

        val storyMasterLang = story.language.trim().lowercase().take(10).ifEmpty { sourceLang }
        val masterOnlyNarration = appProperties.translationPipeline.masterOnlyNarration

        val translationIds = translations.map { it.id }
        val narrationByTranslationId = narrationAudioRepository.findByTranslationIdInAndVoiceProfile(translationIds, "default")
            .filter { it.status == NarrationAudioStatus.READY && !it.audioUrl.isNullOrBlank() }
            .associateBy { it.translationId }

        fun masterTranslation() = translations.find { it.language.equals(storyMasterLang, ignoreCase = true) }
        fun masterHasPlayableAudio(): Boolean {
            if (!story.audioFileUrl.isNullOrBlank()) return true
            val mt = masterTranslation() ?: return false
            return narrationByTranslationId[mt.id] != null
        }

        var completedCount = 0
        var hasFailed = false
        var inProgress = false

        for (lang in supportedLangs) {
            val translation = translations.find { it.language.equals(lang, ignoreCase = true) }
            val hasNarrationOnRow = translation != null && narrationByTranslationId[translation.id] != null
            val hasLegacyThisMasterLang = lang.equals(storyMasterLang, ignoreCase = true) && !story.audioFileUrl.isNullOrBlank()
            val hasLegacySourceFallback = !masterOnlyNarration && lang.equals(sourceLang, ignoreCase = true) &&
                !story.audioFileUrl.isNullOrBlank()
            val hasAudio = when {
                masterOnlyNarration && !lang.equals(storyMasterLang, ignoreCase = true) -> masterHasPlayableAudio()
                else -> hasNarrationOnRow || hasLegacyThisMasterLang || hasLegacySourceFallback
            }
            val shouldReconcileCompleted =
                hasAudio && translation != null && translation.status != TranslationPipelineStatus.COMPLETED &&
                    (hasNarrationOnRow || hasLegacyThisMasterLang || hasLegacySourceFallback)
            if (shouldReconcileCompleted) {
                // Keep status endpoint read-only; do not mutate translation rows during admin polling.
                log.debug(
                    "Pipeline status drift detected masterStoryId={} lang={} dbStatus={} computed=COMPLETED",
                    masterStoryId,
                    lang,
                    translation.status
                )
            }
            val ts = translation?.status?.name ?: "PENDING"
            // Only show COMPLETED when we have actual audio (narration row or legacy URL). If translation says COMPLETED
            // but there is no narration row (e.g. stale after S3 delete or clear), show PENDING so we don't report Done/100%.
            val status = if (hasAudio) "COMPLETED" else if (ts == "COMPLETED") "PENDING" else ts
            if (translation?.status?.isFailed() == true) {
                if (!masterOnlyNarration || lang.equals(storyMasterLang, ignoreCase = true)) {
                    hasFailed = true
                }
            }
            val errorSuffix = if (translation?.lastError != null && translation.status?.isFailed() == true) {
                val retryInfo = if (translation.retryCount > 0) " (${translation.retryCount} retries)" else ""
                " — ${sanitizeErrorForDisplay(translation.lastError)}$retryInfo"
            } else ""
            result[lang] = status + errorSuffix
            if (status == "COMPLETED") completedCount++
            if (status in listOf("TRANSLATING", "REWRITING", "TTS_PROCESSING")) inProgress = true
        }
        val trackerLang = progressTracker.getProcessingLanguage(masterStoryId)
        val pipelineNotFinished = completedCount < supportedLangs.size && !hasFailed
        // Do NOT clear the tracker just because no row is TRANSLATING/TTS right now — between sequential
        // languages (or thread handoffs) every row can briefly be PENDING/COMPLETED while the run continues.
        trackerLang?.let { processingLang ->
            val hasDbInProgress = translations.any { t ->
                t.status in setOf(
                    TranslationPipelineStatus.TRANSLATING,
                    TranslationPipelineStatus.REWRITING,
                    TranslationPipelineStatus.TTS_PROCESSING
                ) &&
                    (!masterOnlyNarration || t.language.equals(storyMasterLang, ignoreCase = true))
            }
            if (hasDbInProgress || pipelineNotFinished) {
                result["processing"] = processingLang
                if (pipelineNotFinished) inProgress = true
            }
        }
        if (completedCount == supportedLangs.size && trackerLang != null) {
            progressTracker.clearProcessing(masterStoryId)
        }

        val progress = if (supportedLangs.isEmpty()) 0 else (completedCount * 100) / supportedLangs.size
        result["progress"] = progress.toString()
        // Duration (seconds): prefer story master row, then configured source language.
        val durationTranslation = masterTranslation()
            ?: translations.find { it.language.equals(sourceLang, ignoreCase = true) }
        val sourceNarration = durationTranslation?.let { narrationByTranslationId[it.id] }
        val maxCompletedDuration = narrationByTranslationId.values.map { it.durationSeconds }.maxOrNull()?.takeIf { it > 0 } ?: 0
        val sourceDur = sourceNarration?.durationSeconds ?: 0
        val durationSeconds = when {
            sourceDur > 0 -> sourceDur
            maxCompletedDuration > 0 -> maxCompletedDuration
            else -> 0
        }
        if (durationSeconds > 0) result["durationSeconds"] = durationSeconds.toString()
        // Only flag truncation when the pipeline persisted truncation_warning (reliable). A legacy on-the-fly
        // heuristic using reading_time_minutes vs duration produced false positives for many languages.
        val shortAudioLangs = supportedLangs.filter { lang ->
            if (masterOnlyNarration && !lang.equals(storyMasterLang, ignoreCase = true)) return@filter false
            val translation = translations.find { it.language.equals(lang, ignoreCase = true) } ?: return@filter false
            val narration = narrationByTranslationId[translation.id] ?: return@filter false
            narration.truncationWarning
        }
        if (shortAudioLangs.isNotEmpty()) {
            result["audioCoverageWarnings"] = shortAudioLangs.joinToString(",")
        }
        // Timestamp when audio was last generated/regenerated (IST) from story_narration_audio.created_at
        val latestGenerated = if (masterOnlyNarration) {
            masterTranslation()?.let { narrationByTranslationId[it.id]?.createdAt }
        } else {
            narrationByTranslationId.values.map { it.createdAt }.maxOrNull()
        }
        latestGenerated?.let { instant ->
            val istFormatted = instant.atZone(ZoneId.of("Asia/Kolkata"))
                .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"))
            result["generatedAtIst"] = "$istFormatted IST"
        }
        // HaveReviewed flags: each (library_story_id, language) row = reviewed. Check all required langs have a row.
        val reviewRows = libraryStoryLanguageReviewJpaRepository.findByLibraryStoryId(masterStoryId)
        val reviewedLangs = reviewRows.map { it.language.trim().lowercase() }.toSet()
        result["reviewedLanguages"] = reviewedLangs.joinToString(",")
        val staleReviewed = reviewRows.mapNotNull { row ->
            val lang = row.language.trim().lowercase()
            val stored = row.contentFingerprint?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val current = fingerprintLanguageContent(story, lang, sourceLang, translations)
            if (current != stored) lang else null
        }.toSet()
        if (staleReviewed.isNotEmpty()) {
            result["reviewStaleLanguages"] = staleReviewed.joinToString(",")
        }
        val supportedLangsLower = supportedLangs.map { it.trim().lowercase() }
        val missingLangs = supportedLangsLower.filter { it !in reviewedLangs }
        // Require every language reviewed and no fingerprint drift (content edited after review).
        val allLanguagesReviewed = supportedLangsLower.isNotEmpty() &&
            missingLangs.isEmpty() &&
            staleReviewed.isEmpty()
        result["allLanguagesReviewed"] = allLanguagesReviewed.toString()
        // Log only when noteworthy: in progress, has reviewed langs, or fully ready (avoids 20 lines per batch poll)
        if (inProgress || reviewedLangs.isNotEmpty() || allLanguagesReviewed) {
            log.debug("Pipeline status storyId={} allReviewed={} inProgress={} reviewed={}",
                masterStoryId, allLanguagesReviewed, inProgress, reviewedLangs)
        }
        val langStatuses = supportedLangs.mapNotNull { result[it] }
        result["overallStatus"] = when {
            hasFailed -> "FAILED"
            completedCount == supportedLangs.size -> "COMPLETED"
            inProgress -> when {
                langStatuses.any { it.startsWith("TTS_PROCESSING") } -> "TTS_PROCESSING"
                langStatuses.any { it.startsWith("REWRITING") } || langStatuses.any { it.startsWith("TRANSLATING") } ->
                    "TRANSLATING_LANGUAGES"
                completedCount > 0 -> "TTS_PROCESSING" // between languages: audio phase, not global "Queued"
                else -> "TRANSLATING_LANGUAGES"
            }
            else -> "PENDING"
        }
        // Partial failure summary: count of failed languages for enterprise visibility
        val failedCount = supportedLangs.count { lang ->
            if (masterOnlyNarration && !lang.equals(storyMasterLang, ignoreCase = true)) return@count false
            val translation = translations.find { it.language.equals(lang, ignoreCase = true) } ?: return@count false
            translation.status?.isFailed() == true
        }
        if (failedCount > 0) result["failedLanguagesCount"] = failedCount.toString()
        return result
    }

    /** True if any story pipeline is currently running (translate/TTS). Used to disable Story for review UI. */
    fun isPipelineActive(): Boolean = progressTracker.hasAnyProcessing()

    /** Active pipelines: storyId -> language code. For admin UI banner ("Generating X for story #Y"). */
    fun getActiveStories(): Map<Long, String> = progressTracker.getActiveStories()

    /**
     * Returns active pipeline language for a story when it is truly running.
     * Guards against stale in-memory tracker claims by verifying DB in-progress statuses.
     * Keeps a short grace window for just-started runs before status rows are updated.
     */
    fun getActivePipelineLanguageIfRunning(storyId: Long): String? {
        val language = progressTracker.getProcessingLanguage(storyId) ?: return null
        val inProgressStatuses = setOf(
            TranslationPipelineStatus.TRANSLATING,
            TranslationPipelineStatus.REWRITING,
            TranslationPipelineStatus.TTS_PROCESSING
        )
        val hasDbInProgress = storyTranslationRepository.findByMasterStoryId(storyId)
            .any { it.status in inProgressStatuses }
        if (hasDbInProgress) return language
        val ageMinutes = progressTracker.getProcessingAgeMinutes(storyId) ?: 0
        if (ageMinutes <= 1) return language
        progressTracker.clearProcessing(storyId)
        log.warn(
            "Cleared stale pipeline tracker claim before update guard storyId={} lang={} age={}m (no DB in-progress statuses)",
            storyId,
            language,
            ageMinutes
        )
        return null
    }

    /** Clear stuck pipeline entry if older than maxAgeMinutes. Returns true if cleared. Use when banner shows no progress. */
    fun clearStuckPipeline(storyId: Long, maxAgeMinutes: Int? = null): Boolean {
        val age = maxAgeMinutes ?: appProperties.translationPipeline.claimMaxAgeMinutes.coerceIn(5, 60)
        return progressTracker.clearStuckIfOlderThan(storyId, age)
    }

    /** Age in minutes for a story's current pipeline run, or null if not tracked. */
    fun getPipelineAgeMinutes(storyId: Long): Int? = progressTracker.getProcessingAgeMinutes(storyId)

    /**
     * Stories that need pipeline attention: failed translations or stuck in-progress.
     * For admin "Pipeline triage" menu. Includes TRANSLATING/REWRITING/TTS_PROCESSING
     * so stuck stories (e.g. banner shows "no progress") appear here.
     */
    fun getStoriesWithIssues(): List<StoryWithIssues> {
        val failedStatuses = listOf(
            TranslationPipelineStatus.TRANSLATION_FAILED,
            TranslationPipelineStatus.REWRITE_FAILED,
            TranslationPipelineStatus.TTS_FAILED
        )
        val stuckStatuses = listOf(
            TranslationPipelineStatus.TRANSLATING,
            TranslationPipelineStatus.REWRITING,
            TranslationPipelineStatus.TTS_PROCESSING
        )
        val failedTranslations = storyTranslationRepository.findByStatusIn(failedStatuses)
        val stuckTranslations = storyTranslationRepository.findByStatusIn(stuckStatuses)
        val allTranslations = (failedTranslations + stuckTranslations).distinctBy { "${it.masterStoryId}:${it.language}" }
        val stuckThreshold = appProperties.translationPipeline.claimMaxAgeMinutes.coerceIn(5, 60)
        val activeStories = progressTracker.getActiveStories()
        val stuckFromBanner = progressTracker.getActiveStories().filter { (id, _) ->
            (progressTracker.getProcessingAgeMinutes(id) ?: 0) >= stuckThreshold
        }
        val storyIdsFromTranslations = allTranslations.map { it.masterStoryId }.toSet()
        val storyIdsFromBanner = stuckFromBanner.keys
        val storyIdsFromActive = activeStories.keys
        val allStoryIds = storyIdsFromTranslations + storyIdsFromBanner + storyIdsFromActive
        if (allStoryIds.isEmpty()) return emptyList()
        val byMaster = allTranslations.groupBy { it.masterStoryId }
        val masterOnlyNarration = appProperties.translationPipeline.masterOnlyNarration
        return allStoryIds.distinct().mapNotNull { masterId ->
            val story = repository.findById(masterId) ?: return@mapNotNull null
            val storyMasterLang = story.language.trim().lowercase().take(10).ifEmpty {
                appProperties.translationPipeline.sourceLanguage.trim().lowercase()
            }
            val translationIssues = byMaster[masterId]?.mapNotNull { t ->
                if (masterOnlyNarration && !t.language.equals(storyMasterLang, ignoreCase = true)) return@mapNotNull null
                val isFailed = t.status in failedStatuses
                LanguageIssue(
                    language = t.language,
                    status = t.status.name,
                    error = if (isFailed) (sanitizeErrorForDisplay(t.lastError)?.take(200) ?: "Unknown error")
                        else "In progress — may be stuck. Use Clear stuck in banner or Run pipeline."
                )
            } ?: emptyList()
            val bannerStuck = stuckFromBanner[masterId]?.let { lang ->
                if (translationIssues.any { it.language == lang }) null
                else LanguageIssue(language = lang, status = "STUCK", error = "Processing > ${stuckThreshold} min. Clear stuck in banner, then Run pipeline.")
            }
            val runningIssue = activeStories[masterId]?.let { lang ->
                if (translationIssues.any { it.language == lang } || bannerStuck?.language == lang) null
                else LanguageIssue(
                    language = lang,
                    status = "RUNNING",
                    error = "Pipeline is currently running for this story."
                )
            }
            val issues = translationIssues + listOfNotNull(bannerStuck, runningIssue)
            if (issues.isEmpty()) return@mapNotNull null
            StoryWithIssues(
                storyId = masterId,
                title = story.title?.take(80) ?: "Story #$masterId",
                theme = story.theme ?: "",
                status = story.status.name,
                issues = issues.distinctBy { it.language }
            )
        }.sortedBy { it.storyId }
    }

    /**
     * Mark one or more languages as reviewed for a story (insert or refresh fingerprint when re-clicking "Have reviewed").
     * Enables Approve when all pipeline languages are reviewed (admin uses "Have reviewed" in View modal).
     */
    @Transactional
    fun markLanguagesReviewed(masterStoryId: Long, languages: List<String>) {
        if (languages.isEmpty()) return
        val story = repository.findById(masterStoryId) ?: return
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val normalized = languages.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
        val translations = storyTranslationRepository.findByMasterStoryId(masterStoryId)
        val now = Instant.now()
        for (lang in normalized) {
            val fp = fingerprintLanguageContent(story, lang, sourceLang, translations)
            val row = libraryStoryLanguageReviewJpaRepository.findByLibraryStoryIdAndLanguageIgnoreCase(masterStoryId, lang)
            if (row == null) {
                libraryStoryLanguageReviewJpaRepository.save(
                    LibraryStoryLanguageReviewEntity(
                        libraryStoryId = masterStoryId,
                        language = lang,
                        reviewedAt = now,
                        contentFingerprint = fp
                    )
                )
            } else {
                row.reviewedAt = now
                row.contentFingerprint = fp
                libraryStoryLanguageReviewJpaRepository.save(row)
            }
        }
        log.info("Marked/updated languages as reviewed storyId={} languages={}", masterStoryId, normalized)
    }

    /** Dev/debug: return translation details for a story (status, lastError, retryCount). */
    fun getTranslationsForStory(masterStoryId: Long): List<Map<String, Any?>> =
        storyTranslationRepository.findByMasterStoryId(masterStoryId).map { t ->
            mapOf(
                "language" to t.language,
                "status" to t.status?.name,
                "retryCount" to t.retryCount,
                "lastError" to (t.lastError?.take(200)),
                "hasContent" to t.content.isNotBlank()
            )
        }

    // ========================================
    // Story Management Workflow Operations
    // ========================================

    /**
     * Submit story for review: transition from DRAFT to SUBMITTED and trigger translation pipeline.
     * Valid only when story is in DRAFT status.
     * 
     * Workflow:
     * 1. Validate story is in DRAFT status
     * 2. Update status to SUBMITTED
     * 3. Trigger parallel translation pipeline asynchronously
     * 4. Pipeline will transition to TRANSLATING → CONTENT_REVIEW
     * 
     * @param id Story ID to submit
     * @return true if submitted successfully, false if story not found or invalid status
     */
    @Transactional
    fun submitForReview(id: Long): Boolean {
        val story = repository.findById(id) ?: return false
        
        // Validate current status
        if (story.status != com.tamixa.domain.LibraryStoryStatus.DRAFT) {
            log.warn("Cannot submit story id={} for review: current status={}", id, story.status)
            return false
        }
        
        // Validate story has required content
        if (story.content.isBlank()) {
            log.warn("Cannot submit story id={} for review: content is blank", id)
            return false
        }
        
        // Update status to SUBMITTED
        repository.updateStatus(id, com.tamixa.domain.LibraryStoryStatus.SUBMITTED)
        log.info("Story id={} submitted for review, status updated to SUBMITTED", id)
        
        // Trigger translation pipeline asynchronously
        triggerPipelineExecutor.execute {
            try {
                log.info("Starting translation pipeline for story id={}", id)
                // Pipeline will handle status transitions: SUBMITTED → TRANSLATING → CONTENT_REVIEW
                eventPublisher.publishLibraryStoryCreated(id, story.content, "SUBMITTED")
                log.info("Translation pipeline triggered for story id={}", id)
            } catch (e: Exception) {
                log.error("Failed to trigger translation pipeline for story id={}", id, e)
                // Update status to TRANSLATION_FAILED on error
                repository.updateStatus(id, com.tamixa.domain.LibraryStoryStatus.TRANSLATION_FAILED)
            }
        }
        
        return true
    }

    /**
     * Approve story content: transition from CONTENT_REVIEW to APPROVED.
     * Valid only when story is in CONTENT_REVIEW status.
     * 
     * After approval, audio generation starts automatically (auto-tts-on-approve); the story goes live only after
     * audio review and Publish.
     * 
     * @param id Story ID to approve
     * @return true if approved successfully, false if story not found or invalid status
     */
    @Transactional
    fun approveStoryContent(id: Long): Boolean {
        val story = repository.findById(id) ?: return false
        
        // Validate current status
        if (story.status != com.tamixa.domain.LibraryStoryStatus.CONTENT_REVIEW) {
            log.warn("Cannot approve story id={}: current status={}", id, story.status)
            return false
        }
        
        // Validate all languages are reviewed
        if (!allPipelineLanguagesReviewed(id, story)) {
            log.warn("Cannot approve story id={}: not all languages are reviewed", id)
            return false
        }
        
        onContentApproved(id)
        
        return true
    }

    /**
     * Request changes to story: transition from CONTENT_REVIEW to CHANGES_REQUESTED.
     * Valid only when story is in CONTENT_REVIEW status.
     * 
     * Sends story back to author with feedback notes.
     * Author must edit content and resubmit (DRAFT → SUBMITTED).
     * 
     * @param id Story ID
     * @param notes Optional feedback notes for the author
     * @return true if successful, false if story not found or invalid status
     */
    @Transactional
    fun requestStoryChanges(id: Long, notes: String?): Boolean {
        val story = repository.findById(id) ?: return false
        
        // Validate current status
        if (story.status != com.tamixa.domain.LibraryStoryStatus.CONTENT_REVIEW) {
            log.warn("Cannot request changes for story id={}: current status={}", id, story.status)
            return false
        }
        
        // Update status and notes
        repository.updateStatusAndReviewNotes(id, com.tamixa.domain.LibraryStoryStatus.CHANGES_REQUESTED, notes?.take(2000))
        repository.updateRejectMarkedAt(id, null)
        
        // Reset review markers
        libraryStoryLanguageReviewJpaRepository.deleteByLibraryStoryId(id)
        
        // Reset pipeline state
        resetPipelineStateAfterReviewTerminalDecision(id)
        
        log.info("Story id={} sent back for changes (pipeline statuses reset)", id)
        return true
    }

    /**
     * Reject story: transition from CONTENT_REVIEW to REJECTED.
     * Valid only when story is in CONTENT_REVIEW status.
     * 
     * Story remains in database but is marked as rejected.
     * Author can edit and resubmit if desired.
     * 
     * @param id Story ID
     * @param notes Optional rejection reason
     * @return true if successful, false if story not found or invalid status
     */
    @Transactional
    fun rejectStoryContent(id: Long, notes: String?): Boolean {
        val story = repository.findById(id) ?: return false
        
        // Validate current status
        if (story.status != com.tamixa.domain.LibraryStoryStatus.CONTENT_REVIEW) {
            log.warn("Cannot reject story id={}: current status={}", id, story.status)
            return false
        }
        
        // Update status and notes
        repository.updateStatusAndReviewNotes(id, com.tamixa.domain.LibraryStoryStatus.REJECTED, notes?.take(2000))
        repository.updateRejectMarkedAt(id, null)
        
        // Reset review markers
        libraryStoryLanguageReviewJpaRepository.deleteByLibraryStoryId(id)
        
        // Reset pipeline state
        resetPipelineStateAfterReviewTerminalDecision(id)
        
        log.info("Story id={} rejected (pipeline statuses reset)", id)
        return true
    }

    /**
     * Publish approved story: transition from AUDIO_REVIEW to PUBLISHED.
     * Valid only when story is in AUDIO_REVIEW status (audio generated and reviewed).
     * 
     * Makes story visible to users on the mobile app.
     * 
     * @param id Story ID to publish
     * @return true if published successfully, false if story not found or invalid status
     */
    @Transactional
    fun publishStory(id: Long): Boolean {
        val story = repository.findById(id) ?: return false
        
        // Validate current status
        if (story.status != com.tamixa.domain.LibraryStoryStatus.AUDIO_REVIEW) {
            log.warn("Cannot publish story id={}: current status={}", id, story.status)
            return false
        }
        
        // Validate audio is ready for at least one language
        val hasAudio = resolveAudioFileUrl(id, story.language) != null
        if (!hasAudio) {
            log.warn("Cannot publish story id={}: no audio available", id)
            return false
        }
        interactiveGraphLanguageProblem(story)?.let {
            log.warn("Cannot publish story id={}: {}", id, it)
            return false
        }
        interactiveActivityProblem(story)?.let {
            log.warn("Cannot publish story id={}: {}", id, it)
            return false
        }

        // Update status to PUBLISHED
        repository.updateStatus(id, com.tamixa.domain.LibraryStoryStatus.PUBLISHED)
        repository.updateNarrationApprovedAt(id, java.time.Instant.now())
        log.info("Story id={} published and visible on app", id)
        
        return true
    }

    /**
     * Unpublish story: transition from PUBLISHED back to AUDIO_REVIEW.
     * Removes story from user-facing app; approval and audio are kept, so Publish brings it back.
     * 
     * @param id Story ID to unpublish
     * @return true if unpublished successfully, false if story not found or invalid status
     */
    @Transactional
    fun unpublishStory(id: Long): Boolean {
        val story = repository.findById(id) ?: return false
        
        // Validate current status
        if (story.status != com.tamixa.domain.LibraryStoryStatus.PUBLISHED) {
            log.warn("Cannot unpublish story id={}: current status={}", id, story.status)
            return false
        }
        
        // Back to audio review: off the app, but content approval and audio are kept so Publish brings it back.
        repository.updateStatus(id, com.tamixa.domain.LibraryStoryStatus.AUDIO_REVIEW)
        log.info("Story id={} unpublished and removed from app (back in audio review)", id)
        
        return true
    }

    /**
     * Approve audio for a specific language.
     * 
     * Updates narration_approved_at timestamp for the translation row.
     * When all required languages have approved audio, story transitions to AUDIO_REVIEW status.
     * 
     * Valid only when story is in APPROVED status and audio exists for the language.
     * 
     * @param id Story ID
     * @param language Language code (ta, en, hi, te, kn, ml)
     * @return true if approved successfully, false if validation fails
     */
    @Transactional
    fun approveAudioForLanguage(id: Long, language: String): Boolean {
        val story = repository.findById(id) ?: return false
        
        // Validate story status
        if (story.status != com.tamixa.domain.LibraryStoryStatus.APPROVED) {
            log.warn("Cannot approve audio for story id={}: current status={}", id, story.status)
            return false
        }
        
        val effectiveLang = effectiveLanguage(language)
        
        // Validate audio exists for this language
        val translation = storyTranslationRepository.findByMasterStoryIdAndLanguage(id, effectiveLang)
        if (translation == null) {
            log.warn("Cannot approve audio for story id={} language={}: translation not found", id, effectiveLang)
            return false
        }
        
        val hasAudio = narrationAudioRepository.existsByTranslationIdAndVoiceProfileAndStatus(
            translation.id, "default", NarrationAudioStatus.READY
        )
        if (!hasAudio) {
            log.warn("Cannot approve audio for story id={} language={}: no READY audio found", id, effectiveLang)
            return false
        }
        
        // Update narration_approved_at for this language
        storyTranslationRepository.updateNarrationApprovedAt(id, effectiveLang, java.time.Instant.now())
        log.info("Audio approved for story id={} language={}", id, effectiveLang)
        
        // Check if all required languages are now approved
        if (allRequiredLanguagesHaveApprovedAudio(id)) {
            repository.updateStatus(id, com.tamixa.domain.LibraryStoryStatus.AUDIO_REVIEW)
            log.info("All languages approved for story id={}, transitioned to AUDIO_REVIEW", id)
        }
        
        return true
    }

    /**
     * Reject audio for a specific language and optionally trigger regeneration.
     * 
     * Clears narration_approved_at timestamp and optionally deletes audio to force regeneration.
     * 
     * Valid only when story is in APPROVED or AUDIO_REVIEW status.
     * 
     * @param id Story ID
     * @param language Language code (ta, en, hi, te, kn, ml)
     * @param forceRegenerate If true, deletes existing audio to trigger regeneration
     * @return true if rejected successfully, false if validation fails
     */
    @Transactional
    fun rejectAudioForLanguage(id: Long, language: String, forceRegenerate: Boolean = true): Boolean {
        val story = repository.findById(id) ?: return false
        
        // Validate story status
        if (story.status !in listOf(
                com.tamixa.domain.LibraryStoryStatus.APPROVED,
                com.tamixa.domain.LibraryStoryStatus.AUDIO_REVIEW
            )
        ) {
            log.warn("Cannot reject audio for story id={}: current status={}", id, story.status)
            return false
        }
        
        val effectiveLang = effectiveLanguage(language)
        
        // Validate translation exists
        val translation = storyTranslationRepository.findByMasterStoryIdAndLanguage(id, effectiveLang)
        if (translation == null) {
            log.warn("Cannot reject audio for story id={} language={}: translation not found", id, effectiveLang)
            return false
        }
        
        // Clear approval timestamp
        storyTranslationRepository.updateNarrationApprovedAt(id, effectiveLang, null)
        log.info("Audio rejected for story id={} language={}", id, effectiveLang)
        
        // Optionally delete audio to force regeneration
        if (forceRegenerate) {
            val audioRecords = narrationAudioRepository.findAllByTranslationId(translation.id)
            audioRecords.forEach { audio ->
                if (audio.voiceProfile == "default") {
                    // Delete from S3 if applicable
                    if (audio.audioUrl.startsWith("stories/") && s3Client != null) {
                        try {
                            val bucketName = appProperties.storage.effectiveS3Bucket
                            s3Client.deleteObject(
                                DeleteObjectRequest.builder()
                                    .bucket(bucketName)
                                    .key(audio.audioUrl)
                                    .build()
                            )
                            log.info("Deleted audio from S3: {}", audio.audioUrl)
                        } catch (e: Exception) {
                            log.warn("Failed to delete audio from S3: {}", audio.audioUrl, e)
                        }
                    }
                    // Delete database record
                    narrationAudioRepository.deleteByTranslationIdAndVoiceProfile(translation.id, "default")
                    log.info("Deleted audio record for translation id={}", translation.id)
                }
            }
            
            // Clear TTS metadata cache
            if (ttsMetadataCache != null) {
                ttsMetadataCache.invalidateForStory(id, listOf(effectiveLang))
            }
        }
        
        // If story was in AUDIO_REVIEW, move back to APPROVED
        if (story.status == com.tamixa.domain.LibraryStoryStatus.AUDIO_REVIEW) {
            repository.updateStatus(id, com.tamixa.domain.LibraryStoryStatus.APPROVED)
            log.info("Story id={} moved back to APPROVED after audio rejection", id)
        }
        
        return true
    }

    /**
     * Approve audio for all languages that have READY audio.
     * 
     * Bulk operation that approves all languages with available audio.
     * Transitions story to AUDIO_REVIEW when all required languages are approved.
     * 
     * Valid only when story is in APPROVED status.
     * 
     * @param id Story ID
     * @return Map of language to approval success status
     */
    @Transactional
    fun approveAudioForAllLanguages(id: Long): Map<String, Boolean> {
        val story = repository.findById(id) ?: return emptyMap()
        
        // Validate story status
        if (story.status != com.tamixa.domain.LibraryStoryStatus.APPROVED) {
            log.warn("Cannot approve audio for story id={}: current status={}", id, story.status)
            return emptyMap()
        }
        
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val supportedLangs = (listOf(sourceLang) + appProperties.translationPipeline.targetLanguages
            .split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }).distinct()
        
        val results = mutableMapOf<String, Boolean>()
        
        for (lang in supportedLangs) {
            val translation = storyTranslationRepository.findByMasterStoryIdAndLanguage(id, lang)
            if (translation == null) {
                results[lang] = false
                continue
            }
            
            val hasAudio = narrationAudioRepository.existsByTranslationIdAndVoiceProfileAndStatus(
                translation.id, "default", NarrationAudioStatus.READY
            )
            
            if (hasAudio) {
                storyTranslationRepository.updateNarrationApprovedAt(id, lang, java.time.Instant.now())
                results[lang] = true
                log.info("Audio approved for story id={} language={}", id, lang)
            } else {
                results[lang] = false
                log.debug("Skipped approval for story id={} language={}: no READY audio", id, lang)
            }
        }
        
        // Check if all required languages are now approved
        if (allRequiredLanguagesHaveApprovedAudio(id)) {
            repository.updateStatus(id, com.tamixa.domain.LibraryStoryStatus.AUDIO_REVIEW)
            log.info("All languages approved for story id={}, transitioned to AUDIO_REVIEW", id)
        }
        
        return results
    }

    /**
     * Check if all required languages have approved audio.
     * 
     * @param id Story ID
     * @return true if all required languages have narration_approved_at set
     */
    private fun allRequiredLanguagesHaveApprovedAudio(id: Long): Boolean {
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val supportedLangs = (listOf(sourceLang) + appProperties.translationPipeline.targetLanguages
            .split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }).distinct()
        
        if (supportedLangs.isEmpty()) return false
        
        val translations = storyTranslationRepository.findByMasterStoryId(id)
        
        for (lang in supportedLangs) {
            val translation = translations.find { it.language.equals(lang, ignoreCase = true) }
            if (translation == null || translation.narrationApprovedAt == null) {
                return false
            }
            
            // Also verify audio exists
            val hasAudio = narrationAudioRepository.existsByTranslationIdAndVoiceProfileAndStatus(
                translation.id, "default", NarrationAudioStatus.READY
            )
            if (!hasAudio) {
                return false
            }
        }
        
        return true
    }

    /**
     * Get audio approval status for all languages.
     * 
     * @param id Story ID
     * @return Map of language to approval status (approved timestamp or null)
     */
    fun getAudioApprovalStatus(id: Long): Map<String, java.time.Instant?> {
        val sourceLang = appProperties.translationPipeline.sourceLanguage.trim().lowercase()
        val supportedLangs = (listOf(sourceLang) + appProperties.translationPipeline.targetLanguages
            .split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }).distinct()
        
        val translations = storyTranslationRepository.findByMasterStoryId(id)
        
        return supportedLangs.associateWith { lang ->
            translations.find { it.language.equals(lang, ignoreCase = true) }?.narrationApprovedAt
        }
    }
}
