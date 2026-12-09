package app.luckysyndrome.engine

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Content contract for `content/events.json` and `content/patrons.json`.
 * Field names mirror the JSON produced by `content/build-catalog.py`; see content/README.md.
 */
@Serializable
data class EventTemplate(
    val id: String,
    val title: String,
    val body: String,
    val category: Category,
    val patronId: String,
    val rarity: Rarity,
    val reward: RewardSpec,
    val uniqueKey: String,
    val repeatPolicy: RepeatPolicy,
    val cooldownDays: Int,
    val notification: NotificationCopy,
    val followUpIds: List<String> = emptyList(),
    val prerequisiteEventIds: List<String> = emptyList(),
    /** Delay after every prerequisite occurred before this follow-up becomes eligible. */
    val followUpDelayHours: Int? = null,
)

@Serializable
enum class Category(val thai: String) {
    @SerialName("money") MONEY("เงินเข้า"),
    @SerialName("gift") GIFT("ของขวัญ"),
    @SerialName("buff") BUFF("พรสถานะ"),
    @SerialName("collection") COLLECTION("ของสะสม"),
    @SerialName("everyday") EVERYDAY("โชคเล็กๆ"),
    @SerialName("property") PROPERTY("อสังหา"),
    @SerialName("stock") STOCK("หุ้นสมมติ"),
    @SerialName("meeting") MEETING("พบปะ"),
    @SerialName("protection") PROTECTION("คุ้มครอง"),
    @SerialName("inheritance") INHERITANCE("มรดก"),
    /** Synthetic category used only by engine fallbacks; never present in the catalog. */
    @SerialName("message") MESSAGE("สารจากสวรรค์"),
}

/** Weights are the production proposal from docs/product-spec.md and are normalised after filtering. */
@Serializable
enum class Rarity(val weight: Int, val thai: String) {
    @SerialName("common") COMMON(40, "ธรรมดา"),
    @SerialName("uncommon") UNCOMMON(25, "ไม่ธรรมดา"),
    @SerialName("rare") RARE(20, "หายาก"),
    @SerialName("epic") EPIC(12, "มหากาพย์"),
    @SerialName("legendary") LEGENDARY(3, "ตำนาน"),
    ;

    val isCeremonial: Boolean get() = this == EPIC || this == LEGENDARY
}

@Serializable
enum class RepeatPolicy {
    @SerialName("once") ONCE,
    @SerialName("cooldown") COOLDOWN,
}

@Serializable
enum class RewardType(val thai: String) {
    @SerialName("currency") CURRENCY("เงินจำลอง"),
    @SerialName("bundle") BUNDLE("ชุดมรดก"),
    @SerialName("property") PROPERTY("อสังหาจำลอง"),
    @SerialName("fictional-stock") FICTIONAL_STOCK("หุ้นสมมติ"),
    @SerialName("item") ITEM("ของขวัญ"),
    @SerialName("status") STATUS("พรสถานะ"),
    @SerialName("story") STORY("บทเรื่องราว"),
    @SerialName("memory") MEMORY("ความทรงจำ"),
    @SerialName("collectible") COLLECTIBLE("ของสะสม"),
    @SerialName("cosmetic") COSMETIC("ของตกแต่ง"),
}

@Serializable
data class RewardSpec(
    val type: RewardType,
    val label: String? = null,
    /** Whole units of [unit]. Currency amounts are whole simulated baht in content version 1. */
    val amount: Long? = null,
    val unit: String? = null,
    val items: List<RewardItem> = emptyList(),
    val durationHours: Int? = null,
    val stackPolicy: String? = null,
    val changesBaseLuck: Boolean? = null,
)

@Serializable
data class RewardItem(
    val type: RewardType,
    val label: String,
    val quantity: Long = 1,
)

@Serializable
data class NotificationCopy(
    val title: String,
    val body: String,
)

@Serializable
data class Patron(
    val id: String,
    val name: String,
    val epithet: String,
    val domain: String,
    val symbol: String,
    val color: String,
    val fictionNote: String,
    val chineseName: String? = null,
    val canonicalName: String? = null,
    val alsoKnownAs: String? = null,
    val aliases: List<String> = emptyList(),
    val aliasNote: String? = null,
    val sources: List<String> = emptyList(),
    val identityStatus: String? = null,
)

/** The three kinds of daily good news the planner schedules. */
enum class SlotType(val thai: String) {
    MONEY("เงินเข้า"),
    STORY("เรื่องเล่า"),
    BLESSING("พร"),
}
