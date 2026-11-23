package com.tamixa.notes

import com.tamixa.application.port.PreferencesPort
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A typed note: a title and the note text. Times are epoch milliseconds. */
@Serializable
data class Note(
    val id: Long,
    val title: String = "",
    val body: String = "",
    val updatedAt: Long = 0L,
) {
    val isBlank: Boolean get() = title.isBlank() && body.isBlank()
}

/**
 * One finger stroke on the whiteboard. [points] are x,y pairs as fractions of the board (0..1) so a drawing looks the
 * same on any screen size; [width] is a fraction of the board width. [erase] strokes paint the board colour.
 */
@Serializable
data class Stroke(
    val color: Long,
    val width: Float,
    val erase: Boolean = false,
    val points: List<Float> = emptyList(),
)

/** A whiteboard drawing, kept as strokes (small to store, sharp at any size, and it can be drawn on again). */
@Serializable
data class Drawing(
    val id: Long,
    val strokes: List<Stroke> = emptyList(),
    val updatedAt: Long = 0L,
    /** Board height ÷ width when it was drawn, so thumbnails keep the shape. */
    val aspect: Float = 1.3f,
)

@Serializable
data class NotesData(
    val notes: List<Note> = emptyList(),
    val drawings: List<Drawing> = emptyList(),
) {
    fun encode(): String = NotesCodec.json.encodeToString(serializer(), this)

    companion object {
        /** Unknown or broken data gives an empty notebook rather than a crash. */
        fun decode(raw: String): NotesData =
            if (raw.isBlank()) NotesData()
            else runCatching { NotesCodec.json.decodeFromString(serializer(), raw) }.getOrElse { NotesData() }
    }
}

internal object NotesCodec {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
}

/**
 * The child's notes and whiteboard drawings, saved on this device only (through [PreferencesPort]). Nothing is sent to
 * the server. On platforms whose preferences don't store notes yet (iOS for now), notes last until the app closes.
 */
class NotesRepository(
    private val preferences: PreferencesPort,
    private val now: () -> Long = { kotlinx.datetime.Clock.System.now().toEpochMilliseconds() },
) {
    /** For saves that must finish after a screen closes (leaving an editor with unsaved typing or strokes). */
    private val background = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)
    private val mutex = Mutex()
    private var loaded = false
    private val _data = MutableStateFlow(NotesData())
    val data: StateFlow<NotesData> = _data

    suspend fun load(): NotesData = mutex.withLock {
        if (!loaded) {
            _data.value = runCatching { NotesData.decode(preferences.getNotesData()) }
                .onFailure { TamixaLog.w(TAG, "Could not read notes: ${it::class.simpleName}") }
                .getOrDefault(NotesData())
            loaded = true
        }
        _data.value
    }

    fun note(id: Long): Note? = _data.value.notes.firstOrNull { it.id == id }
    fun drawing(id: Long): Drawing? = _data.value.drawings.firstOrNull { it.id == id }
    fun newId(): Long = now()

    /** Saves [note] (newest time). A note with no title and no text is removed instead of kept empty. */
    suspend fun saveNote(note: Note) = update { d ->
        val rest = d.notes.filterNot { it.id == note.id }
        d.copy(notes = if (note.isBlank) rest else rest + note.copy(updatedAt = now()))
    }

    fun saveNoteLater(note: Note) {
        background.launch { saveNote(note) }
    }

    suspend fun deleteNote(id: Long) = update { d -> d.copy(notes = d.notes.filterNot { it.id == id }) }

    /** Saves [drawing]; an empty board is removed instead of kept. */
    suspend fun saveDrawing(drawing: Drawing) = update { d ->
        val rest = d.drawings.filterNot { it.id == drawing.id }
        d.copy(drawings = if (drawing.strokes.isEmpty()) rest else rest + drawing.copy(updatedAt = now()))
    }

    fun saveDrawingLater(drawing: Drawing) {
        background.launch { saveDrawing(drawing) }
    }

    suspend fun deleteDrawing(id: Long) = update { d -> d.copy(drawings = d.drawings.filterNot { it.id == id }) }

    private suspend fun update(change: (NotesData) -> NotesData) {
        load()
        mutex.withLock {
            val next = change(_data.value)
            _data.value = next
            runCatching { preferences.setNotesData(next.encode()) }
                .onFailure { TamixaLog.w(TAG, "Could not save notes: ${it::class.simpleName}") }
        }
    }

    private companion object {
        const val TAG = "Notes"
    }
}
