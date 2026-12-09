package app.luckysyndrome.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CatalogAndMoneyTest {
    private val catalog = TestContent.catalog

    @Test
    fun `bundled catalog satisfies the content contract`() {
        assertEquals(emptyList<String>(), catalog.validate())
        assertEquals(137, catalog.events.size)
        assertEquals(10, catalog.patrons.size)
    }

    @Test
    fun `slot pools are partitioned and the daily gift is reserved`() {
        val money = catalog.pool(SlotType.MONEY)
        val story = catalog.pool(SlotType.STORY)
        val blessing = catalog.pool(SlotType.BLESSING)
        assertFalse(money.any { it.id == DailyGift.TEMPLATE_ID })
        assertEquals(15, money.size)
        assertEquals(28, blessing.size)
        assertEquals(93, story.size)
        assertTrue((money + story + blessing).map { it.id }.toSet().size == money.size + story.size + blessing.size)
    }

    @Test
    fun `currency converts to satang once with checked arithmetic`() {
        assertEquals(120_000_000L, Money.toMinor(1_200_000, Money.CATALOG_UNIT))
        assertFailsWith { Money.toMinor(Long.MAX_VALUE / 10, Money.CATALOG_UNIT) }
        assertFailsWith { Money.toMinor(2_000_000_000, Money.CATALOG_UNIT) }
        assertFailsWith { Money.toMinor(0, Money.CATALOG_UNIT) }
        assertFailsWith { Money.toMinor(10, "บาท") }
        assertFailsWith { Money.add(Long.MAX_VALUE, 1) }
    }

    @Test
    fun `money formats with grouping and optional satang`() {
        assertEquals("12,000,000", Money.format(1_200_000_000))
        assertEquals("0", Money.format(0))
        assertEquals("1,000.05", Money.format(100_005))
        assertEquals("-88,888", Money.format(-8_888_800))
    }

    @Test
    fun `rendering resolves the fictional sender everywhere and keeps push copy clean`() {
        val template = catalog.event("MNY-001")!!
        val rendered = EventRenderer.render(template, Random(7))
        assertNotNull(rendered.sender)
        val sender = rendered.sender!!
        assertTrue(Regex("XX\\d{4}").matches(sender))
        listOf(rendered.body, rendered.notificationBody, rendered.rewardLabel).forEach {
            assertFalse(it.contains("{sender}"))
            assertTrue(it.contains(sender))
        }
        assertEquals(120_000_000L, rendered.amountMinor)

        catalog.events.forEach { e ->
            val r = EventRenderer.render(e, Random(1))
            NotificationText.FORBIDDEN.forEach { word ->
                assertFalse("${e.id} push contains $word", (r.notificationTitle + r.notificationBody).contains(word))
            }
        }
    }

    @Test
    fun `inheritance bundle becomes one ledger line per asset`() {
        val rendered = EventRenderer.render(catalog.event("INH-001")!!, Random(1))
        assertEquals(listOf(0, 1, 2), rendered.lines.map { it.index })
        assertEquals(777L, rendered.lines.single { it.type == RewardType.FICTIONAL_STOCK }.quantity)
        assertEquals(0L, rendered.amountMinor)
    }

    @Test
    fun `status rewards produce a buff grant`() {
        val rendered = EventRenderer.render(catalog.event("BUF-003")!!, Random(1))
        assertEquals(4L, rendered.buff!!.duration.toHours())
        assertEquals("refresh-expiry-no-magnitude-stack", rendered.buff!!.stackPolicy)
    }

    @Test
    fun `sanitize strips simulation wording from push copy`() {
        assertEquals("รับ 12,000,000 บาท", NotificationText.sanitize("รับ 12,000,000 บาทจำลอง • เหตุการณ์จำลอง"))
    }

    private fun assertFailsWith(block: () -> Unit) {
        val failed = runCatching(block).isFailure
        assertTrue("expected failure", failed)
    }
}
