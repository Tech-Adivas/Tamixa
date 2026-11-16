package com.tamixa.school

/*
 * Class 1 Tamil → உயிரெழுத்துகள் → Topic 3 "எழுதிப் பழகுவோம்": watch a hand write the letter, then trace it (checked against the letter's shape).
 * Phase A: which letters have a lesson, and the lesson stages. Stroke paths (normalized, teacher-verified) come in
 * Phase B as data, separate from UI code.
 */

/** The stages of a handwriting lesson, in order: watch the demonstration, then trace the dotted letter. */
enum class TracingStage { Watch, Trace }

object TamilTracingLessons {
    /** All 12 vowels in order; only those in [available] have a lesson yet. */
    val LETTERS: List<String> = listOf("அ", "ஆ", "இ", "ஈ", "உ", "ஊ", "எ", "ஏ", "ஐ", "ஒ", "ஓ", "ஔ")

    /** Letters whose lesson is open (all 12 vowels). */
    val available: Set<String> = LETTERS.toSet()

    fun isAvailable(letter: String) = letter in available
}

/** Letters whose handwriting practice the child has finished (attempted; freehand is not graded). */
data class TracingProgress(val completed: Set<String> = emptySet()) {
    fun isCompleted(letter: String) = letter in completed

    /** "v1|0,3" — letter indexes in [TamilTracingLessons.LETTERS] (no Tamil text in the stored value). */
    fun encode(): String =
        "v1|" + completed.map { TamilTracingLessons.LETTERS.indexOf(it) }.filter { it >= 0 }.sorted().joinToString(",")

    companion object {
        fun decode(raw: String): TracingProgress {
            val parts = raw.split("|")
            if (parts.size != 2 || parts[0] != "v1") return TracingProgress()
            return TracingProgress(parts[1].split(",").mapNotNull { it.toIntOrNull()?.let(TamilTracingLessons.LETTERS::getOrNull) }.toSet())
        }
    }
}

/** Saves handwriting practice completion on the device. */
class TracingProgressRepository(private val preferences: com.tamixa.application.port.PreferencesPort) {
    private val mutex = kotlinx.coroutines.sync.Mutex()
    private val _progress = kotlinx.coroutines.flow.MutableStateFlow(TracingProgress())
    val progress: kotlinx.coroutines.flow.StateFlow<TracingProgress> = _progress
    private var loaded = false

    suspend fun load(): TracingProgress {
        mutex.lock()
        try {
            if (!loaded) {
                _progress.value = runCatching { TracingProgress.decode(preferences.getTracingProgress()) }
                    .onFailure { com.tamixa.util.TamixaLog.w(TAG, "Could not read progress: ${it::class.simpleName}") }
                    .getOrDefault(TracingProgress())
                loaded = true
            }
            return _progress.value
        } finally {
            mutex.unlock()
        }
    }

    suspend fun markCompleted(letter: String) {
        load()
        val next = TracingProgress(_progress.value.completed + letter)
        _progress.value = next
        runCatching { preferences.setTracingProgress(next.encode()) }
            .onFailure { com.tamixa.util.TamixaLog.w(TAG, "Could not save progress: ${it::class.simpleName}") }
        com.tamixa.util.TamixaLog.i(TAG, "Handwriting practice finished: letter #${TamilTracingLessons.LETTERS.indexOf(letter)}")
    }

    private companion object {
        const val TAG = "TamilTracing"
    }
}
