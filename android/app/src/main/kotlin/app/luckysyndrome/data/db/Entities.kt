package app.luckysyndrome.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Data model from docs/development-plan.md. All instants are UTC epoch millis; logical dates are ISO
 * strings in the plan's zone. Money is satang (Long). Enum-like columns store engine enum names.
 */

const val LOCAL_PROFILE = "local"

@Entity(
    tableName = "daily_plan",
    indices = [Index(value = ["profileId", "logicalDate"], unique = true)],
)
data class DailyPlanEntity(
    @PrimaryKey val planId: String,
    val profileId: String,
    val logicalDate: String,
    val zoneId: String,
    val scheduleRevision: Int,
    val createdAtUtc: Long,
)

object SlotState {
    const val PLANNED = "PLANNED"
    const val MATERIALIZED = "MATERIALIZED"
    /** Nothing eligible (pool exhausted) or older than the catch-up horizon. Never back-filled. */
    const val SKIPPED = "SKIPPED"
}

@Entity(
    tableName = "planned_slot",
    indices = [
        Index(value = ["planId", "ordinal"], unique = true),
        Index(value = ["state", "scheduledAtUtc"]),
    ],
)
data class PlannedSlotEntity(
    @PrimaryKey val slotId: String,
    val planId: String,
    val logicalDate: String,
    val ordinal: Int,
    val type: String,
    val scheduledAtUtc: Long,
    val state: String,
    val occurrenceId: String?,
)

object OccurrenceSource {
    const val SLOT = "SLOT"
    const val DAILY_GIFT = "DAILY_GIFT"
}

/** Immutable snapshot of a delivered event: content updates never rewrite history. */
@Entity(
    tableName = "event_occurrence",
    indices = [
        Index(value = ["slotId"], unique = true),
        Index(value = ["plannedAtUtc"]),
        Index(value = ["templateId"]),
        Index(value = ["logicalDate"]),
    ],
)
data class OccurrenceEntity(
    @PrimaryKey val occurrenceId: String,
    val profileId: String,
    val slotId: String?,
    val source: String,
    val logicalDate: String,
    val templateId: String,
    val uniqueKey: String,
    val contentVersion: Int,
    val category: String,
    val patronId: String,
    val rarity: String,
    val title: String,
    val body: String,
    val rewardType: String,
    val rewardLabel: String,
    val amountMinor: Long,
    val notificationTitle: String,
    val notificationBody: String,
    val sender: String?,
    val plannedAtUtc: Long,
    val occurredAtUtc: Long,
    val readAtUtc: Long?,
)

@Entity(tableName = "seen_once", primaryKeys = ["profileId", "uniqueKey"])
data class SeenOnceEntity(
    val profileId: String,
    val uniqueKey: String,
    val occurrenceId: String,
    val seenAtUtc: Long,
)

@Entity(
    tableName = "reward_ledger",
    indices = [Index(value = ["occurrenceId", "rewardIndex"], unique = true)],
)
data class LedgerEntryEntity(
    @PrimaryKey(autoGenerate = true) val entryId: Long = 0,
    val occurrenceId: String,
    val rewardIndex: Int,
    val assetType: String,
    val label: String,
    /** Satang for currency rows; null for assets. */
    val amountMinor: Long?,
    val quantity: Long,
    val createdAtUtc: Long,
)

/** refresh-expiry-no-magnitude-stack: one row per buff template; receiving it again only moves the expiry. */
@Entity(tableName = "active_buff")
data class ActiveBuffEntity(
    @PrimaryKey val templateId: String,
    val occurrenceId: String,
    val label: String,
    val patronId: String,
    val startsAtUtc: Long,
    val expiresAtUtc: Long,
    val stackPolicy: String,
)

object OutboxState {
    const val PENDING = "PENDING"
    const val POSTED = "POSTED"
    const val SUMMARIZED = "SUMMARIZED"
    /** The user turned this kind of news off; the reward stays in the log. */
    const val SUPPRESSED = "SUPPRESSED"
}

@Entity(tableName = "notification_outbox", indices = [Index(value = ["state"])])
data class OutboxEntity(
    @PrimaryKey val occurrenceId: String,
    val notificationId: Int,
    val channel: String,
    val plannedAtUtc: Long,
    val state: String,
    val attemptCount: Int,
    val deliveredAtUtc: Long?,
)

@Entity(tableName = "daily_claim", primaryKeys = ["profileId", "logicalDate"])
data class DailyClaimEntity(
    val profileId: String,
    val logicalDate: String,
    val occurrenceId: String,
    val claimedAtUtc: Long,
)
