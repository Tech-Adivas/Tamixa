package com.tamixa.notes

import com.tamixa.application.port.PreferencesPort
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotesTest {
    @Test
    fun dataRoundTripsThroughJson() {
        val d = NotesData(
            notes = listOf(Note(1, "யானைக் கதை", "நண்பர்களுக்கு உதவு", 10)),
            drawings = listOf(Drawing(2, listOf(Stroke(0xFFE63946, 0.03f, false, listOf(0.1f, 0.2f, 0.3f, 0.4f))), 20, 1.4f)),
        )
        assertEquals(d, NotesData.decode(d.encode()))
    }

    @Test
    fun brokenOrEmptyDataGivesEmptyNotebook() {
        assertEquals(NotesData(), NotesData.decode(""))
        assertEquals(NotesData(), NotesData.decode("{not json"))
    }

    @Test
    fun repositorySavesUpdatesAndDropsBlankNotes() = runTest {
        val prefs = FakeNotesPrefs()
        var clock = 100L
        val repo = NotesRepository(prefs) { clock++ }
        repo.saveNote(Note(1, "Title", "Body"))
        assertEquals("Title", repo.note(1)?.title)
        repo.saveNote(Note(1, "New", "Body"))
        assertEquals(1, repo.data.value.notes.size)
        assertEquals("New", repo.note(1)?.title)
        repo.saveNote(Note(1, " ", ""))
        assertNull(repo.note(1))
        // Stored on the device: a fresh repository reads it back.
        repo.saveNote(Note(2, "Kept", ""))
        val again = NotesRepository(prefs)
        again.load()
        assertEquals("Kept", again.note(2)?.title)
    }

    @Test
    fun emptyDrawingIsNotKeptAndDeleteRemoves() = runTest {
        val repo = NotesRepository(FakeNotesPrefs())
        repo.saveDrawing(Drawing(5))
        assertTrue(repo.data.value.drawings.isEmpty())
        repo.saveDrawing(Drawing(5, listOf(Stroke(0xFF000000, 0.01f, points = listOf(0.5f, 0.5f)))))
        assertEquals(1, repo.data.value.drawings.size)
        repo.deleteDrawing(5)
        assertTrue(repo.data.value.drawings.isEmpty())
    }
}

/** In-memory preferences that keep only the notes data. */
private class FakeNotesPrefs : PreferencesPort by com.tamixa.game.tangram.FakeTangramPreferences() {
    private var stored = ""
    override suspend fun getNotesData(): String = stored
    override suspend fun setNotesData(value: String) { stored = value }
}
