package com.tamixa.application.daily

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.LocalTime
import java.util.concurrent.Executors

/**
 * Keeps the daily packages ready.
 *
 * Hourly (app timezone): completes today's package if anything is missing (e.g. a category that failed validation is
 * retried, within the per-day run limit) and, from [prepareFromHour] onwards, prepares tomorrow's package so it is
 * published at local midnight without waiting. Every call is idempotent. ShedLock makes sure only one instance
 * generates at a time. On startup, today's package is ensured once in the background so a fresh deployment has content.
 * Disable with app.daily-content.enabled=false.
 */
@Component
class DailyContentScheduler(
    private val service: DailyContentService,
    @Value("\${app.daily-content.enabled:true}") private val enabled: Boolean = true,
    @Value("\${app.daily-content.prepare-from-hour:20}") private val prepareFromHour: Int = 20,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val startupExecutor = Executors.newSingleThreadExecutor { r -> Thread(r, "daily-content-startup").apply { isDaemon = true } }

    @Scheduled(cron = "\${app.daily-content.cron:0 5 * * * *}", zone = "\${app.daily-content.timezone:Asia/Kolkata}")
    @SchedulerLock(name = "DailyContentScheduler.keepPackagesReady", lockAtMostFor = "PT50M", lockAtLeastFor = "PT1M")
    fun keepPackagesReady() {
        if (!enabled) return
        val today = service.today()
        run { service.ensurePackage(today, TRIGGER_SCHEDULE) }
        if (LocalTime.now(service.zone).hour >= prepareFromHour) run { service.ensurePackage(today.plusDays(1), TRIGGER_SCHEDULE) }
    }

    @EventListener(ApplicationReadyEvent::class)
    fun onStartup() {
        if (!enabled) return
        startupExecutor.execute { run { service.ensurePackage(service.today(), TRIGGER_STARTUP) } }
    }

    private inline fun run(block: () -> EnsureResult) {
        try {
            val r = block()
            if (r.failed.isNotEmpty()) log.warn("Daily content still missing date={} categories={} (admin can regenerate)", r.date, r.failed)
        } catch (e: Exception) {
            log.error("Daily content scheduling failed: {}", e.message, e)
        }
    }

    companion object {
        const val TRIGGER_SCHEDULE = "schedule"
        const val TRIGGER_STARTUP = "startup"
    }
}
