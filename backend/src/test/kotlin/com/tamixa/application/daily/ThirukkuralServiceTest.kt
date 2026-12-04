package com.tamixa.application.daily

import com.tamixa.domain.daily.DailyCategory
import com.tamixa.domain.daily.DailyContentItem
import com.tamixa.domain.daily.DailyItemStatus
import com.tamixa.domain.daily.KuralVerification
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ThirukkuralServiceTest {
    private val start = LocalDate.of(2026, 11, 1)

    /** Simulates publishing the picked kural on consecutive days, as DailyContentService does. */
    private fun publishDays(service: ThirukkuralService, items: InMemoryDailyContent, days: Int): List<Int> = (0 until days).map {
        val pick = service.next()
        items.save(
            DailyContentItem(
                contentDate = start.plusDays(items.items.size.toLong()), category = DailyCategory.THIRUKKURAL, status = DailyItemStatus.PUBLISHED,
                payload = DailyFixtures.payload(DailyCategory.THIRUKKURAL), fingerprint = "en:thirukkural ${pick.kural.number}|ta:",
                thirukkuralNumber = pick.kural.number, kuralCycle = pick.cycle, verificationStatus = "SOURCE_TEXT_VERIFIED", generatedBy = "test",
            ),
        )
        pick.kural.number
    }

    @Test
    fun `walks the kurals in order starting from 1`() {
        val items = InMemoryDailyContent()
        val service = ThirukkuralService(InMemoryKurals(1..10), items)
        assertEquals(listOf(1, 2, 3, 4, 5), publishDays(service, items, 5))
    }

    @Test
    fun `never repeats a kural until every verified one has been shown, then starts a new cycle`() {
        val items = InMemoryDailyContent()
        val service = ThirukkuralService(InMemoryKurals(1..10), items)
        val shown = publishDays(service, items, 12)
        assertEquals((1..10).toList(), shown.take(10))
        assertEquals(10, shown.take(10).toSet().size)
        assertEquals(listOf(1, 2), shown.drop(10))
        assertEquals(2, items.items.last().kuralCycle)
    }

    @Test
    fun `skips kurals waiting for review and shows them later in the same cycle once verified`() {
        val items = InMemoryDailyContent()
        val kurals = InMemoryKurals(1..6, unverified = setOf(2))
        val service = ThirukkuralService(kurals, items)
        assertEquals(listOf(1, 3, 4), publishDays(service, items, 3))
        service.verify(2, "A", "admin@test")
        // Continues forward first (5, 6), then the newly verified 2 before any repeat.
        val rest = (0 until 3).map { publishDays(service, items, 1).single() }
        assertEquals(listOf(5, 6, 2), rest)
        assertEquals(1, items.items.mapNotNull { it.kuralCycle }.toSet().single())
    }

    @Test
    fun `admin verification copies one of the two source texts`() {
        val kurals = InMemoryKurals(1..3, unverified = setOf(3))
        val service = ThirukkuralService(kurals, InMemoryDailyContent())
        val v = service.verify(3, "B", "admin@test")
        assertEquals(KuralVerification.VERIFIED, v.verificationStatus)
        assertEquals(v.sourceBLine1, v.line1)
        assertEquals(v.sourceBLine2, v.line2)
        assertThrows(IllegalArgumentException::class.java) { service.verify(3, "C", "admin@test") }
    }

    @Test
    fun `an unverified kural can never be picked, even by an admin`() {
        val service = ThirukkuralService(InMemoryKurals(1..3, unverified = setOf(2)), InMemoryDailyContent())
        assertThrows(KuralNotAvailableException::class.java) { service.pick(2) }
        assertEquals(3, service.pick(3).kural.number)
    }

    @Test
    fun `revision mode allows repeats but only of verified kurals`() {
        val items = InMemoryDailyContent()
        val service = ThirukkuralService(InMemoryKurals(1..3, unverified = setOf(3)), items, revisionMode = true)
        repeat(20) { assertTrue(service.next().kural.number in 1..2) }
    }
}
