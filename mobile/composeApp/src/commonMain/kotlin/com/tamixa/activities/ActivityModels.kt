package com.tamixa.activities

/**
 * Explore → Activities: data-driven craft projects. Every activity runs through the same screens (details, materials,
 * tutorial, completion, photo, noticing), so a new craft is a new [CraftActivity] entry in [ActivityCatalog] plus its
 * media — never a new screen.
 */

/** Text in several app languages. English is required and is the fallback for languages not authored yet. */
data class LocalizedText(val values: Map<String, String>) {
    constructor(en: String, ta: String? = null, hi: String? = null, te: String? = null, kn: String? = null, ml: String? = null) :
        this(listOfNotNull("en" to en, ta?.let { "ta" to it }, hi?.let { "hi" to it }, te?.let { "te" to it }, kn?.let { "kn" to it }, ml?.let { "ml" to it }).toMap())

    /** Text for [languageCode], or English. */
    fun resolve(languageCode: String): String = values[languageCode] ?: values.getValue("en")

    /** The language [resolve] actually returns for [languageCode] (so narration speaks it in the right voice). */
    fun languageFor(languageCode: String): String = if (languageCode in values) languageCode else "en"
}

enum class ActivityCategory(val key: String, val emoji: String) {
    ArtsAndCrafts("arts", "🎨"),
    PaperCrafts("paper", "📄"),
    CutAndCreate("cut", "✂️"),
    MakeAndPlay("play", "🧩"),
    NatureCrafts("nature", "🌿"),
    RecycleAndCreate("recycle", "♻️"),
    StemCrafts("stem", "🧪"),
    FestivalCrafts("festival", "🪔");

    companion object {
        fun fromKey(key: String?): ActivityCategory? = entries.firstOrNull { it.key == key }
    }
}

enum class ActivityDifficulty { Easy, Medium, Tricky }

enum class AdultHelp { None, Recommended, Required }

data class AgeBand(val min: Int, val max: Int)

data class ActivitySafety(
    val scissors: Boolean = false,
    val glue: Boolean = false,
    val adultHelp: AdultHelp = AdultHelp.None,
)

data class CraftMaterial(
    val id: String,
    val item: LocalizedText,
    /** Emoji shown on the large picture card (until per-material art exists). */
    val pictureIcon: String,
    val optional: Boolean = false,
    /** What the child can use instead; shown when they say they don't have it. */
    val substitutes: List<LocalizedText> = emptyList(),
)

/**
 * One tutorial step. [clip] names the step's media in [ActivityMediaRegistry] (a bundled video when one exists);
 * [scene] is the built-in animated illustration used until then (and when a video cannot play).
 * Instructions are app data, never baked into the media, so they can be translated.
 */
data class TutorialStep(
    val id: String,
    val clip: String,
    val voiceLine: LocalizedText,
    val textInstruction: LocalizedText,
    val scene: CraftScene,
    /** How long one loop of the animation lasts. Never used to advance the tutorial. */
    val optionalDurationMs: Int = 4_800,
)

data class ActivityBadge(val id: String, val title: LocalizedText, val icon: String)

data class CraftActivity(
    val id: String,
    val title: LocalizedText,
    val icon: String,
    val category: ActivityCategory,
    val ageBand: AgeBand,
    val durationMin: Int,
    val difficulty: ActivityDifficulty,
    /** Image keys in [ActivityMediaRegistry]; art falls back to [icon] on a tinted card while none is bundled. */
    val thumbnail: String,
    val heroImage: String,
    val tagline: LocalizedText,
    val skills: List<LocalizedText>,
    val safety: ActivitySafety,
    val materials: List<CraftMaterial>,
    val steps: List<TutorialStep>,
    /**
     * What the finished craft usually shows. Sent to the noticing service as context only — it is never a checklist
     * and the child is never measured against it.
     */
    val expectedFeatures: List<String>,
    val bonusIdeas: List<LocalizedText>,
    /** Technique tips for older makers (one per creation, only when Maker Tips is on). */
    val makerTips: List<LocalizedText>,
    val badge: ActivityBadge,
    /** Two soft colours for the activity's cards. */
    val tint: Pair<Long, Long>,
    val easyPick: Boolean = difficulty == ActivityDifficulty.Easy,
)

// ---------- Animated tutorial scenes ----------

/** A point in the square tutorial canvas: (0,0) top-left, (1,1) bottom-right. */
data class P(val x: Float, val y: Float)

/** A shape in a scene. With [to], it moves/morphs from [points] to [to] while the guide hand acts (a fold, a cut…). */
data class SceneShape(
    val points: List<P>,
    val color: Long,
    val to: List<P>? = null,
    /** Draw as a circle/ellipse fitted to the points' bounding box instead of a polygon. */
    val oval: Boolean = false,
    /** Show the shape only once the motion is done (eyes stuck on, spots drawn…). */
    val appears: Boolean = false,
    val outline: Boolean = true,
)

/** Animated guide marks drawn over the tutorial media. */
sealed interface GuideMark {
    /** Dotted line where to fold or cut. */
    data class FoldLine(val from: P, val to: P) : GuideMark
    /** Curved arrow showing the movement. */
    data class Arrow(val from: P, val to: P, val bend: Float = 0.25f) : GuideMark
    /** Soft pulsing ring around the part to look at. */
    data class Highlight(val center: P, val radius: Float) : GuideMark
    /** Illustrated hand (pointer) that travels along the motion. */
    data class Hand(val from: P, val to: P) : GuideMark
    /** Little sparkle when the step's result appears. */
    data class Sparkle(val at: P) : GuideMark
}

data class CraftScene(val shapes: List<SceneShape>, val guides: List<GuideMark> = emptyList())
