package app.luckysyndrome.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class TemplateTime(val templateId: String, val at: Long)
data class CategoryTime(val category: String, val at: Long)
data class RecentRow(val templateId: String, val category: String, val patronId: String)
data class AssetRow(val assetType: String, val label: String, val quantity: Long, val occurrenceId: String, val createdAtUtc: Long)
data class PatronCount(val patronId: String, val count: Int)

@Dao
interface FortuneDao {
    // --- plans & slots -------------------------------------------------------------------------
    @Query("SELECT MAX(logicalDate) FROM daily_plan WHERE profileId = :profileId")
    suspend fun lastPlannedDate(profileId: String = LOCAL_PROFILE): String?

    @Query("SELECT * FROM daily_plan WHERE profileId = :profileId AND logicalDate = :date")
    suspend fun plan(date: String, profileId: String = LOCAL_PROFILE): DailyPlanEntity?

    @Query("SELECT * FROM daily_plan WHERE profileId = :profileId AND logicalDate >= :fromDate ORDER BY logicalDate")
    suspend fun plansFrom(fromDate: String, profileId: String = LOCAL_PROFILE): List<DailyPlanEntity>

    /** ABORT on conflict: a second planner for the same day must fail the transaction, not duplicate it. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlan(plan: DailyPlanEntity)

    @Upsert
    suspend fun upsertPlan(plan: DailyPlanEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSlots(slots: List<PlannedSlotEntity>)

    @Query("SELECT * FROM planned_slot WHERE slotId = :slotId")
    suspend fun slot(slotId: String): PlannedSlotEntity?

    @Query("SELECT * FROM planned_slot WHERE planId = :planId ORDER BY scheduledAtUtc")
    suspend fun slotsForPlan(planId: String): List<PlannedSlotEntity>

    @Query("SELECT * FROM planned_slot WHERE state = 'PLANNED' AND scheduledAtUtc <= :now ORDER BY scheduledAtUtc, ordinal")
    suspend fun dueSlots(now: Long): List<PlannedSlotEntity>

    @Query("SELECT * FROM planned_slot WHERE state = 'PLANNED' AND scheduledAtUtc > :now ORDER BY scheduledAtUtc LIMIT 1")
    suspend fun nextPlannedSlot(now: Long): PlannedSlotEntity?

    @Query("SELECT * FROM planned_slot WHERE state = 'PLANNED' AND scheduledAtUtc > :now ORDER BY scheduledAtUtc LIMIT 1")
    fun observeNextPlannedSlot(now: Long): Flow<PlannedSlotEntity?>

    @Query("UPDATE planned_slot SET state = :state, occurrenceId = :occurrenceId WHERE slotId = :slotId AND state = 'PLANNED'")
    suspend fun closeSlot(slotId: String, state: String, occurrenceId: String?): Int

    @Query("UPDATE planned_slot SET scheduledAtUtc = :at WHERE slotId = :slotId AND state = 'PLANNED'")
    suspend fun reschedule(slotId: String, at: Long): Int

    @Query("DELETE FROM planned_slot WHERE planId = :planId AND state = 'PLANNED' AND scheduledAtUtc > :after")
    suspend fun deleteFuturePlannedSlots(planId: String, after: Long): Int

    @Query("SELECT COALESCE(MAX(ordinal), -1) FROM planned_slot WHERE planId = :planId")
    suspend fun maxOrdinal(planId: String): Int

    // --- selection history ---------------------------------------------------------------------
    @Query("SELECT uniqueKey FROM seen_once WHERE profileId = :profileId")
    suspend fun seenOnceKeys(profileId: String = LOCAL_PROFILE): List<String>

    @Query("SELECT templateId, MAX(plannedAtUtc) AS at FROM event_occurrence GROUP BY templateId")
    suspend fun lastByTemplate(): List<TemplateTime>

    @Query("SELECT category, MAX(plannedAtUtc) AS at FROM event_occurrence GROUP BY category")
    suspend fun lastByCategory(): List<CategoryTime>

    @Query("SELECT templateId, category, patronId FROM event_occurrence WHERE source = 'SLOT' ORDER BY plannedAtUtc DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<RecentRow>

    @Query("SELECT templateId FROM event_occurrence WHERE logicalDate = :date")
    suspend fun templatesOnDate(date: String): List<String>

    // --- materialisation (always called inside one transaction) --------------------------------
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOccurrence(occurrence: OccurrenceEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSeenOnce(seen: SeenOnceEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLedger(entries: List<LedgerEntryEntity>)

    @Query("SELECT * FROM active_buff WHERE templateId = :templateId")
    suspend fun buff(templateId: String): ActiveBuffEntity?

    @Upsert
    suspend fun upsertBuff(buff: ActiveBuffEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOutbox(entry: OutboxEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDailyClaim(claim: DailyClaimEntity)

    @Query("SELECT * FROM daily_claim WHERE profileId = :profileId AND logicalDate = :date")
    suspend fun dailyClaim(date: String, profileId: String = LOCAL_PROFILE): DailyClaimEntity?

    @Query("SELECT * FROM daily_claim WHERE profileId = :profileId AND logicalDate = :date")
    fun observeDailyClaim(date: String, profileId: String = LOCAL_PROFILE): Flow<DailyClaimEntity?>

    // --- outbox --------------------------------------------------------------------------------
    @Query("SELECT * FROM notification_outbox WHERE state = 'PENDING' ORDER BY plannedAtUtc")
    suspend fun pendingOutbox(): List<OutboxEntity>

    @Query("UPDATE notification_outbox SET state = :state, attemptCount = attemptCount + 1, deliveredAtUtc = :at WHERE occurrenceId IN (:ids)")
    suspend fun markOutbox(ids: List<String>, state: String, at: Long)

    // --- reads for UI --------------------------------------------------------------------------
    @Query("SELECT * FROM event_occurrence WHERE occurrenceId = :id")
    suspend fun occurrence(id: String): OccurrenceEntity?

    @Query("SELECT * FROM event_occurrence WHERE occurrenceId = :id")
    fun observeOccurrence(id: String): Flow<OccurrenceEntity?>

    @Query("SELECT * FROM event_occurrence WHERE occurredAtUtc <= :now ORDER BY plannedAtUtc DESC, occurrenceId LIMIT :limit")
    fun observeRecent(limit: Int, now: Long = Long.MAX_VALUE): Flow<List<OccurrenceEntity>>

    @Query("SELECT * FROM event_occurrence ORDER BY plannedAtUtc DESC, occurrenceId")
    fun observeAll(): Flow<List<OccurrenceEntity>>

    @Query("SELECT * FROM reward_ledger WHERE occurrenceId = :occurrenceId ORDER BY rewardIndex")
    suspend fun ledgerFor(occurrenceId: String): List<LedgerEntryEntity>

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM reward_ledger WHERE assetType = 'CURRENCY'")
    fun observeBalanceMinor(): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM reward_ledger WHERE assetType = 'CURRENCY'")
    suspend fun balanceMinor(): Long

    @Query(
        "SELECT COALESCE(SUM(l.amountMinor), 0) FROM reward_ledger l JOIN event_occurrence o ON o.occurrenceId = l.occurrenceId " +
            "WHERE l.assetType = 'CURRENCY' AND o.logicalDate = :date",
    )
    fun observeIncomeOn(date: String): Flow<Long>

    @Query("SELECT assetType, label, quantity, occurrenceId, createdAtUtc FROM reward_ledger WHERE assetType != 'CURRENCY' AND assetType != 'STATUS' ORDER BY createdAtUtc DESC, rewardIndex")
    fun observeAssets(): Flow<List<AssetRow>>

    @Query("SELECT * FROM active_buff WHERE expiresAtUtc > :now ORDER BY expiresAtUtc")
    fun observeActiveBuffs(now: Long): Flow<List<ActiveBuffEntity>>

    @Query("SELECT patronId, COUNT(*) AS count FROM event_occurrence GROUP BY patronId")
    fun observePatronCounts(): Flow<List<PatronCount>>

    @Query("UPDATE event_occurrence SET readAtUtc = :at WHERE occurrenceId = :id AND readAtUtc IS NULL")
    suspend fun markRead(id: String, at: Long)

    @Query("SELECT COUNT(*) FROM event_occurrence WHERE readAtUtc IS NULL")
    fun observeUnreadCount(): Flow<Int>
}
