package com.tamixa.application.rhyme

import com.tamixa.application.narration.AudioStorageService
import com.tamixa.application.narration.TTSService
import com.tamixa.application.port.RhymeAudioRepositoryPort
import com.tamixa.application.port.RhymeRepositoryPort
import com.tamixa.application.port.VoiceRepositoryPort
import com.tamixa.application.stream.AudioLinkSigner
import com.tamixa.application.stream.CoverImageUrlResolver
import com.tamixa.application.stream.SubscriptionGuard
import com.tamixa.domain.VoiceProfile
import com.tamixa.domain.rhyme.Rhyme
import com.tamixa.domain.rhyme.RhymeAudio
import com.tamixa.domain.rhyme.RhymeCopyrightStatus
import com.tamixa.domain.subscription.UpgradeRequiredException
import com.tamixa.infrastructure.config.AppProperties
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

/** In-memory ports so caching / invalidation behaviour is tested end to end without a database. */
private class FakeRhymes : RhymeRepositoryPort {
    val rows = linkedMapOf<Long, Rhyme>()
    private var next = 1L
    override fun save(rhyme: Rhyme): Rhyme {
        val r = if (rhyme.id == 0L) rhyme.copy(id = next++) else rhyme
        rows[r.id] = r
        return r
    }
    override fun findById(id: Long) = rows[id]
    override fun findBySlug(slug: String) = rows.values.firstOrNull { it.slug == slug }
    override fun findAll() = rows.values.sortedWith(compareBy({ it.sortOrder }, { it.title }))
    override fun findPublished() = findAll().filter { it.isPublished }
    override fun deleteById(id: Long) { rows.remove(id) }
}

private class FakeAudios : RhymeAudioRepositoryPort {
    val rows = linkedMapOf<Long, RhymeAudio>()
    private var next = 1L
    override fun find(rhymeId: Long, voiceKey: String, lyricsVersion: Int, narrationConfig: String, provider: String, model: String) =
        rows.values.firstOrNull {
            it.rhymeId == rhymeId && it.voiceKey == voiceKey && it.lyricsVersion == lyricsVersion &&
                it.narrationConfig == narrationConfig && it.provider == provider && it.model == model
        }
    override fun save(audio: RhymeAudio): RhymeAudio {
        val a = if (audio.id == 0L) audio.copy(id = next++) else audio
        rows[a.id] = a
        return a
    }
    override fun findByRhymeId(rhymeId: Long) = rows.values.filter { it.rhymeId == rhymeId }
    override fun deleteByIds(ids: Collection<Long>) { ids.forEach { rows.remove(it) } }
}

class RhymeServicesTest {
    private lateinit var rhymes: FakeRhymes
    private lateinit var audios: FakeAudios
    private lateinit var tts: TTSService
    private lateinit var storage: AudioStorageService
    private lateinit var voices: VoiceRepositoryPort
    private lateinit var guard: SubscriptionGuard
    private lateinit var signer: AudioLinkSigner
    private lateinit var service: RhymeService
    private lateinit var narration: RhymeNarrationService

    private val mp3 = ByteArray(16_000) { 1 }

    private fun upsert(lyrics: String = "Twinkle, twinkle, little star,\nHow I wonder what you are!", published: Boolean = true) =
        RhymeUpsert(
            title = "Twinkle Star",
            lyrics = lyrics,
            copyrightStatus = RhymeCopyrightStatus.PUBLIC_DOMAIN,
            copyrightSource = "Jane Taylor (1806). Public domain.",
            isPublished = published,
        )

    @BeforeEach
    fun setUp() {
        rhymes = FakeRhymes()
        audios = FakeAudios()
        tts = mock { on { synthesize(any(), any(), any()) } doReturn mp3 }
        storage = mock {
            on { putNarrationObject(any(), any(), any()) } doReturn true
            on { deleteNarrationAudio(any()) } doReturn true
        }
        voices = mock()
        guard = mock()
        signer = mock {
            on { requiresSignature(any()) } doReturn true
            on { signatureQuery(any(), any()) } doReturn "exp=1&sig=abc"
        }
        val props = AppProperties(audio = AppProperties.AudioProperties(publicBaseUrl = "http://10.0.2.2:8080"))
        service = RhymeService(rhymes, audios, CoverImageUrlResolver(props, null), storage, null)
        narration = RhymeNarrationService(
            rhymes, audios, voices, guard, props, signer, tts, storage, null,
            narratorProvider = "elevenlabs", narratorVoiceId = "george", clonedModel = "eleven_multilingual_v2",
        )
        whenever(voices.findByIdAndParentId(eq(5L), eq(7L))) doReturn
            VoiceProfile(id = 5, parentId = 7, encryptedEmbedding = ByteArray(0), createdAt = Instant.now(), elevenlabsVoiceId = "el-5")
    }

    // ------------------------------------------------------------ admin CRUD

    @Test
    fun `create validates, slugs and stores the rhyme`() {
        val r = service.create(upsert())
        assertEquals("twinkle-star", r.slug)
        assertEquals(1, r.lyricsVersion)
        assertEquals("twinkle-star-2", service.create(upsert()).slug, "duplicate titles get unique slugs")
        assertThrows<IllegalArgumentException> { service.create(upsert().copy(lyrics = "  ")) }
        assertThrows<IllegalArgumentException> { service.create(upsert().copy(copyrightSource = "")) }
        assertThrows<IllegalArgumentException> { service.create(upsert().copy(ageMin = 9, ageMax = 3)) }
        assertThrows<IllegalArgumentException> { service.create(upsert().copy(language = "English!")) }
    }

    @Test
    fun `unpublished rhymes are hidden from children and can be published`() {
        val r = service.create(upsert(published = false))
        assertTrue(service.listPublished().isEmpty())
        assertThrows<RhymeNotFoundException> { service.getPublished(r.id) }
        service.setPublished(r.id, true)
        assertEquals(listOf(r.id), service.listPublished().map { it.id })
        service.setPublished(r.id, false)
        assertTrue(service.listPublished().isEmpty())
    }

    @Test
    fun `library filters by category, language and title search`() {
        service.create(upsert().copy(title = "Baa Baa", category = "animals"))
        service.create(upsert().copy(title = "Twinkle", category = "bedtime"))
        service.create(upsert().copy(title = "Nila Nila", language = "ta", category = "bedtime"))
        assertEquals(listOf("Baa Baa"), service.listPublished(category = "animals").map { it.title })
        assertEquals(listOf("Nila Nila"), service.listPublished(language = "ta").map { it.title })
        assertEquals(listOf("Twinkle"), service.listPublished(language = "en", query = "twink").map { it.title })
        assertEquals(listOf("animals", "bedtime"), service.publishedCategories("en").sorted())
    }

    @Test
    fun `delete removes the rhyme and its audio files`() {
        val r = service.create(upsert())
        narration.narrate(r.id, parentId = 7, voiceProfileId = 5)
        service.delete(r.id)
        assertTrue(rhymes.rows.isEmpty())
        assertTrue(audios.rows.isEmpty())
        verify(storage).deleteNarrationAudio(any())
    }

    @Test
    fun `cover upload accepts real images only`() {
        assertEquals("png", RhymeService.imageExtension(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0, 0), "image/png"))
        assertEquals("jpg", RhymeService.imageExtension(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0), "image/jpeg"))
        assertEquals(null, RhymeService.imageExtension("<svg></svg>".toByteArray(), "image/svg+xml"))
        assertEquals(null, RhymeService.imageExtension(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47), "text/html"))
    }

    // ------------------------------------------------------------ narration + cache

    @Test
    fun `first request generates with the parent's cloned voice, second reuses the cache`() {
        val r = service.create(upsert())
        val first = narration.narrate(r.id, parentId = 7, voiceProfileId = 5)
        assertFalse(first.cached)
        assertEquals("cloned:5", first.voiceKey)
        assertTrue(first.audioUrl.contains("/audio/stories/rhymes/${r.id}/en/v1-"))
        assertTrue(first.audioUrl.contains("/cloned_5.mp3?exp="), "cloned audio links are signed")
        verify(guard).enforcePremiumVoiceAccess("cloned:5", 7L, "en")

        val second = narration.narrate(r.id, parentId = 7, voiceProfileId = 5)
        assertTrue(second.cached)
        verify(tts, org.mockito.kotlin.times(1)).synthesize(any(), any(), eq("cloned:5"))
        assertEquals(1, audios.rows.size)
    }

    @Test
    fun `narrator and cloned voice are cached separately`() {
        val r = service.create(upsert())
        narration.narrate(r.id, parentId = 7, voiceProfileId = null)
        narration.narrate(r.id, parentId = 7, voiceProfileId = 5)
        assertEquals(setOf("default", "cloned:5"), audios.rows.values.map { it.voiceKey }.toSet())
        assertTrue(audios.rows.values.first { it.voiceKey == "default" }.storagePath.endsWith("/narrator.mp3"))
    }

    @Test
    fun `changing lyrics invalidates cached narration, other edits keep it`() {
        val r = service.create(upsert())
        narration.narrate(r.id, parentId = 7, voiceProfileId = 5)

        val retitled = service.update(r.id, upsert().copy(title = "Twinkle Twinkle"))
        assertEquals(1, retitled.lyricsVersion)
        assertTrue(narration.narrate(r.id, parentId = 7, voiceProfileId = 5).cached)

        val changed = service.update(r.id, upsert(lyrics = "Twinkle, twinkle, little star,\nUp above the world so high."))
        assertEquals(2, changed.lyricsVersion)
        assertTrue(audios.rows.isEmpty(), "old-version audio rows are removed")
        verify(storage).deleteNarrationAudio(any())
        val fresh = narration.narrate(r.id, parentId = 7, voiceProfileId = 5)
        assertFalse(fresh.cached)
        assertEquals(2, fresh.lyricsVersion)
        assertTrue(fresh.audioUrl.contains("/v2-"))
    }

    @Test
    fun `another parent's voice is refused without calling the provider`() {
        val r = service.create(upsert())
        assertThrows<RhymeVoiceNotAvailableException> { narration.narrate(r.id, parentId = 8, voiceProfileId = 5) }
        assertThrows<RhymeVoiceNotAvailableException> { narration.narrate(r.id, parentId = null, voiceProfileId = 5) }
        verify(tts, never()).synthesize(any(), any(), any())
    }

    @Test
    fun `plan without voice cloning gets the upgrade error`() {
        val r = service.create(upsert())
        whenever(guard.enforcePremiumVoiceAccess(eq("cloned:5"), anyOrNull(), any())).doThrow(UpgradeRequiredException("Upgrade"))
        assertThrows<UpgradeRequiredException> { narration.narrate(r.id, parentId = 7, voiceProfileId = 5) }
        verify(tts, never()).synthesize(any(), any(), any())
    }

    @Test
    fun `provider failure is reported and nothing is cached, so a retry works`() {
        val r = service.create(upsert())
        whenever(tts.synthesize(any(), any(), any())).doReturn(null)
        assertThrows<RhymeNarrationUnavailableException> { narration.narrate(r.id, parentId = 7, voiceProfileId = 5) }
        whenever(tts.synthesize(any(), any(), any())).doThrow(RuntimeException("quota"))
        assertThrows<RhymeNarrationUnavailableException> { narration.narrate(r.id, parentId = 7, voiceProfileId = 5) }
        assertTrue(audios.rows.isEmpty())
        whenever(tts.synthesize(any(), any(), any())).doReturn(mp3)
        assertFalse(narration.narrate(r.id, parentId = 7, voiceProfileId = 5).cached)
    }

    @Test
    fun `storage failure is reported`() {
        val r = service.create(upsert())
        whenever(storage.putNarrationObject(any(), any(), any())).doReturn(false)
        assertThrows<RhymeNarrationUnavailableException> { narration.narrate(r.id, parentId = 7, voiceProfileId = null) }
        assertTrue(audios.rows.isEmpty())
    }

    @Test
    fun `drafts are narrated only for admin preview`() {
        val r = service.create(upsert(published = false))
        assertThrows<RhymeNotFoundException> { narration.narrate(r.id, parentId = 7, voiceProfileId = null) }
        assertEquals("default", narration.narrate(r.id, parentId = null, voiceProfileId = null, requirePublished = false).voiceKey)
    }

    @Test
    fun `placeholder narrator provider is not passed off as narration`() {
        val placeholder = RhymeNarrationService(
            rhymes, audios, voices, guard, AppProperties(), signer, tts, storage, null, narratorProvider = "tamixa",
        )
        val r = service.create(upsert())
        assertThrows<RhymeNarrationUnavailableException> { placeholder.narrate(r.id, parentId = 7, voiceProfileId = null) }
    }

    @Test
    fun `narration script reads line by line with pauses and safe text`() {
        val script = RhymeNarrationService.narrationScript("Little Miss Muffet\nSat on a tuffet\n\nCurds & whey <yum>")
        assertTrue(script.startsWith("<speak>") && script.endsWith("</speak>"))
        assertTrue(script.contains("Little Miss Muffet,"), "mid-verse line gets a comma")
        assertTrue(script.contains("Sat on a tuffet."), "verse end gets a full stop")
        assertTrue(script.contains("<break time=\"900ms\"/>"), "longer pause between verses")
        assertTrue(script.contains("Curds &amp; whey &lt;yum&gt;"), "text is XML-escaped")
    }
}
