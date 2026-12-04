package com.tamixa.application.daily

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.port.TamilProverbRepositoryPort
import com.tamixa.domain.daily.ProverbStatus
import com.tamixa.domain.daily.TamilProverb
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant

class ProverbNotAvailableException(message: String) : RuntimeException(message)

data class ScreeningResult(val screened: Int, val approved: Int, val excluded: Int)

/**
 * Proverb of the Day comes only from the sourced Tamil proverb list (Tamil Wikiquote, CC BY-SA 4.0).
 *
 * The list mixes well-known proverbs with obscure regional sayings and some that are unsuitable for children, so
 * candidates are screened in batches by the Daily Discovery model: a proverb is APPROVED only when it is widely known
 * and its meaning is suitable and useful for children; otherwise it is EXCLUDED with the reason. The daily pipeline uses
 * an approved proverb that was never published (no repeats). Admins can approve or exclude any proverb. The model only
 * judges and explains — it never writes or changes a proverb.
 */
@Service
class ProverbService(
    private val proverbs: TamilProverbRepositoryPort,
    private val models: DailyModelProvider,
    private val objectMapper: ObjectMapper,
    @Value("\${app.daily-content.proverb-pool-size:20}") private val poolSize: Int = 20,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun find(id: Long): TamilProverb? = proverbs.findById(id)

    /** An approved proverb never published before; tops the pool up first when it runs low. */
    fun next(): TamilProverb {
        if (proverbs.countUnused(ProverbStatus.APPROVED) < poolSize) topUp()
        return proverbs.randomUnused(ProverbStatus.APPROVED, 1).firstOrNull()
            ?: throw ProverbNotAvailableException("No approved proverb is available")
    }

    /** Screens candidate batches until [poolSize] approved, unused proverbs are ready (bounded per call). */
    @Synchronized
    fun topUp(maxBatches: Int = 4): ScreeningResult {
        var total = ScreeningResult(0, 0, 0)
        repeat(maxBatches) {
            if (proverbs.countUnused(ProverbStatus.APPROVED) >= poolSize) return total
            val batch = proverbs.randomUnused(ProverbStatus.CANDIDATE, BATCH)
            if (batch.isEmpty()) return total
            val r = screen(batch)
            total = ScreeningResult(total.screened + r.screened, total.approved + r.approved, total.excluded + r.excluded)
        }
        return total
    }

    /** One screening call for up to [BATCH] candidates; proverbs the model does not answer for stay candidates. */
    fun screen(batch: List<TamilProverb>): ScreeningResult {
        val model = models.active()
        val list = batch.mapIndexed { i, p -> "${i + 1}. ${p.text}${p.note?.let { n -> "  [$n]" } ?: ""}" }.joinToString("\n")
        val raw = try {
            model.complete(SCREEN_SYSTEM, list, 4000, json = true)
        } catch (e: Exception) {
            log.warn("Proverb screening failed: {}", e.message)
            return ScreeningResult(0, 0, 0)
        }
        val results = try {
            objectMapper.readTree(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).path("results")
        } catch (e: Exception) {
            log.warn("Proverb screening returned unreadable JSON: {}", e.message?.take(120))
            return ScreeningResult(0, 0, 0)
        }
        var approved = 0
        var excluded = 0
        val now = Instant.now()
        results.forEach { r ->
            val p = batch.getOrNull(r.path("i").asInt(0) - 1) ?: return@forEach
            if (p.status != ProverbStatus.CANDIDATE) return@forEach
            val keep = r.path("keep").asBoolean(false)
            val reason = listOf(r.path("meaning").asText(""), r.path("reason").asText("")).filter { it.isNotBlank() }.joinToString(" — ").take(360)
            proverbs.save(
                p.copy(
                    status = if (keep) ProverbStatus.APPROVED else ProverbStatus.EXCLUDED,
                    statusReason = "screened by ${model.name}: $reason",
                    screenedBy = model.name,
                    screenedAt = now,
                ),
            )
            if (keep) approved++ else excluded++
        }
        log.info("Proverbs screened model={} batch={} approved={} excluded={}", model.name, batch.size, approved, excluded)
        return ScreeningResult(approved + excluded, approved, excluded)
    }

    /** The explanation step judged a proverb unsuitable after all: never use it. */
    fun exclude(id: Long, reason: String, by: String) {
        val p = proverbs.findById(id) ?: return
        proverbs.save(p.copy(status = ProverbStatus.EXCLUDED, statusReason = reason.take(380), screenedBy = by, screenedAt = Instant.now()))
    }

    /** Admin override. */
    fun setStatus(id: Long, status: ProverbStatus, reason: String?, admin: String): TamilProverb {
        val p = proverbs.findById(id) ?: throw ProverbNotAvailableException("Proverb not found")
        return proverbs.save(p.copy(status = status, statusReason = reason?.take(380) ?: "set by admin", screenedBy = admin, screenedAt = Instant.now()))
    }

    fun list(status: ProverbStatus, page: Int, size: Int) = proverbs.findByStatus(status, page, size)

    fun counts() = ProverbStatus.entries.associateWith { proverbs.countByStatus(it) }

    fun unusedApproved() = proverbs.countUnused(ProverbStatus.APPROVED)

    companion object {
        const val BATCH = 40

        val SCREEN_SYSTEM = """
            You are an experienced Tamil teacher choosing proverbs (பழமொழி) for a children's app (ages 4-15).
            You get a numbered list of traditional Tamil proverbs. For EACH one decide "keep":
            First work out what the proverb really means as Tamil speakers use it (not a guess from one word).
            keep = true only if ALL are true:
            - it is a traditional proverb (not a modern quotation or a line of a poem) that is widely known and still used by
              Tamil families today (not an obscure regional or archaic saying);
            - its meaning is clear and gives a positive or useful lesson for a child;
            - it contains nothing about caste, community, religion, gender roles, marriage, body shape, disability,
              violence, death, alcohol or adult themes, and does not insult or mock anyone.
            Be strict: when unsure, keep = false.
            Reply with ONLY this JSON object:
            {"results": [{"i": 1, "meaning": "its real meaning in one short English sentence", "keep": true, "reason": "short reason"}, ...]}
            — one entry per proverb.
        """.trimIndent()
    }
}
