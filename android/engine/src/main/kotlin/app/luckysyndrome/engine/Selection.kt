package app.luckysyndrome.engine

import java.time.Duration
import java.time.Instant
import kotlin.random.Random

/** One previously materialised occurrence, newest first in [SelectionHistory.recent]. */
data class RecentPick(val templateId: String, val category: Category, val patronId: String)

/** The slice of persisted history the selector needs. Built from the database before each pick. */
data class SelectionHistory(
    val seenOnceKeys: Set<String> = emptySet(),
    /** templateId → latest occurredAt. */
    val lastOccurredAt: Map<String, Instant> = emptyMap(),
    /** category → latest occurredAt. */
    val lastCategoryAt: Map<Category, Instant> = emptyMap(),
    val recent: List<RecentPick> = emptyList(),
    /** Templates already used on the slot's logical date (no template twice in one day). */
    val templatesUsedOnDate: Set<String> = emptySet(),
)

data class SelectionRules(
    /** "อารมณ์ชีวิตเปลี่ยน" must not become spam: one inheritance per 7 days. */
    val categoryCooldownDays: Map<Category, Int> = mapOf(Category.INHERITANCE to 7),
    /** Soft diversity: avoid the patrons of the last N picks when alternatives exist. */
    val recentPatronWindow: Int = 2,
)

class EventSelector(
    private val catalog: Catalog,
    private val rules: SelectionRules = SelectionRules(),
) {
    fun isEligible(template: EventTemplate, now: Instant, history: SelectionHistory): Boolean {
        if (template.repeatPolicy == RepeatPolicy.ONCE && template.uniqueKey in history.seenOnceKeys) return false
        if (template.id in history.templatesUsedOnDate) return false
        history.lastOccurredAt[template.id]?.let { last ->
            if (now.isBefore(last.plus(Duration.ofDays(template.cooldownDays.toLong())))) return false
        }
        rules.categoryCooldownDays[template.category]?.let { days ->
            val last = history.lastCategoryAt[template.category]
            if (last != null && now.isBefore(last.plus(Duration.ofDays(days.toLong())))) return false
        }
        if (template.prerequisiteEventIds.isNotEmpty()) {
            val times = template.prerequisiteEventIds.map { history.lastOccurredAt[it] ?: return false }
            val delay = Duration.ofHours((template.followUpDelayHours ?: 0).toLong())
            if (now.isBefore(times.max().plus(delay))) return false
        }
        return true
    }

    fun eligible(type: SlotType, now: Instant, history: SelectionHistory): List<EventTemplate> =
        catalog.pool(type).filter { isEligible(it, now, history) }

    /**
     * Picks a template for a slot. Returns `null` when a money/blessing slot has nothing eligible
     * (the slot is skipped rather than resetting history). Story slots fall back to [Fallbacks.DAILY_MESSAGE]
     * so a day always has its story when it is materialised.
     */
    fun select(type: SlotType, now: Instant, history: SelectionHistory, random: Random): EventTemplate? {
        val candidates = eligible(type, now, history)
        if (candidates.isEmpty()) return if (type == SlotType.STORY) Fallbacks.DAILY_MESSAGE else null

        // Story arcs: a follow-up whose prerequisites matured takes the story slot first.
        if (type == SlotType.STORY) {
            val followUps = candidates.filter { it.prerequisiteEventIds.isNotEmpty() }
            if (followUps.isNotEmpty()) return followUps.sortedBy { it.id }.random(random)
        }

        var pool = candidates
        val recentPatrons = history.recent.take(rules.recentPatronWindow).map { it.patronId }.toSet()
        pool.filterNot { it.patronId in recentPatrons }.takeIf { it.isNotEmpty() }?.let { pool = it }
        if (type == SlotType.STORY) {
            val lastStoryCategory = history.recent.firstOrNull { it.category in Catalog.STORY_CATEGORIES }?.category
            pool.filterNot { it.category == lastStoryCategory }.takeIf { it.isNotEmpty() }?.let { pool = it }
        }
        return pickByRarity(pool.sortedBy { it.id }, random)
    }

    private fun pickByRarity(pool: List<EventTemplate>, random: Random): EventTemplate {
        val tiers = pool.groupBy { it.rarity }.toSortedMap()
        val total = tiers.keys.sumOf { it.weight }
        var roll = random.nextInt(total)
        for ((rarity, templates) in tiers) {
            if (roll < rarity.weight) return templates.random(random)
            roll -= rarity.weight
        }
        error("unreachable: weights exhausted")
    }
}

object Fallbacks {
    /** Recurring message used when every story template is on cooldown or already seen. */
    val DAILY_MESSAGE = EventTemplate(
        id = "FALLBACK-MESSAGE",
        title = "สารจากสวรรค์ประจำวัน",
        body = "วันนี้คลังเรื่องราวกำลังเตรียมบทใหม่ เหล่าเทพจึงฝากสารอวยพรถึงผู้ครองโชคระดับ 777 " +
            "ขอให้ใจสงบ งานลื่นไหล และมีเรื่องดีเล็กๆ รอคุณตลอดวัน สารนี้เป็นเรื่องแต่งในโลกจำลอง",
        category = Category.MESSAGE,
        patronId = "jade-emperor",
        rarity = Rarity.COMMON,
        reward = RewardSpec(type = RewardType.STORY, label = "สารอวยพรประจำวัน"),
        uniqueKey = "fallback.daily-message",
        repeatPolicy = RepeatPolicy.COOLDOWN,
        cooldownDays = 1,
        notification = NotificationCopy(
            title = "Lucky Syndrome · สารจากสวรรค์ประจำวัน",
            body = "เหล่าเทพฝากคำอวยพรไว้ให้คุณ",
        ),
    )
}
