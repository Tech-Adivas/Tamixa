package com.tamixa.application.daily

import com.tamixa.application.port.DailyContentRepositoryPort
import com.tamixa.application.port.ThirukkuralRepositoryPort
import com.tamixa.domain.daily.KuralVerification
import com.tamixa.domain.daily.Thirukkural
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant

class KuralNotAvailableException(message: String) : RuntimeException(message)

data class KuralPick(val kural: Thirukkural, val cycle: Int)

/**
 * Picks the Thirukkural of the day.
 *
 * Default (sequential) mode: one kural per day through all 1,330, continuing after the last published one, never
 * repeating a kural within a cycle. Only verified couplets are shown; a kural still waiting for admin review is skipped
 * and picked up later in the same cycle once it is verified. A new cycle starts only when every verified kural has been
 * shown. Revision mode (app.daily-content.kural-revision-mode=true) deliberately allows repeats: it picks a random
 * verified kural.
 */
@Service
class ThirukkuralService(
    private val kurals: ThirukkuralRepositoryPort,
    private val items: DailyContentRepositoryPort,
    @Value("\${app.daily-content.kural-revision-mode:false}") private val revisionMode: Boolean = false,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun next(): KuralPick {
        val verified = kurals.verifiedNumbers()
        if (verified.isEmpty()) throw KuralNotAvailableException("No verified Thirukkural is available")
        var cycle = items.kuralCurrentCycle()
        if (revisionMode) {
            val n = verified.random()
            return KuralPick(kural(n), cycle)
        }
        var remaining = verified - items.publishedKuralNumbers(cycle)
        if (remaining.isEmpty()) {
            cycle += 1
            remaining = verified
            log.info("Thirukkural cycle complete; starting cycle {}", cycle)
        }
        val last = items.lastPublishedKuralNumber() ?: 0
        val n = remaining.filter { it > last }.minOrNull() ?: remaining.min()
        return KuralPick(kural(n), cycle)
    }

    /** An admin-chosen kural (must be verified). */
    fun pick(number: Int): KuralPick {
        val k = kural(number)
        return KuralPick(k, items.kuralCurrentCycle())
    }

    private fun kural(number: Int): Thirukkural {
        val k = kurals.findByNumber(number) ?: throw KuralNotAvailableException("Kural $number does not exist")
        if (!k.verified) throw KuralNotAvailableException("Kural $number is waiting for text verification")
        return k
    }

    fun find(number: Int): Thirukkural? = kurals.findByNumber(number)

    fun needingReview(page: Int, size: Int) = kurals.findByStatus(KuralVerification.NEEDS_REVIEW, page, size)

    fun counts() = mapOf(
        KuralVerification.VERIFIED to kurals.countByStatus(KuralVerification.VERIFIED),
        KuralVerification.NEEDS_REVIEW to kurals.countByStatus(KuralVerification.NEEDS_REVIEW),
    )

    /**
     * Admin resolves a disagreement by choosing one of the two source versions. The text is copied from that source —
     * it is never typed in — so the published couplet is always one of the imported authentic versions.
     */
    fun verify(number: Int, source: String, admin: String): Thirukkural {
        val k = kurals.findByNumber(number) ?: throw KuralNotAvailableException("Kural $number does not exist")
        val (l1, l2) = when (source.uppercase()) {
            "A" -> k.sourceALine1 to k.sourceALine2
            "B" -> k.sourceBLine1 to k.sourceBLine2
            else -> throw IllegalArgumentException("source must be A or B")
        }
        val saved = kurals.save(
            k.copy(
                line1 = l1, line2 = l2, verificationStatus = KuralVerification.VERIFIED,
                verificationNote = "Admin chose source ${source.uppercase()} (${k.verificationNote ?: "sources differed"})",
                verifiedBy = admin, verifiedAt = Instant.now(),
            ),
        )
        log.info("Thirukkural verified number={} source={}", number, source.uppercase())
        return saved
    }
}
