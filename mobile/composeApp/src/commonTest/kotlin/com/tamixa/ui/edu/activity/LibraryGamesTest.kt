package com.tamixa.ui.edu.activity

import com.tamixa.ui.edu.StoryActivity
import com.tamixa.ui.edu.StoryActivityType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LibraryGamesTest {

    private val records = listOf(
        CatalogueRecord("b1", "Exploring Our Solar System", "K. Meena", "SCI-523-014", "Science S3", keywords = listOf("planets", "space", "சூரிய குடும்பம்"), correct = true),
        CatalogueRecord("b2", "The World of Plants", "R. Devi", "SCI-580-221", "Science S2", keywords = listOf("plants")),
        CatalogueRecord("b3", "Space Adventures", "S. Kumar", "FIC-823-077", "Fiction F2", keywords = listOf("space", "adventure")),
    )

    @Test
    fun catalogueSearchMatchesTitleKeywordsAndTamil() {
        assertEquals(listOf("b1"), searchCatalogue(records, "Solar System").map { it.id })
        assertEquals(listOf("b1"), searchCatalogue(records, "planets").map { it.id })
        assertEquals(listOf("b1", "b3"), searchCatalogue(records, "SPACE").map { it.id })
        assertEquals(listOf("b1"), searchCatalogue(records, "சூரிய").map { it.id })
        assertEquals(listOf("b1"), searchCatalogue(records, "sci-523").map { it.id })
        assertTrue(searchCatalogue(records, "cooking").isEmpty())
        assertTrue(searchCatalogue(records, " a ").isEmpty(), "one-letter words don't search")
    }

    @Test
    fun calendarKnowsAugust2026() {
        assertEquals(31, daysInMonth(2026, 8))
        assertEquals(28, daysInMonth(2026, 2))
        assertEquals(29, daysInMonth(2028, 2))
        // 1 August 2026 is a Saturday: six blank cells in a Sunday-first week.
        assertEquals(6, leadingBlanks(2026, 8))
        assertTrue(CalendarDateConfig(year = 2026, month = 8, markedDay = 5, answerDay = 19).problems().isEmpty())
        assertFalse(CalendarDateConfig(year = 2026, month = 2, answerDay = 30).problems().isEmpty())
    }

    @Test
    fun configsRejectWhatTheGameCannotPlay() {
        assertTrue(CatalogueSearchConfig(records = records).problems().isEmpty())
        assertFalse(CatalogueSearchConfig(records = records.map { it.copy(correct = false) }).problems().isEmpty())
        val zones = listOf(FloorZone("s3", "Science S3", x = 0.1f, y = 0.1f, w = 0.2f, h = 0.2f), FloorZone("f2", "Fiction F2", x = 0.5f, y = 0.1f, w = 0.2f, h = 0.2f))
        assertTrue(FloorPlanConfig(zones = zones, answerId = "s3").problems().isEmpty())
        assertFalse(FloorPlanConfig(zones = zones, answerId = "nope").problems().isEmpty())
    }

    @Test
    fun registryPlaysTheNewTypesFromStoryJson() {
        val config = Json.parseToJsonElement(
            """{"year":2026,"month":8,"markedDay":5,"answerDay":19,"monthLabel":"ஆகஸ்ட் 2026"}""",
        ) as JsonObject
        val activity = StoryActivity(type = StoryActivityType.CALENDAR_DATE, config = config)
        assertTrue(ActivityRegistry.isPlayable(activity))
        assertTrue(StoryActivityType.CATALOGUE_SEARCH in ActivityRegistry.types)
        assertTrue(StoryActivityType.FLOOR_PLAN in ActivityRegistry.types)
    }
}
