package com.tamixa.village

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LivingVillageJourneyTest {
    @Test
    fun proposedJourneyIsConnectedAndHasThreeAuthoredActivitySlots() {
        assertEquals(emptyList(), LivingVillageDefinitionValidator.validate(proposedLivingVillageDefinition))
    }

    @Test
    fun sessionMovesOnlyAlongAuthoredLinksAndCanExploreBackwards() {
        val session = LivingVillageSession(proposedLivingVillageDefinition)
        assertFalse(session.moveTo(VillagePlace.BRIDGE))
        assertTrue(session.moveTo(VillagePlace.POTTERY))
        assertTrue(session.moveTo(VillagePlace.VILLAGE))
        assertEquals(VillagePlace.VILLAGE, session.snapshot().currentPlace)
    }

    @Test
    fun interactionsAreLimitedToCurrentPlaceAndReturnTypedCuratedActions() {
        val session = LivingVillageSession(proposedLivingVillageDefinition)
        assertNull(session.interact("interaction.pottery.01"))
        assertTrue(session.moveTo(VillagePlace.POTTERY))
        assertEquals(
            VillageInteractionResponse.LearningActivity("activity.02"),
            session.interact("interaction.pottery.01"),
        )
        assertNull(session.interact("unknown.interaction"))
    }

    @Test
    fun completionRequiresAnIntroducedActivityAndResetClearsEphemeralProgress() {
        val session = LivingVillageSession(proposedLivingVillageDefinition)
        assertFalse(session.completeActivity("activity.01"))
        assertIs<VillageInteractionResponse.LearningActivity>(session.interact("interaction.village.01"))
        assertTrue(session.completeActivity("activity.01"))
        assertTrue(session.moveTo(VillagePlace.POTTERY))
        session.interact("interaction.pottery.01")

        session.reset()

        assertEquals(
            VillageJourneySnapshot(VillagePlace.VILLAGE, emptySet(), emptySet()),
            session.snapshot(),
        )
    }

    @Test
    fun invalidDefinitionsReportBrokenRouteAndDuplicateInteractions() {
        val invalid = proposedLivingVillageDefinition.copy(
            links = listOf(VillageRouteLink(VillagePlace.VILLAGE, VillagePlace.POTTERY)),
            interactions = proposedLivingVillageDefinition.interactions +
                proposedLivingVillageDefinition.interactions.first(),
        )
        val errors = LivingVillageDefinitionValidator.validate(invalid)
        assertTrue(errors.any { it.contains("unreachable") })
        assertTrue(errors.any { it.contains("duplicate interaction id") })
    }
}
