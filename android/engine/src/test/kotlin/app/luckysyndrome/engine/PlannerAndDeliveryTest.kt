package app.luckysyndrome.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class PlannerAndDeliveryTest {
    private val settings = ScheduleSettings()
    private val date = LocalDate.of(2026, 12, 9)

    @Test
    fun `default plan is 6 money + 1 story + 1 blessing inside the window with 45 minute gaps`() {
        repeat(500) { seed ->
            val slots = DailyPlanner.plan(date, settings, seed.toLong())
            assertEquals(6, slots.count { it.type == SlotType.MONEY })
            assertEquals(1, slots.count { it.type == SlotType.STORY })
            assertEquals(1, slots.count { it.type == SlotType.BLESSING })
            assertWithinWindowAndSpaced(slots, settings, date)
            slots.forEach { assertTrue(!settings.isQuiet(it.scheduledAt)) }
        }
    }

    @Test
    fun `same seed replays the same plan and different seeds differ`() {
        val a = DailyPlanner.plan(date, settings, 42)
        assertEquals(a, DailyPlanner.plan(date, settings, 42))
        assertTrue(a != DailyPlanner.plan(date, settings, 43))
    }

    @Test
    fun `gap and quiet hours win over frequency`() {
        val narrow = settings.copy(windowStart = LocalTime.of(9, 0), windowEnd = LocalTime.of(11, 0), moneyPerDay = 10)
        val slots = DailyPlanner.plan(date, narrow, 1)
        // 120 minutes / 45 → at most 3 slots; story and blessing are kept first.
        assertEquals(3, slots.size)
        assertEquals(setOf(SlotType.STORY, SlotType.BLESSING, SlotType.MONEY), slots.map { it.type }.toSet())
        assertWithinWindowAndSpaced(slots, narrow, date)
    }

    @Test
    fun `re-planning the rest of today never schedules in the past`() {
        val now = ZonedDateTime.of(date, LocalTime.of(15, 10, 30), settings.zone).toInstant()
        val slots = DailyPlanner.plan(date, settings, 9, counts = mapOf(SlotType.MONEY to 4), notBefore = now)
        assertEquals(4, slots.size)
        slots.forEach { assertTrue(!it.scheduledAt.isBefore(now)) }
        assertTrue(DailyPlanner.plan(date, settings, 9, notBefore = ZonedDateTime.of(date, LocalTime.of(22, 0), settings.zone).toInstant()).isEmpty())
    }

    @Test
    fun `plans stay inside the local window across a DST change`() {
        val ny = settings.copy(zone = ZoneId.of("America/New_York"), windowStart = LocalTime.of(1, 0), windowEnd = LocalTime.of(12, 0))
        val dstDay = LocalDate.of(2026, 3, 8) // 02:00 → 03:00 in New York
        repeat(200) { seed ->
            val slots = DailyPlanner.plan(dstDay, ny, seed.toLong())
            assertWithinWindowAndSpaced(slots, ny, dstDay)
        }
    }

    @Test
    fun `quiet hours wrap midnight`() {
        fun at(h: Int, m: Int) = ZonedDateTime.of(date, LocalTime.of(h, m), settings.zone).toInstant()
        assertTrue(settings.isQuiet(at(23, 0)))
        assertTrue(settings.isQuiet(at(7, 59)))
        assertTrue(!settings.isQuiet(at(8, 0)))
        assertTrue(!settings.isQuiet(at(21, 59)))
        assertEquals(ZonedDateTime.of(date.plusDays(1), LocalTime.of(8, 0), settings.zone).toInstant(), settings.nextNonQuiet(at(23, 0)))
        assertEquals(at(8, 0), settings.nextNonQuiet(at(3, 0)))
    }

    @Test
    fun `delivery posts one fresh item, summarises catch-up and holds in quiet hours`() {
        val noon = ZonedDateTime.of(date, LocalTime.NOON, settings.zone).toInstant()
        val fresh = PendingDelivery("a", noon.minus(Duration.ofMinutes(5)))
        val stale = PendingDelivery("b", noon.minus(Duration.ofHours(3)))
        assertEquals(DeliveryDecision.Individual(fresh), DeliveryPolicy.decide(listOf(fresh), noon, settings))
        assertEquals(DeliveryDecision.Summary(listOf(stale)), DeliveryPolicy.decide(listOf(stale), noon, settings))
        assertEquals(DeliveryDecision.Summary(listOf(stale, fresh)), DeliveryPolicy.decide(listOf(fresh, stale), noon, settings))
        val night = ZonedDateTime.of(date, LocalTime.of(23, 30), settings.zone).toInstant()
        assertTrue(DeliveryPolicy.decide(listOf(fresh), night, settings) is DeliveryDecision.Hold)
        assertEquals(DeliveryDecision.Nothing, DeliveryPolicy.decide(emptyList(), noon, settings))
    }

    @Test
    fun `horizon plans ahead and caps catch-up at 30 days`() {
        val today = date
        val first = Horizon.datesToPlan(today, null, today)
        assertEquals(today, first.first())
        assertEquals(today.plusDays(7), first.last())
        val afterLongBreak = Horizon.datesToPlan(today, today.minusDays(90), today.minusDays(120))
        assertEquals(today.minusDays(30), afterLongBreak.first())
        assertTrue(Horizon.datesToPlan(today, today.plusDays(7), today).isEmpty())
    }

    private fun assertWithinWindowAndSpaced(slots: List<SlotSpec>, s: ScheduleSettings, day: LocalDate) {
        val (start, end) = s.windowBounds(day)
        slots.forEach { assertTrue("${it.scheduledAt} outside window", !it.scheduledAt.isBefore(start) && !it.scheduledAt.isAfter(end)) }
        slots.zipWithNext().forEach { (a, b) ->
            assertTrue(Duration.between(a.scheduledAt, b.scheduledAt).toMinutes() >= s.minGapMinutes)
        }
        assertEquals(slots.sortedBy(SlotSpec::scheduledAt), slots)
        slots.forEach { assertEquals(day, s.logicalDate(it.scheduledAt)) }
    }
}
