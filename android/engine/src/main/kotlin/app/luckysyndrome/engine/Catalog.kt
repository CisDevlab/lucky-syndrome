package app.luckysyndrome.engine

import kotlinx.serialization.json.Json

/** Immutable, validated content bundle. Build with [Catalog.parse]. */
class Catalog(
    val events: List<EventTemplate>,
    val patrons: List<Patron>,
    /** Bumped whenever bundled content changes in a way snapshots should record. */
    val contentVersion: Int = CONTENT_VERSION,
) {
    private val eventsById: Map<String, EventTemplate> = events.associateBy { it.id }
    private val patronsById: Map<String, Patron> = patrons.associateBy { it.id }

    fun event(id: String): EventTemplate? = eventsById[id]
    fun patron(id: String): Patron? = patronsById[id]

    /** Templates that may fill a slot of [type]; the daily gift template is reserved for the claim card. */
    fun pool(type: SlotType): List<EventTemplate> = when (type) {
        SlotType.MONEY -> events.filter { it.category == Category.MONEY && it.id != DailyGift.TEMPLATE_ID }
        SlotType.BLESSING -> events.filter { it.category == Category.BUFF || it.category == Category.PROTECTION }
        SlotType.STORY -> events.filter { it.category in STORY_CATEGORIES }
    }

    /** Returns human-readable problems; an empty list means the catalog satisfies the content contract. */
    fun validate(): List<String> = buildList {
        val duplicateIds = events.groupBy { it.id }.filterValues { it.size > 1 }.keys
        if (duplicateIds.isNotEmpty()) add("duplicate event ids: $duplicateIds")
        val duplicateKeys = events.groupBy { it.uniqueKey }.filterValues { it.size > 1 }.keys
        if (duplicateKeys.isNotEmpty()) add("duplicate uniqueKeys: $duplicateKeys")
        val duplicatePatrons = patrons.groupBy { it.id }.filterValues { it.size > 1 }.keys
        if (duplicatePatrons.isNotEmpty()) add("duplicate patron ids: $duplicatePatrons")

        for (e in events) {
            if (patronsById[e.patronId] == null) add("${e.id}: unknown patron ${e.patronId}")
            (e.followUpIds + e.prerequisiteEventIds).filter { eventsById[it] == null }
                .forEach { add("${e.id}: unknown linked event $it") }
            when (e.repeatPolicy) {
                RepeatPolicy.ONCE -> if (e.cooldownDays != 0) add("${e.id}: once events must have cooldownDays 0")
                RepeatPolicy.COOLDOWN -> if (e.cooldownDays <= 0) add("${e.id}: cooldown events need cooldownDays > 0")
            }
            if (e.reward.type == RewardType.CURRENCY) {
                val amount = e.reward.amount
                if (amount == null || amount <= 0) add("${e.id}: currency reward needs a positive amount")
                if (e.reward.unit != Money.CATALOG_UNIT) add("${e.id}: unexpected currency unit ${e.reward.unit}")
                runCatching { Money.toMinor(amount ?: 0, e.reward.unit) }
                    .onFailure { add("${e.id}: amount rejected (${it.message})") }
            }
            if (e.reward.type == RewardType.STATUS && (e.reward.durationHours ?: 0) <= 0) {
                add("${e.id}: status reward needs durationHours")
            }
            val pushCopy = e.notification.title + e.notification.body
            if (NotificationText.FORBIDDEN.any { it in pushCopy }) add("${e.id}: push copy contains simulation wording")
        }
        if (event(DailyGift.TEMPLATE_ID)?.reward?.type != RewardType.CURRENCY) {
            add("daily gift template ${DailyGift.TEMPLATE_ID} must be a currency event")
        }
        SlotType.entries.forEach { if (pool(it).isEmpty()) add("empty pool for slot type $it") }
    }

    companion object {
        const val CONTENT_VERSION = 1

        val STORY_CATEGORIES = setOf(
            Category.INHERITANCE, Category.PROPERTY, Category.STOCK, Category.GIFT,
            Category.MEETING, Category.COLLECTION, Category.EVERYDAY,
        )

        private val json = Json { ignoreUnknownKeys = true }

        fun parse(eventsJson: String, patronsJson: String): Catalog = Catalog(
            events = json.decodeFromString(eventsJson),
            patrons = json.decodeFromString(patronsJson),
        )
    }
}

/** The once-per-logical-day gift card on the home screen. */
object DailyGift {
    const val TEMPLATE_ID = "MNY-002"
}
