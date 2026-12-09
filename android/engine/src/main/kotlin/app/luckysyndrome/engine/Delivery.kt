package app.luckysyndrome.engine

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

data class PendingDelivery(val occurrenceId: String, val plannedAt: Instant)

sealed interface DeliveryDecision {
    data object Nothing : DeliveryDecision
    /** Respect quiet hours: keep everything queued until [until]. */
    data class Hold(val until: Instant) : DeliveryDecision
    /** Exactly one fresh item: a normal heads-up notification. */
    data class Individual(val item: PendingDelivery) : DeliveryDecision
    /** Late or several items: one summary notification, details stay in the log. */
    data class Summary(val items: List<PendingDelivery>) : DeliveryDecision
}

/**
 * Catch-up must never spray heads-up notifications. Rewards are already in the ledger when this runs;
 * delivery is a side effect and may happen more than once (stable notification ids replace the old one).
 */
object DeliveryPolicy {
    val FRESHNESS: Duration = Duration.ofMinutes(30)

    fun decide(pending: List<PendingDelivery>, now: Instant, settings: ScheduleSettings): DeliveryDecision {
        if (pending.isEmpty()) return DeliveryDecision.Nothing
        if (settings.isQuiet(now)) return DeliveryDecision.Hold(settings.nextNonQuiet(now))
        val single = pending.singleOrNull()
        if (single != null && !now.isAfter(single.plannedAt.plus(FRESHNESS))) return DeliveryDecision.Individual(single)
        return DeliveryDecision.Summary(pending.sortedBy { it.plannedAt })
    }
}

/** How far back and ahead the planner works. */
object Horizon {
    /** Days of plans kept ahead of today so the scheduler always knows the next slot. */
    const val LOOKAHEAD_DAYS = 7L
    /** Missed days older than this are shown as an unsimulated gap, never back-filled. */
    const val CATCH_UP_DAYS = 30L

    /** Dates that should have a plan, given the most recently planned date (if any). */
    fun datesToPlan(today: LocalDate, lastPlanned: LocalDate?, firstDay: LocalDate): List<LocalDate> {
        val earliest = maxOf(firstDay, today.minusDays(CATCH_UP_DAYS))
        val from = if (lastPlanned == null) earliest else maxOf(earliest, lastPlanned.plusDays(1))
        val to = today.plusDays(LOOKAHEAD_DAYS)
        return generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toList()
    }
}
