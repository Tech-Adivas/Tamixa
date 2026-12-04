package com.tamixa.discovery

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * "Do You Know?" — one surprising, human-reviewed discovery a day on Home, with Remember? reviews on day 2 and day 7.
 * (Separate from the backend Daily Discovery in Fun & Learn → Today.)
 * Content is data: every discovery carries both age versions, its animation template, review question and editorial
 * metadata. Only [ContentStatus.Published] content ever reaches a child.
 */

/** Text per app language ("en" required, the fallback). */
typealias Text = Map<String, String>

fun Text.resolve(lang: String): String = this[lang] ?: this["en"].orEmpty()
fun Text.languageFor(lang: String): String = if (containsKey(lang)) lang else "en"

@Serializable
enum class DiscoveryCategory(val emoji: String) {
    @SerialName("animals") Animals("🐾"),
    @SerialName("india") India("🇮🇳"),
    @SerialName("space") Space("🪐"),
    @SerialName("body") Body("🫀"),
    @SerialName("nature") Nature("🌿"),
    @SerialName("science") Science("🔬"),
    @SerialName("dinosaurs") Dinosaurs("🦕"),
    @SerialName("inventions") Inventions("💡"),
    @SerialName("art") Art("🎨"),
    @SerialName("earth") Earth("🌍"),
}

/** Editorial pipeline. Only [Published] reaches children; AI may draft, never publish. */
@Serializable
enum class ContentStatus {
    @SerialName("draft") Draft,
    @SerialName("review") Review,
    @SerialName("approved") Approved,
    @SerialName("published") Published,
    @SerialName("expired") Expired,
    @SerialName("archived") Archived,
}

@Serializable
enum class ClaimType {
    /** Stable fact. */
    @SerialName("established") Established,
    /** Uncertain / evolving: wording must keep the uncertainty ("Scientists think…"). */
    @SerialName("scientistsThink") ScientistsThink,
    /** Time-sensitive (populations, records, missions): needs [Discovery.asOf] and [Discovery.reviewAgainBy]. */
    @SerialName("countOrRecord") CountOrRecord,
}

@Serializable
enum class InteractionType {
    @SerialName("fact") Fact,
    @SerialName("guess") Guess,
    @SerialName("spotIt") SpotIt,
    // Schema-ready, switched off until content + safety review (see [DiscoveryFeatures]).
    @SerialName("trueOrSurprising") TrueOrSurprising,
    @SerialName("listen") Listen,
    @SerialName("experiment") Experiment,
}

/** Interaction types the V1 UI supports. Others stay behind this flag until reviewed. */
object DiscoveryFeatures {
    val enabledInteractions: Set<InteractionType> = setOf(InteractionType.Fact, InteractionType.Guess, InteractionType.SpotIt)
}

@Serializable
enum class AnimationTemplate {
    @SerialName("animal") Animal,
    @SerialName("space") Space,
    @SerialName("body") Body,
    @SerialName("nature") Nature,
    @SerialName("number") Number,
    @SerialName("india") India,
}

@Serializable
enum class AdultHelpLevel {
    @SerialName("none") None,
    @SerialName("recommended") Recommended,
    @SerialName("required") Required,
}

@Serializable
enum class Sensitivity {
    @SerialName("none") None,
    /** Topic needed (and passed) sensitivity review: history, culture, death, predation… */
    @SerialName("reviewed") Reviewed,
    /** Needs review: never published until moved to [Reviewed]. */
    @SerialName("needsReview") NeedsReview,
}

@Serializable
enum class AgeGroup {
    /** Tell → show → find/choose → feedback. */
    @SerialName("age4to6") Age4to6,
    /** What do you think? → picture choices → reveal → why. */
    @SerialName("age7to10") Age7to10;

    companion object {
        fun forAge(age: Int): AgeGroup = if (age <= 6) Age4to6 else Age7to10
    }
}

@Serializable
data class PictureChoice(val emoji: String, val label: Text)

@Serializable
data class ChoicePrompt(val prompt: Text, val choices: List<PictureChoice>, val correctIndex: Int)

@Serializable
data class AgeVersion(
    val teaser: Text,
    val short: Text,
    val detail: Text,
    /** What "Tell Me!" reads; may differ from the on-screen text. */
    val voice: Text,
    /** Picture question: "Which one has THREE hearts?" (spotIt, ages 4–6) or "What do you think it is?" (guess). */
    val question: ChoicePrompt? = null,
)

@Serializable
data class Illustration(
    /** Emoji art used until illustrated assets exist (see DiscoveryArt). */
    val emoji: String,
    /** Optional drawable key in DiscoveryArt. */
    val asset: String? = null,
    /** Symbol revealed around the subject ("❤️" ×3 around the octopus). */
    val revealSymbol: String? = null,
    val revealCount: Int = 0,
)

@Serializable
data class Source(val title: String, val url: String? = null, val publisher: String? = null)

@Serializable
data class Safety(val adultHelp: AdultHelpLevel = AdultHelpLevel.None, val hazards: List<String> = emptyList())

/** Editorial checks, in workflow order (draft → expert → child language → safety/sensitivity → localization/voice → publish). */
@Serializable
data class EditorialChecks(
    val expertChecked: Boolean = false,
    val childLanguageEdited: Boolean = false,
    val safetyReviewed: Boolean = false,
    /** Languages whose text + voice were reviewed by a native speaker. */
    val localizationReviewed: List<String> = emptyList(),
)

@Serializable
data class Discovery(
    val id: String,
    val category: DiscoveryCategory,
    val status: ContentStatus,
    val contentVersion: Int = 1,
    val volume: Int = 1,
    val interactionType: InteractionType,
    val age4to6: AgeVersion,
    val age7to10: AgeVersion,
    /** Short card title for My Discoveries ("Three Hearts!"). */
    val title: Text,
    val claimType: ClaimType = ClaimType.Established,
    val asOf: LocalDate? = null,
    val reviewAgainBy: LocalDate? = null,
    val sources: List<Source> = emptyList(),
    val expertReviewer: String? = null,
    val reviewedDate: LocalDate? = null,
    val editorial: EditorialChecks = EditorialChecks(),
    val safety: Safety = Safety(),
    val sensitivity: Sensitivity = Sensitivity.None,
    val animationTemplate: AnimationTemplate,
    val illustration: Illustration,
    val seasonalTags: List<String> = emptyList(),
    /** Existing Explore destination key (see DiscoveryLinks). */
    val relatedExploreId: String? = null,
    /** Activity id in Explore → Activities. */
    val relatedActivityId: String? = null,
    val reviewQuestion: ChoicePrompt,
    /** Development fixture, not reviewed production content. */
    val devSample: Boolean = false,
) {
    fun version(age: AgeGroup): AgeVersion = if (age == AgeGroup.Age4to6) age4to6 else age7to10

    /** Expired for new assignment once its re-check date has passed. */
    fun isExpired(today: LocalDate): Boolean = reviewAgainBy != null && today > reviewAgainBy

    /** May this be assigned as a new Daily Discovery today? */
    fun isAssignable(today: LocalDate): Boolean =
        status == ContentStatus.Published &&
            sensitivity != Sensitivity.NeedsReview &&
            interactionType in DiscoveryFeatures.enabledInteractions &&
            !isExpired(today) &&
            (claimType != ClaimType.CountOrRecord || (asOf != null && reviewAgainBy != null))
}

@Serializable
data class DiscoveryLibrary(val volume: Int, val discoveries: List<Discovery>)
