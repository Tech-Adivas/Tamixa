package com.tamixa.application.rhyme

import com.tamixa.application.narration.AudioStorageService
import com.tamixa.application.port.ImageStoragePort
import com.tamixa.application.port.RhymeAudioRepositoryPort
import com.tamixa.application.port.RhymeRepositoryPort
import com.tamixa.application.stream.CoverImageUrlResolver
import com.tamixa.domain.rhyme.Rhyme
import com.tamixa.domain.rhyme.RhymeCopyrightStatus
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

class RhymeNotFoundException(id: Long) : RuntimeException("Rhyme not found: $id")

/** Fields an admin sets on a rhyme (create and full update). */
data class RhymeUpsert(
    val title: String,
    val lyrics: String,
    val language: String = "en",
    val category: String = "classic",
    val description: String? = null,
    val ageMin: Int = 2,
    val ageMax: Int = 8,
    val copyrightStatus: RhymeCopyrightStatus,
    val copyrightSource: String,
    val isPublished: Boolean = false,
    val sortOrder: Int = 0,
    /** Optional existing cover URL / storage key (uploads go through [RhymeService.uploadCover]). */
    val coverImage: String? = null,
)

/** Rhyme library: child-facing reads (published only) and admin management. */
@Service
class RhymeService(
    private val rhymes: RhymeRepositoryPort,
    private val audios: RhymeAudioRepositoryPort,
    private val coverUrls: CoverImageUrlResolver,
    @Autowired(required = false) private val audioStorage: AudioStorageService?,
    @Autowired(required = false) private val imageStorage: ImageStoragePort?,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // ---------------------------------------------------------------- child app

    /** Published rhymes, optionally filtered by language, category and a title search. */
    fun listPublished(language: String? = null, category: String? = null, query: String? = null): List<Rhyme> {
        val lang = language?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val cat = category?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val q = query?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        return rhymes.findPublished().filter { r ->
            (lang == null || r.language == lang) &&
                (cat == null || r.category == cat) &&
                (q == null || r.title.lowercase().contains(q))
        }
    }

    fun getPublished(id: Long): Rhyme = rhymes.findById(id)?.takeIf { it.isPublished } ?: throw RhymeNotFoundException(id)

    /** Categories that have at least one published rhyme, in first-appearance order. */
    fun publishedCategories(language: String? = null): List<String> =
        listPublished(language = language).map { it.category }.distinct()

    fun coverUrl(rhyme: Rhyme): String? = rhyme.coverImage?.let { coverUrls.resolveCoverPath(it) }

    // ---------------------------------------------------------------- admin

    fun adminList(): List<Rhyme> = rhymes.findAll()

    fun adminGet(id: Long): Rhyme = rhymes.findById(id) ?: throw RhymeNotFoundException(id)

    @Transactional
    fun create(input: RhymeUpsert): Rhyme {
        val clean = validate(input)
        val now = Instant.now()
        val saved = rhymes.save(
            Rhyme(
                title = clean.title,
                slug = uniqueSlug(clean.title, excludeId = null),
                lyrics = clean.lyrics,
                language = clean.language,
                category = clean.category,
                description = clean.description,
                coverImage = clean.coverImage,
                ageMin = clean.ageMin,
                ageMax = clean.ageMax,
                copyrightStatus = clean.copyrightStatus,
                copyrightSource = clean.copyrightSource,
                isPublished = clean.isPublished,
                sortOrder = clean.sortOrder,
                createdAt = now,
                updatedAt = now,
            ),
        )
        log.info("Rhyme created id={} slug={} published={}", saved.id, saved.slug, saved.isPublished)
        return saved
    }

    /** Full update. Changing the lyrics bumps [Rhyme.lyricsVersion] and removes narration made from the old words. */
    @Transactional
    fun update(id: Long, input: RhymeUpsert): Rhyme {
        val existing = adminGet(id)
        val clean = validate(input)
        val lyricsChanged = normalizeLyrics(existing.lyrics) != clean.lyrics
        val updated = rhymes.save(
            existing.copy(
                title = clean.title,
                slug = if (clean.title == existing.title) existing.slug else uniqueSlug(clean.title, excludeId = id),
                lyrics = clean.lyrics,
                lyricsVersion = if (lyricsChanged) existing.lyricsVersion + 1 else existing.lyricsVersion,
                language = clean.language,
                category = clean.category,
                description = clean.description,
                coverImage = clean.coverImage ?: existing.coverImage,
                ageMin = clean.ageMin,
                ageMax = clean.ageMax,
                copyrightStatus = clean.copyrightStatus,
                copyrightSource = clean.copyrightSource,
                isPublished = clean.isPublished,
                sortOrder = clean.sortOrder,
                updatedAt = Instant.now(),
            ),
        )
        if (lyricsChanged) {
            val removed = purgeAudio(id) { it.lyricsVersion < updated.lyricsVersion }
            log.info("Rhyme id={} lyrics changed → version {} ({} cached narrations removed)", id, updated.lyricsVersion, removed)
        }
        return updated
    }

    @Transactional
    fun setPublished(id: Long, published: Boolean): Rhyme {
        val existing = adminGet(id)
        if (published) validate(existing.toUpsert())
        return rhymes.save(existing.copy(isPublished = published, updatedAt = Instant.now()))
    }

    @Transactional
    fun delete(id: Long) {
        adminGet(id)
        purgeAudio(id) { true }
        rhymes.deleteById(id)
        log.info("Rhyme deleted id={}", id)
    }

    /** Stores an uploaded cover illustration (PNG / JPEG / WebP, ≤ 3 MB). */
    @Transactional
    fun uploadCover(id: Long, bytes: ByteArray, contentType: String?): Rhyme {
        val existing = adminGet(id)
        val ext = imageExtension(bytes, contentType)
            ?: throw IllegalArgumentException("Cover must be a PNG, JPEG or WebP image")
        require(bytes.size <= MAX_COVER_BYTES) { "Cover image must be 3 MB or smaller" }
        val storage = imageStorage ?: throw IllegalStateException("Image storage is not configured")
        val key = storage.storeRhymeCoverImage(id, bytes, ext)
            ?: throw IllegalStateException("Could not store the cover image")
        return rhymes.save(existing.copy(coverImage = key, updatedAt = Instant.now()))
    }

    // ---------------------------------------------------------------- helpers

    private fun purgeAudio(rhymeId: Long, predicate: (com.tamixa.domain.rhyme.RhymeAudio) -> Boolean): Int {
        val stale = audios.findByRhymeId(rhymeId).filter(predicate)
        if (stale.isEmpty()) return 0
        stale.forEach { a -> runCatching { audioStorage?.deleteNarrationAudio(a.storagePath) } }
        audios.deleteByIds(stale.map { it.id })
        return stale.size
    }

    private fun uniqueSlug(title: String, excludeId: Long?): String {
        val base = slugify(title)
        var slug = base
        var n = 2
        while (true) {
            val clash = rhymes.findBySlug(slug)
            if (clash == null || clash.id == excludeId) return slug
            slug = "$base-${n++}"
        }
    }

    companion object {
        const val MAX_LYRICS_CHARS = 5000
        const val MAX_COVER_BYTES = 3 * 1024 * 1024
        private val LANGUAGE = Regex("^[a-z]{2,3}(-[a-z]{2})?$")
        private val CATEGORY = Regex("^[a-z0-9][a-z0-9-]{0,39}$")

        /** Trims every line, collapses runs of blank lines to one (verse break), normalises line endings. */
        fun normalizeLyrics(raw: String): String =
            raw.replace("\r\n", "\n").replace('\r', '\n').lines().map { it.trim() }
                .joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()

        fun slugify(title: String): String =
            title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(200).ifBlank { "rhyme" }

        /** Throws [IllegalArgumentException] (→ 400) with a readable message; returns trimmed input. */
        fun validate(input: RhymeUpsert): RhymeUpsert {
            val title = input.title.trim()
            require(title.isNotEmpty()) { "Title is required" }
            require(title.length <= 200) { "Title must be 200 characters or fewer" }
            val lyrics = normalizeLyrics(input.lyrics)
            require(lyrics.isNotEmpty()) { "Lyrics are required" }
            require(lyrics.length <= MAX_LYRICS_CHARS) { "Lyrics must be $MAX_LYRICS_CHARS characters or fewer" }
            val language = input.language.trim().lowercase()
            require(LANGUAGE.matches(language)) { "Language must be a code like en, ta or hi" }
            val category = input.category.trim().lowercase().replace(Regex("\\s+"), "-")
            require(CATEGORY.matches(category)) { "Category must be lowercase letters, numbers or dashes" }
            require(input.ageMin in 0..18 && input.ageMax in 0..18 && input.ageMin <= input.ageMax) {
                "Age range must be within 0–18 and min ≤ max"
            }
            val source = input.copyrightSource.trim()
            require(source.isNotEmpty()) { "Copyright source is required (where the words come from and why they may be used)" }
            require(source.length <= 500) { "Copyright source must be 500 characters or fewer" }
            val description = input.description?.trim()?.takeIf { it.isNotEmpty() }
            require((description?.length ?: 0) <= 500) { "Description must be 500 characters or fewer" }
            return input.copy(
                title = title,
                lyrics = lyrics,
                language = language,
                category = category,
                description = description,
                copyrightSource = source,
                coverImage = input.coverImage?.trim()?.takeIf { it.isNotEmpty() },
            )
        }

        /** Detects the image type from magic bytes (content type alone is not trusted). */
        fun imageExtension(bytes: ByteArray, contentType: String?): String? {
            fun at(i: Int) = bytes.getOrNull(i)?.toInt()?.and(0xFF)
            val type = when {
                at(0) == 0x89 && at(1) == 0x50 && at(2) == 0x4E && at(3) == 0x47 -> "png"
                at(0) == 0xFF && at(1) == 0xD8 && at(2) == 0xFF -> "jpg"
                bytes.size > 12 && String(bytes, 0, 4) == "RIFF" && String(bytes, 8, 4) == "WEBP" -> "webp"
                else -> null
            }
            val declared = contentType?.lowercase()
            if (type != null && declared != null && !declared.startsWith("image/")) return null
            return type
        }
    }
}

private fun Rhyme.toUpsert() = RhymeUpsert(
    title, lyrics, language, category, description, ageMin, ageMax, copyrightStatus, copyrightSource, isPublished, sortOrder, coverImage,
)
