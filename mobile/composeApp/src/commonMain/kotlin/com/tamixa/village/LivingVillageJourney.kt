package com.tamixa.village

/** Fixed locations for the proposed age 6–8 slice; authored copy and art assets are supplied separately. */
enum class VillagePlace {
    VILLAGE,
    POTTERY,
    BRIDGE,
    RIVERBANK,
}

/** Typed, curated response keys. No network, free text, or executable content is part of an interaction. */
sealed interface VillageInteractionResponse {
    data class NarrationCue(val cueId: String) : VillageInteractionResponse
    data class LearningActivity(val activityId: String) : VillageInteractionResponse
}

data class VillageInteraction(
    val id: String,
    val place: VillagePlace,
    val response: VillageInteractionResponse,
)

data class VillageRouteLink(val first: VillagePlace, val second: VillagePlace)

/** Content-free route/interaction manifest; localization, reviewed story text, and licensed art live in content assets. */
data class LivingVillageDefinition(
    val start: VillagePlace,
    val finish: VillagePlace,
    val links: List<VillageRouteLink>,
    val interactions: List<VillageInteraction>,
    val requiredLearningActivityCount: Int = 3,
)

data class VillageJourneySnapshot(
    val currentPlace: VillagePlace,
    val visitedInteractionIds: Set<String>,
    val completedActivityIds: Set<String>,
)

/** Small fictional/offline manifest used to exercise the authored journey without child profile data. */
val proposedLivingVillageDefinition = LivingVillageDefinition(
    start = VillagePlace.VILLAGE,
    finish = VillagePlace.RIVERBANK,
    links = listOf(
        VillageRouteLink(VillagePlace.VILLAGE, VillagePlace.POTTERY),
        VillageRouteLink(VillagePlace.POTTERY, VillagePlace.BRIDGE),
        VillageRouteLink(VillagePlace.BRIDGE, VillagePlace.RIVERBANK),
    ),
    interactions = listOf(
        VillageInteraction(
            id = "interaction.village.01",
            place = VillagePlace.VILLAGE,
            response = VillageInteractionResponse.LearningActivity("activity.01"),
        ),
        VillageInteraction(
            id = "interaction.pottery.01",
            place = VillagePlace.POTTERY,
            response = VillageInteractionResponse.LearningActivity("activity.02"),
        ),
        VillageInteraction(
            id = "interaction.riverbank.01",
            place = VillagePlace.RIVERBANK,
            response = VillageInteractionResponse.LearningActivity("activity.03"),
        ),
    ),
)

object LivingVillageDefinitionValidator {
    fun validate(definition: LivingVillageDefinition): List<String> = buildList {
        if (definition.requiredLearningActivityCount < 0) {
            add("requiredLearningActivityCount cannot be negative")
        }
        val duplicateIds = definition.interactions.groupBy { it.id }.filterValues { it.size > 1 }.keys
        duplicateIds.forEach { add("duplicate interaction id: $it") }
        definition.interactions.forEach { interaction ->
            if (interaction.id.isBlank()) add("interaction id cannot be blank")
            when (val response = interaction.response) {
                is VillageInteractionResponse.NarrationCue ->
                    if (response.cueId.isBlank()) add("interaction ${interaction.id} has a blank narration cue")
                is VillageInteractionResponse.LearningActivity ->
                    if (response.activityId.isBlank()) add("interaction ${interaction.id} has a blank activity id")
            }
        }
        definition.links.forEach { link ->
            if (link.first == link.second) add("route link cannot connect a place to itself")
        }
        val activityIds = definition.interactions.mapNotNull {
            (it.response as? VillageInteractionResponse.LearningActivity)?.activityId
        }.toSet()
        if (activityIds.size != definition.requiredLearningActivityCount) {
            add("expected ${definition.requiredLearningActivityCount} unique learning activities, found ${activityIds.size}")
        }
        if (definition.finish !in reachableFrom(definition.start, definition.links)) {
            add("finish ${definition.finish} is unreachable from ${definition.start}")
        }
    }

    private fun reachableFrom(start: VillagePlace, links: List<VillageRouteLink>): Set<VillagePlace> {
        val reached = mutableSetOf(start)
        val pending = ArrayDeque<VillagePlace>().apply { add(start) }
        while (pending.isNotEmpty()) {
            val place = pending.removeFirst()
            links.forEach { link ->
                val neighbor = when (place) {
                    link.first -> link.second
                    link.second -> link.first
                    else -> null
                }
                if (neighbor != null && reached.add(neighbor)) pending.add(neighbor)
            }
        }
        return reached
    }
}

/** Ephemeral session state. It is never persisted or associated with an account/profile. */
class LivingVillageSession(private val definition: LivingVillageDefinition) {
    private val visitedInteractionIds = mutableSetOf<String>()
    private val completedActivityIds = mutableSetOf<String>()
    private var currentPlace = definition.start

    fun snapshot() = VillageJourneySnapshot(
        currentPlace = currentPlace,
        visitedInteractionIds = visitedInteractionIds.toSet(),
        completedActivityIds = completedActivityIds.toSet(),
    )

    /** Travel only along authored neighboring links. Returns false for blocked or non-adjacent destinations. */
    fun moveTo(destination: VillagePlace): Boolean {
        val isLinked = definition.links.any { link ->
            (link.first == currentPlace && link.second == destination) ||
                (link.second == currentPlace && link.first == destination)
        }
        if (!isLinked) return false
        currentPlace = destination
        return true
    }

    /** Respond only to a known object in the current place; unknown/out-of-place ids have no effect. */
    fun interact(interactionId: String): VillageInteractionResponse? {
        val interaction = definition.interactions.firstOrNull {
            it.id == interactionId && it.place == currentPlace
        } ?: return null
        visitedInteractionIds += interaction.id
        return interaction.response
    }

    /** Completion is accepted only after the corresponding authored interaction was visited. */
    fun completeActivity(activityId: String): Boolean {
        val wasIntroduced = definition.interactions.any { interaction ->
            interaction.id in visitedInteractionIds &&
                (interaction.response as? VillageInteractionResponse.LearningActivity)?.activityId == activityId
        }
        if (!wasIntroduced) return false
        completedActivityIds += activityId
        return true
    }

    fun reset() {
        currentPlace = definition.start
        visitedInteractionIds.clear()
        completedActivityIds.clear()
    }
}
