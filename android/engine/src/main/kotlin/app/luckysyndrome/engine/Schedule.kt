package app.luckysyndrome.engine

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

/**
 * User-controlled rhythm. Instants are UTC; [zone] defines the logical day and the local window.
 * Defaults follow docs/product-spec.md: 6 money + 1 story + 1 blessing, 08:00–21:30, quiet 22:00–08:00.
 */
data class ScheduleSettings(
    val zone: ZoneId = DEFAULT_ZONE,
    val windowStart: LocalTime = LocalTime.of(8, 0),
    val windowEnd: LocalTime = LocalTime.of(21, 30),
    val quietStart: LocalTime = LocalTime.of(22, 0),
    val quietEnd: LocalTime = LocalTime.of(8, 0),
    val moneyPerDay: Int = 6,
    val moneyEnabled: Boolean = true,
    val storyEnabled: Boolean = true,
    val blessingEnabled: Boolean = true,
    val minGapMinutes: Int = 45,
) {
    init {
        require(windowStart < windowEnd) { "window must start before it ends within one day" }
        require(moneyPerDay in 0..MAX_MONEY_PER_DAY) { "moneyPerDay must be 0..$MAX_MONEY_PER_DAY" }
        require(minGapMinutes > 0) { "minGapMinutes must be positive" }
    }

    fun logicalDate(instant: Instant): LocalDate = instant.atZone(zone).toLocalDate()

    fun isQuiet(instant: Instant): Boolean {
        val t = instant.atZone(zone).toLocalTime()
        return if (quietStart > quietEnd) t >= quietStart || t < quietEnd else t >= quietStart && t < quietEnd
    }

    /** The next instant (≥ [instant]) outside quiet hours. */
    fun nextNonQuiet(instant: Instant): Instant {
        if (!isQuiet(instant)) return instant
        val local = instant.atZone(zone)
        var candidate = ZonedDateTime.of(local.toLocalDate(), quietEnd, zone)
        if (!candidate.toInstant().isAfter(instant)) candidate = candidate.plusDays(1)
        return candidate.toInstant()
    }

    fun windowBounds(date: LocalDate): Pair<Instant, Instant> =
        ZonedDateTime.of(date, windowStart, zone).toInstant() to ZonedDateTime.of(date, windowEnd, zone).toInstant()

    /** Slot counts requested by the user, before the gap/quiet constraints trim them. */
    fun requestedCounts(): Map<SlotType, Int> = buildMap {
        put(SlotType.MONEY, if (moneyEnabled) moneyPerDay else 0)
        put(SlotType.STORY, if (storyEnabled) 1 else 0)
        put(SlotType.BLESSING, if (blessingEnabled) 1 else 0)
    }

    companion object {
        val DEFAULT_ZONE: ZoneId = ZoneId.of("Asia/Bangkok")
        const val MAX_MONEY_PER_DAY = 10
        val MONEY_CHOICES = listOf(3, 6, 10)
    }
}

data class SlotSpec(val type: SlotType, val scheduledAt: Instant)

object DailyPlanner {
    /** Trim order when the window cannot fit every request: money goes first, the story slot last. */
    private val keepPriority = listOf(SlotType.STORY, SlotType.BLESSING, SlotType.MONEY)

    /**
     * Places [counts] slots inside the local window of [date] with at least `minGapMinutes` between them.
     * Pure function of its inputs: the same seed always yields the same plan.
     *
     * @param notBefore earliest allowed instant (used when re-planning the remainder of today).
     */
    fun plan(
        date: LocalDate,
        settings: ScheduleSettings,
        seed: Long,
        counts: Map<SlotType, Int> = settings.requestedCounts(),
        notBefore: Instant? = null,
    ): List<SlotSpec> {
        val (windowStart, windowEnd) = settings.windowBounds(date)
        val start = if (notBefore != null && notBefore.isAfter(windowStart)) ceilToMinute(notBefore) else windowStart
        if (!start.isBefore(windowEnd)) return emptyList()

        val totalMinutes = Duration.between(start, windowEnd).toMinutes()
        val gap = settings.minGapMinutes.toLong()
        val capacity = (totalMinutes / gap + 1).toInt()

        val requested = keepPriority.flatMap { type -> List(counts[type]?.coerceAtLeast(0) ?: 0) { type } }
        val kept = requested.take(capacity)
        if (kept.isEmpty()) return emptyList()

        val random = Random(seed)
        val types = kept.shuffled(random)
        val slack = totalMinutes - (types.size - 1) * gap
        val offsets = List(types.size) { random.nextLong(0, slack + 1) }.sorted()
        return types.mapIndexed { i, type ->
            SlotSpec(type, start.plusSeconds((offsets[i] + i * gap) * 60))
        }
    }

    private fun ceilToMinute(instant: Instant): Instant {
        val floored = Instant.ofEpochSecond(instant.epochSecond - Math.floorMod(instant.epochSecond, 60L))
        return if (floored == instant) floored else floored.plusSeconds(60)
    }
}

/** Deterministic seed derivation (SplitMix64 finaliser) so plans and picks replay from a stored profile seed. */
object Seeds {
    fun mix(vararg parts: Long): Long {
        var h = 0x9E3779B97F4A7C15uL.toLong()
        for (p in parts) h = splitMix(h xor p)
        return h
    }

    fun forPlan(profileSeed: Long, date: LocalDate, revision: Int): Long =
        mix(profileSeed, date.toEpochDay(), revision.toLong(), 0x504C414EL)

    fun forSlot(profileSeed: Long, slotId: String): Long =
        mix(profileSeed, stableHash(slotId), 0x534C4F54L)

    /** FNV-1a 64-bit over UTF-8; stable across processes and platforms. */
    fun stableHash(text: String): Long {
        var hash = -0x340d631b7bdddcdbL
        for (b in text.encodeToByteArray()) {
            hash = hash xor (b.toLong() and 0xff)
            hash *= 0x100000001b3L
        }
        return hash
    }

    private fun splitMix(x: Long): Long {
        var z = x + -0x61c8864680b583ebL
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }
}
