package com.tamixa.application.port

import com.tamixa.domain.rhyme.Rhyme
import com.tamixa.domain.rhyme.RhymeAudio

interface RhymeRepositoryPort {
    fun save(rhyme: Rhyme): Rhyme
    fun findById(id: Long): Rhyme?
    fun findBySlug(slug: String): Rhyme?
    /** All rhymes (admin), ordered by sort order then title. */
    fun findAll(): List<Rhyme>
    /** Published rhymes, ordered by sort order then title. */
    fun findPublished(): List<Rhyme>
    fun deleteById(id: Long)
}

interface RhymeAudioRepositoryPort {
    fun find(
        rhymeId: Long,
        voiceKey: String,
        lyricsVersion: Int,
        narrationConfig: String,
        provider: String,
        model: String,
    ): RhymeAudio?
    fun save(audio: RhymeAudio): RhymeAudio
    fun findByRhymeId(rhymeId: Long): List<RhymeAudio>
    fun deleteByIds(ids: Collection<Long>)
}
