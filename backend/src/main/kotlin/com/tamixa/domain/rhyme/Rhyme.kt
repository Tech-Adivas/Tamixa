package com.tamixa.domain.rhyme

import java.time.Instant

/** Copyright basis of a rhyme's words. Every rhyme must carry one plus a source note. */
enum class RhymeCopyrightStatus { PUBLIC_DOMAIN, ORIGINAL, LICENSED }

/** Admin-managed nursery rhyme (Categories → Rhymes). */
data class Rhyme(
    val id: Long = 0,
    val title: String,
    val slug: String,
    val lyrics: String,
    /** Incremented whenever [lyrics] change so cached narration of older words is never served. */
    val lyricsVersion: Int = 1,
    val language: String = "en",
    val category: String = "classic",
    val description: String? = null,
    /** Storage key (covers/rhymes/…) or full URL; null = clients draw their own illustrated card. */
    val coverImage: String? = null,
    val ageMin: Int = 2,
    val ageMax: Int = 8,
    val copyrightStatus: RhymeCopyrightStatus,
    val copyrightSource: String,
    val isPublished: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    /** Non-blank lyric lines in reading order (blank lines separate verses). */
    val lines: List<String> get() = lyrics.lines().map { it.trim() }.filter { it.isNotEmpty() }
}

enum class RhymeAudioStatus { READY, FAILED }

/** One cached narration file for a rhyme in one voice (see [com.tamixa.application.rhyme.RhymeNarrationService]). */
data class RhymeAudio(
    val id: Long = 0,
    val rhymeId: Long,
    /** Parent's saved voice profile; null for the stock narrator. */
    val voiceProfileId: Long?,
    /** "default" or "cloned:{voiceProfileId}" — same voice keys as story narration. */
    val voiceKey: String,
    val lyricsVersion: Int,
    val narrationConfig: String,
    val provider: String,
    val model: String,
    val storagePath: String,
    val durationSeconds: Int,
    val status: RhymeAudioStatus = RhymeAudioStatus.READY,
    val createdAt: Instant = Instant.now(),
)
