package app.luckysyndrome.data

import androidx.room.withTransaction
import app.luckysyndrome.data.db.ActiveBuffEntity
import app.luckysyndrome.data.db.DailyClaimEntity
import app.luckysyndrome.data.db.DailyPlanEntity
import app.luckysyndrome.data.db.LOCAL_PROFILE
import app.luckysyndrome.data.db.LedgerEntryEntity
import app.luckysyndrome.data.db.LuckyDatabase
import app.luckysyndrome.data.db.OccurrenceEntity
import app.luckysyndrome.data.db.OccurrenceSource
import app.luckysyndrome.data.db.OutboxEntity
import app.luckysyndrome.data.db.OutboxState
import app.luckysyndrome.data.db.PlannedSlotEntity
import app.luckysyndrome.data.db.SeenOnceEntity
import app.luckysyndrome.data.db.SlotState
import app.luckysyndrome.data.settings.SettingsRepository
import app.luckysyndrome.data.settings.UserSettings
import app.luckysyndrome.engine.Catalog
import app.luckysyndrome.engine.Category
import app.luckysyndrome.engine.DailyGift
import app.luckysyndrome.engine.DailyPlanner
import app.luckysyndrome.engine.EventRenderer
import app.luckysyndrome.engine.EventSelector
import app.luckysyndrome.engine.EventTemplate
import app.luckysyndrome.engine.Horizon
import app.luckysyndrome.engine.RecentPick
import app.luckysyndrome.engine.RepeatPolicy
import app.luckysyndrome.engine.ScheduleSettings
import app.luckysyndrome.engine.Seeds
import app.luckysyndrome.engine.SelectionHistory
import app.luckysyndrome.engine.SlotType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.random.Random

/** Notification channel per slot type; also used by the outbox. */
object Channels {
    const val MONEY = "money"
    const val STORY = "story"
    const val BLESSING = "blessing"
    const val SUMMARY = "summary"

    fun forSlot(type: SlotType) = when (type) {
        SlotType.MONEY -> MONEY
        SlotType.STORY -> STORY
        SlotType.BLESSING -> BLESSING
    }
}

object NotificationIds {
    const val SUMMARY = 777
    const val TEST = 778

    /** Stable per occurrence so a retried post replaces the earlier banner instead of duplicating it. */
    fun forOccurrence(occurrenceId: String): Int = ((Seeds.stableHash(occurrenceId) ushr 33).toInt() and 0x3fff_ffff) + 1_000
}

/**
 * Owns planning and the reward ledger. Every reward is granted inside a single Room transaction:
 * slot still PLANNED → SeenOnce (unique) → occurrence snapshot → ledger/buff → outbox → slot MATERIALIZED.
 * Exactly-once is guaranteed by the ledger's unique keys, not by notification delivery.
 */
class FortuneRepository(
    private val db: LuckyDatabase,
    private val content: ContentRepository,
    private val settings: SettingsRepository,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val dao = db.fortuneDao()
    private val mutex = Mutex()

    data class ReconcileResult(val materialized: Int, val nextSlotAt: Instant?)

    /** Idempotent: plan missing days, then materialise every due slot. Safe to call from anywhere, any time. */
    suspend fun reconcile(): ReconcileResult = mutex.withLock {
        val s = settings.current()
        if (!s.onboarded) return ReconcileResult(0, null)
        val now = clock.instant()
        val catalog = content.catalog()
        ensurePlans(s, now)
        val cutoff = now.minus(Duration.ofDays(Horizon.CATCH_UP_DAYS)).toEpochMilli()
        var materialized = 0
        for (slot in dao.dueSlots(now.toEpochMilli())) {
            if (slot.scheduledAtUtc < cutoff) {
                dao.closeSlot(slot.slotId, SlotState.SKIPPED, null)
                continue
            }
            if (materializeSlot(slot.slotId, s, catalog, now) != null) materialized++
        }
        ReconcileResult(materialized, dao.nextPlannedSlot(now.toEpochMilli())?.let { Instant.ofEpochMilli(it.scheduledAtUtc) })
    }

    /** After frequency/window/zone changes: rebuild only future, unmaterialised slots. */
    suspend fun replanFuture() = mutex.withLock {
        val s = settings.current()
        if (!s.onboarded) return@withLock
        val sched = s.schedule()
        val now = clock.instant()
        val today = sched.logicalDate(now)
        for (plan in dao.plansFrom(today.toString())) {
            db.withTransaction {
                dao.deleteFuturePlannedSlots(plan.planId, now.toEpochMilli())
                val remaining = dao.slotsForPlan(plan.planId)
                val counts = sched.requestedCounts().mapValues { (type, wanted) ->
                    (wanted - remaining.count { it.type == type.name }).coerceAtLeast(0)
                }
                val revision = plan.scheduleRevision + 1
                val afterExisting = remaining.maxOfOrNull { it.scheduledAtUtc }
                    ?.let { Instant.ofEpochMilli(it).plus(Duration.ofMinutes(sched.minGapMinutes.toLong())) }
                val notBefore = listOfNotNull(now, afterExisting).max()
                val date = LocalDate.parse(plan.logicalDate)
                insertSlots(plan, date, sched, s.profileSeed, revision, counts, notBefore, dao.maxOrdinal(plan.planId) + 1)
                dao.upsertPlan(plan.copy(scheduleRevision = revision, zoneId = sched.zone.id))
            }
        }
    }

    /** Once per logical day; a second tap returns the same occurrence and never credits twice. */
    suspend fun claimDailyGift(): String = mutex.withLock {
        val s = settings.current()
        val now = clock.instant()
        val catalog = content.catalog()
        val date = s.schedule().logicalDate(now)
        db.withTransaction {
            dao.dailyClaim(date.toString())?.let { return@withTransaction it.occurrenceId }
            val template = checkNotNull(catalog.event(DailyGift.TEMPLATE_ID))
            val occurrenceId = stableUuid("gift:$date")
            grant(
                occurrenceId = occurrenceId,
                template = template,
                random = Random(Seeds.forSlot(s.profileSeed, "gift:$date")),
                source = OccurrenceSource.DAILY_GIFT,
                slotId = null,
                logicalDate = date,
                plannedAt = now,
                now = now,
                outboxChannel = null,
                contentVersion = catalog.contentVersion,
            )
            dao.insertDailyClaim(DailyClaimEntity(LOCAL_PROFILE, date.toString(), occurrenceId, now.toEpochMilli()))
            occurrenceId
        }
    }

    /** Debug builds only: pull the next planned slot to now so device tests don't wait hours. */
    suspend fun debugPullNextSlotToNow(): Boolean = mutex.withLock {
        val now = clock.instant().toEpochMilli()
        val next = dao.nextPlannedSlot(now) ?: return@withLock false
        dao.reschedule(next.slotId, now) == 1
    }

    suspend fun markRead(occurrenceId: String) = dao.markRead(occurrenceId, clock.instant().toEpochMilli())

    // -------------------------------------------------------------------------------------------

    private suspend fun ensurePlans(s: UserSettings, now: Instant) {
        val sched = s.schedule()
        val today = sched.logicalDate(now)
        val lastPlanned = dao.lastPlannedDate()?.let(LocalDate::parse)
        for (date in Horizon.datesToPlan(today, lastPlanned, s.firstDay ?: today)) {
            // The first plan only gets slots after onboarding, so nobody starts with a back-filled burst.
            val notBefore = if (lastPlanned == null && !date.isAfter(today)) now else null
            db.withTransaction {
                if (dao.plan(date.toString()) != null) return@withTransaction
                val plan = DailyPlanEntity(
                    planId = "$LOCAL_PROFILE:$date",
                    profileId = LOCAL_PROFILE,
                    logicalDate = date.toString(),
                    zoneId = sched.zone.id,
                    scheduleRevision = 0,
                    createdAtUtc = now.toEpochMilli(),
                )
                dao.insertPlan(plan)
                insertSlots(plan, date, sched, s.profileSeed, 0, sched.requestedCounts(), notBefore, 0)
            }
        }
    }

    private suspend fun insertSlots(
        plan: DailyPlanEntity,
        date: LocalDate,
        sched: ScheduleSettings,
        profileSeed: Long,
        revision: Int,
        counts: Map<SlotType, Int>,
        notBefore: Instant?,
        ordinalStart: Int,
    ) {
        val specs = DailyPlanner.plan(date, sched, Seeds.forPlan(profileSeed, date, revision), counts, notBefore)
        dao.insertSlots(
            specs.mapIndexed { i, spec ->
                val ordinal = ordinalStart + i
                PlannedSlotEntity(
                    slotId = "$date:r$revision:$ordinal",
                    planId = plan.planId,
                    logicalDate = date.toString(),
                    ordinal = ordinal,
                    type = spec.type.name,
                    scheduledAtUtc = spec.scheduledAt.toEpochMilli(),
                    state = SlotState.PLANNED,
                    occurrenceId = null,
                )
            },
        )
    }

    /** @return the occurrence id, or null when the slot was skipped. Re-running for the same slot is a no-op. */
    private suspend fun materializeSlot(slotId: String, s: UserSettings, catalog: Catalog, now: Instant): String? =
        db.withTransaction {
            val slot = dao.slot(slotId) ?: return@withTransaction null
            if (slot.state != SlotState.PLANNED) return@withTransaction slot.occurrenceId

            val type = SlotType.valueOf(slot.type)
            val plannedAt = Instant.ofEpochMilli(slot.scheduledAtUtc)
            val random = Random(Seeds.forSlot(s.profileSeed, slot.slotId))
            val template = EventSelector(catalog).select(type, plannedAt, history(slot.logicalDate), random)
            if (template == null) {
                dao.closeSlot(slot.slotId, SlotState.SKIPPED, null)
                return@withTransaction null
            }
            val occurrenceId = stableUuid("slot:${slot.slotId}")
            grant(
                occurrenceId = occurrenceId,
                template = template,
                random = random,
                source = OccurrenceSource.SLOT,
                slotId = slot.slotId,
                logicalDate = LocalDate.parse(slot.logicalDate),
                plannedAt = plannedAt,
                now = now,
                outboxChannel = Channels.forSlot(type),
                contentVersion = catalog.contentVersion,
            )
            check(dao.closeSlot(slot.slotId, SlotState.MATERIALIZED, occurrenceId) == 1) { "slot $slotId changed concurrently" }
            occurrenceId
        }

    private suspend fun history(logicalDate: String) = SelectionHistory(
        seenOnceKeys = dao.seenOnceKeys().toSet(),
        lastOccurredAt = dao.lastByTemplate().associate { it.templateId to Instant.ofEpochMilli(it.at) },
        lastCategoryAt = dao.lastByCategory().mapNotNull { row ->
            Category.entries.firstOrNull { it.name == row.category }?.let { it to Instant.ofEpochMilli(row.at) }
        }.toMap(),
        recent = dao.recent(3).mapNotNull { row ->
            Category.entries.firstOrNull { it.name == row.category }?.let { RecentPick(row.templateId, it, row.patronId) }
        },
        templatesUsedOnDate = dao.templatesOnDate(logicalDate).toSet(),
    )

    /** Must run inside a transaction. Unique constraints abort the whole grant on any duplicate. */
    private suspend fun grant(
        occurrenceId: String,
        template: EventTemplate,
        random: Random,
        source: String,
        slotId: String?,
        logicalDate: LocalDate,
        plannedAt: Instant,
        now: Instant,
        outboxChannel: String?,
        contentVersion: Int,
    ) {
        val rendered = EventRenderer.render(template, random)
        val nowMs = now.toEpochMilli()
        dao.insertOccurrence(
            OccurrenceEntity(
                occurrenceId = occurrenceId,
                profileId = LOCAL_PROFILE,
                slotId = slotId,
                source = source,
                logicalDate = logicalDate.toString(),
                templateId = template.id,
                uniqueKey = template.uniqueKey,
                contentVersion = contentVersion,
                category = template.category.name,
                patronId = template.patronId,
                rarity = template.rarity.name,
                title = rendered.title,
                body = rendered.body,
                rewardType = template.reward.type.name,
                rewardLabel = rendered.rewardLabel,
                amountMinor = rendered.amountMinor,
                notificationTitle = rendered.notificationTitle,
                notificationBody = rendered.notificationBody,
                sender = rendered.sender,
                plannedAtUtc = plannedAt.toEpochMilli(),
                occurredAtUtc = nowMs,
                readAtUtc = null,
            ),
        )
        if (template.repeatPolicy == RepeatPolicy.ONCE) {
            dao.insertSeenOnce(SeenOnceEntity(LOCAL_PROFILE, template.uniqueKey, occurrenceId, nowMs))
        }
        dao.insertLedger(
            rendered.lines.map { line ->
                LedgerEntryEntity(
                    occurrenceId = occurrenceId,
                    rewardIndex = line.index,
                    assetType = line.type.name,
                    label = line.label,
                    amountMinor = line.amountMinor,
                    quantity = line.quantity,
                    createdAtUtc = nowMs,
                )
            },
        )
        rendered.buff?.let { buff ->
            // refresh-expiry-no-magnitude-stack: the newest grant sets the expiry; magnitude never stacks.
            dao.upsertBuff(
                ActiveBuffEntity(
                    templateId = buff.templateId,
                    occurrenceId = occurrenceId,
                    label = buff.label,
                    patronId = template.patronId,
                    startsAtUtc = nowMs,
                    expiresAtUtc = now.plus(buff.duration).toEpochMilli(),
                    stackPolicy = buff.stackPolicy,
                ),
            )
        }
        if (outboxChannel != null) {
            dao.insertOutbox(
                OutboxEntity(
                    occurrenceId = occurrenceId,
                    notificationId = NotificationIds.forOccurrence(occurrenceId),
                    channel = outboxChannel,
                    plannedAtUtc = plannedAt.toEpochMilli(),
                    state = OutboxState.PENDING,
                    attemptCount = 0,
                    deliveredAtUtc = null,
                ),
            )
        }
    }

    private fun stableUuid(name: String): String = UUID.nameUUIDFromBytes(name.toByteArray()).toString()
}
