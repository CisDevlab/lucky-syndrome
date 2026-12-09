package app.luckysyndrome.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.random.Random

/**
 * Acceptance: "สุ่มอย่างน้อย 10,000 occurrences ด้วย seed คงที่แล้ว once key ไม่ซ้ำ; cooldown และ prerequisites ถูกต้อง;
 * คลังหมดมี fallback". Mirrors the app's materialisation loop without a database.
 */
class SelectionSimulationTest {
    private val catalog = TestContent.catalog
    private val selector = EventSelector(catalog)
    private val settings = ScheduleSettings(moneyPerDay = 10)

    private data class Occ(val template: EventTemplate, val at: Instant, val date: LocalDate, val slot: SlotType)

    private fun simulate(profileSeed: Long, minOccurrences: Int): List<Occ> {
        val occurrences = mutableListOf<Occ>()
        val seen = mutableSetOf<String>()
        val last = mutableMapOf<String, Instant>()
        val lastCategory = mutableMapOf<Category, Instant>()
        var date = LocalDate.of(2026, 12, 9)
        while (occurrences.size < minOccurrences) {
            val usedToday = mutableSetOf<String>()
            DailyPlanner.plan(date, settings, Seeds.forPlan(profileSeed, date, 0)).forEachIndexed { i, slot ->
                val history = SelectionHistory(
                    seenOnceKeys = seen,
                    lastOccurredAt = last,
                    lastCategoryAt = lastCategory,
                    recent = occurrences.takeLast(3).reversed().map { RecentPick(it.template.id, it.template.category, it.template.patronId) },
                    templatesUsedOnDate = usedToday,
                )
                val random = Random(Seeds.forSlot(profileSeed, "$date:0:$i"))
                val template = selector.select(slot.type, slot.scheduledAt, history, random) ?: return@forEachIndexed
                if (template.repeatPolicy == RepeatPolicy.ONCE) assertTrue("once key reused: ${template.uniqueKey}", seen.add(template.uniqueKey))
                last[template.id] = slot.scheduledAt
                lastCategory[template.category] = slot.scheduledAt
                usedToday += template.id
                occurrences += Occ(template, slot.scheduledAt, date, slot.type)
            }
            date = date.plusDays(1)
        }
        return occurrences
    }

    @Test
    fun `ten thousand occurrences honour once, cooldown, prerequisites and daily story`() {
        val occ = simulate(profileSeed = 777, minOccurrences = 10_000)
        assertTrue(occ.size >= 10_000)

        // once: every once uniqueKey appears at most one time
        val onceKeys = occ.filter { it.template.repeatPolicy == RepeatPolicy.ONCE }.map { it.template.uniqueKey }
        assertEquals(onceKeys.size, onceKeys.toSet().size)
        // ...and the long run exhausts all 77 once events.
        assertEquals(catalog.events.count { it.repeatPolicy == RepeatPolicy.ONCE && it.id != DailyGift.TEMPLATE_ID }, onceKeys.size)

        // cooldown: consecutive uses of a template are at least cooldownDays apart
        occ.filter { it.template.repeatPolicy == RepeatPolicy.COOLDOWN }.groupBy { it.template.id }.forEach { (id, uses) ->
            uses.zipWithNext().forEach { (a, b) ->
                assertTrue("$id cooldown broken", Duration.between(a.at, b.at) >= Duration.ofDays(a.template.cooldownDays.toLong()))
            }
        }

        // no template twice in one day; daily gift template never drawn by slots
        occ.groupBy { it.date }.forEach { (date, day) ->
            assertEquals("duplicate template on $date", day.size, day.map { it.template.id }.toSet().size)
        }
        assertFalse(occ.any { it.template.id == DailyGift.TEMPLATE_ID })

        // prerequisites: MET-001 only after INH-001 + 24h
        val inh = occ.single { it.template.id == "INH-001" }
        val met = occ.single { it.template.id == "MET-001" }
        assertTrue(Duration.between(inh.at, met.at) >= Duration.ofHours(24))

        // inheritance category cooldown of 7 days
        occ.filter { it.template.category == Category.INHERITANCE }.zipWithNext().forEach { (a, b) ->
            assertTrue(Duration.between(a.at, b.at) >= Duration.ofDays(7))
        }

        // every planned day has exactly one story occurrence, also after the once pool is exhausted
        occ.groupBy { it.date }.values.forEach { day -> assertEquals(1, day.count { it.slot == SlotType.STORY }) }
    }

    @Test
    fun `selection replays identically from the same seed`() {
        val a = simulate(profileSeed = 31, minOccurrences = 500).map { it.template.id }
        val b = simulate(profileSeed = 31, minOccurrences = 500).map { it.template.id }
        assertEquals(a, b)
    }

    @Test
    fun `rarity weights are normalised over the eligible pool`() {
        val now = Instant.parse("2026-12-09T05:00:00Z")
        val counts = mutableMapOf<Rarity, Int>()
        val random = Random(5)
        repeat(20_000) {
            val t = selector.select(SlotType.MONEY, now, SelectionHistory(), random)
            assertNotNull(t)
            counts.merge(t!!.rarity, 1, Int::plus)
        }
        val present = catalog.pool(SlotType.MONEY).map { it.rarity }.toSet()
        val total = present.sumOf { it.weight }.toDouble()
        present.forEach { r ->
            val expected = r.weight / total
            val actual = (counts[r] ?: 0) / 20_000.0
            assertTrue("$r expected $expected got $actual", kotlin.math.abs(expected - actual) < 0.02)
        }
    }

    @Test
    fun `money and blessing slots are skipped, not reset, when nothing is eligible`() {
        val now = Instant.parse("2026-12-09T05:00:00Z")
        val everything = SelectionHistory(templatesUsedOnDate = catalog.events.map { it.id }.toSet())
        assertEquals(null, selector.select(SlotType.MONEY, now, everything, Random(1)))
        assertEquals(null, selector.select(SlotType.BLESSING, now, everything, Random(1)))
        assertEquals(Fallbacks.DAILY_MESSAGE, selector.select(SlotType.STORY, now, everything, Random(1)))
    }
}
