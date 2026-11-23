package com.tamixa.world

import com.tamixa.application.port.PreferencesPort
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi

/*
 * General Knowledge → World: the child spins a globe, taps a continent and reads its 20 question-and-answer cards.
 * Content (continent outlines + questions) is bundled in composeResources/files/world; progress stays on the device.
 */

/** The seven continents. [focusLon]/[focusLat] = where the globe turns to when the continent is picked. */
enum class Continent(val id: String, val ta: String, val en: String, val focusLon: Float, val focusLat: Float, val color: Long) {
    Asia("asia", "ஆசியா", "Asia", 88f, 32f, 0xFFF4A261),
    Africa("africa", "ஆப்பிரிக்கா", "Africa", 20f, 3f, 0xFFE9C46A),
    Europe("europe", "ஐரோப்பா", "Europe", 18f, 52f, 0xFFB388EB),
    NorthAmerica("north_america", "வட அமெரிக்கா", "North America", -100f, 45f, 0xFF4CC9A6),
    SouthAmerica("south_america", "தென் அமெரிக்கா", "South America", -60f, -16f, 0xFF7BD389),
    Australia("australia", "ஆஸ்திரேலியா", "Australia", 134f, -25f, 0xFFFF8C69),
    Antarctica("antarctica", "அண்டார்டிகா", "Antarctica", 0f, -78f, 0xFFE3F2FD);

    fun name(lang: String) = if (lang == "ta") ta else en

    companion object {
        fun byId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/** A Tamil / English text pair; other app languages fall back to English. */
@Serializable
data class WorldText(val ta: String, val en: String) {
    fun resolve(lang: String) = if (lang == "ta") ta else en
}

@Serializable
data class WorldQuestion(
    val id: String,
    val q: WorldText,
    val options: List<WorldText>,
    /** Index of the right answer in [options]. */
    val answer: Int,
    val explain: WorldText,
)

@Serializable
private data class QuestionFile(val continents: Map<String, List<WorldQuestion>> = emptyMap())

@Serializable
private data class ShapeFile(val continents: List<ShapeEntry> = emptyList())

@Serializable
private data class ShapeEntry(val id: String, val rings: List<List<Float>>)

/** One continent's land, as rings of (lon, lat) pairs in degrees: [x0, y0, x1, y1, …]. */
class ContinentShape(val continent: Continent, val rings: List<FloatArray>)

/** How many question-and-answer cards the child has read per continent id (furthest card). Stored as "v1|asia:14,africa:3". */
data class WorldQuizProgress(val read: Map<String, Int> = emptyMap()) {
    fun readFor(c: Continent) = read[c.id] ?: 0

    /** Keeps the furthest point reached; going back to earlier cards never lowers it. */
    fun withRead(c: Continent, count: Int): WorldQuizProgress =
        if (count > readFor(c)) copy(read = read + (c.id to count)) else this

    fun encode(): String = "v1|" + read.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

    companion object {
        fun decode(raw: String): WorldQuizProgress {
            val parts = raw.split("|")
            if (parts.size != 2 || parts[0] != "v1") return WorldQuizProgress()
            val map = parts[1].split(",").mapNotNull { entry ->
                val kv = entry.split(":")
                val c = Continent.byId(kv.getOrNull(0)) ?: return@mapNotNull null
                val score = kv.getOrNull(1)?.toIntOrNull()?.takeIf { it >= 0 } ?: return@mapNotNull null
                c.id to score
            }.toMap()
            return WorldQuizProgress(map)
        }
    }
}

/** Loads the bundled globe outlines and questions, and keeps the child's best scores. */
class WorldQuizRepository(private val preferences: PreferencesPort) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var shapes: List<ContinentShape>? = null
    private var questions: Map<String, List<WorldQuestion>>? = null
    private var loaded = false
    private val _progress = MutableStateFlow(WorldQuizProgress())
    val progress: StateFlow<WorldQuizProgress> = _progress

    @OptIn(ExperimentalResourceApi::class)
    suspend fun shapes(): List<ContinentShape> = mutex.withLock {
        shapes ?: runCatching {
            json.decodeFromString(ShapeFile.serializer(), Res.readBytes("$FOLDER/continents.json").decodeToString())
                .continents.mapNotNull { e -> Continent.byId(e.id)?.let { ContinentShape(it, e.rings.map(List<Float>::toFloatArray)) } }
        }.onFailure { TamixaLog.w(TAG, "Could not read globe outlines: ${it::class.simpleName}") }
            .getOrDefault(emptyList())
            .also { shapes = it }
    }

    @OptIn(ExperimentalResourceApi::class)
    suspend fun questions(c: Continent): List<WorldQuestion> = mutex.withLock {
        val all = questions ?: runCatching {
            json.decodeFromString(QuestionFile.serializer(), Res.readBytes("$FOLDER/questions.json").decodeToString()).continents
        }.onFailure { TamixaLog.w(TAG, "Could not read world questions: ${it::class.simpleName}") }
            .getOrDefault(emptyMap())
            .also { questions = it }
        all[c.id].orEmpty().filter { it.options.size >= 2 && it.answer in it.options.indices }
    }

    suspend fun loadProgress(): WorldQuizProgress = mutex.withLock {
        if (!loaded) {
            _progress.value = runCatching { WorldQuizProgress.decode(preferences.getWorldQuizProgress()) }
                .onFailure { TamixaLog.w(TAG, "Could not read progress: ${it::class.simpleName}") }
                .getOrDefault(WorldQuizProgress())
            loaded = true
        }
        _progress.value
    }

    /** Records that the child reached card [count] (1-based) of [c]. */
    suspend fun saveRead(c: Continent, count: Int) {
        loadProgress()
        mutex.withLock {
            val next = _progress.value.withRead(c, count)
            if (next == _progress.value) return
            _progress.value = next
            runCatching { preferences.setWorldQuizProgress(next.encode()) }
                .onFailure { TamixaLog.w(TAG, "Could not save progress: ${it::class.simpleName}") }
        }
    }

    companion object {
        const val FOLDER = "files/world"
        private const val TAG = "WorldQuiz"
    }
}
