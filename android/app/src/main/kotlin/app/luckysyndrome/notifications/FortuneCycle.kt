package app.luckysyndrome.notifications

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.luckysyndrome.LuckyApp
import app.luckysyndrome.data.FortuneRepository
import app.luckysyndrome.data.db.LuckyDatabase
import app.luckysyndrome.data.db.OutboxState
import app.luckysyndrome.data.settings.SettingsRepository
import app.luckysyndrome.engine.DeliveryDecision
import app.luckysyndrome.engine.DeliveryPolicy
import app.luckysyndrome.engine.PendingDelivery
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * One reconciliation pass: plan → materialise due slots (ledger first) → deliver notifications → schedule
 * the next wake-up. Idempotent, so launch, boot, time changes and WorkManager can all call it freely.
 */
class FortuneCycle(
    private val context: Context,
    private val db: LuckyDatabase,
    private val repository: FortuneRepository,
    private val settings: SettingsRepository,
    private val notifier: Notifier,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val dao = db.fortuneDao()

    suspend fun run(reason: String) {
        val result = repository.reconcile()
        val holdUntil = deliver()
        val wakeAt = listOfNotNull(result.nextSlotAt, holdUntil).minOrNull()
        Log.d(TAG, "cycle[$reason] materialized=${result.materialized} next=${result.nextSlotAt} hold=$holdUntil")
        scheduleNext(wakeAt)
    }

    /** @return when quiet hours end if delivery is being held, else null. */
    private suspend fun deliver(): Instant? {
        val s = settings.current()
        val now = clock.instant()
        val pending = dao.pendingOutbox()
        if (pending.isEmpty()) return null
        val nowMs = now.toEpochMilli()

        if (!notifier.canPost()) {
            // Never queue a storm for later: rewards are already in the log.
            dao.markOutbox(pending.map { it.occurrenceId }, OutboxState.SUPPRESSED, nowMs)
            return null
        }
        val items = pending.map { PendingDelivery(it.occurrenceId, Instant.ofEpochMilli(it.plannedAtUtc)) }
        return when (val decision = DeliveryPolicy.decide(items, now, s.schedule())) {
            DeliveryDecision.Nothing -> null
            is DeliveryDecision.Hold -> decision.until
            is DeliveryDecision.Individual -> {
                val entry = pending.first { it.occurrenceId == decision.item.occurrenceId }
                val occ = dao.occurrence(entry.occurrenceId)
                val posted = occ != null && notifier.postOccurrence(occ, entry.channel, entry.notificationId, s)
                dao.markOutbox(listOf(entry.occurrenceId), if (posted) OutboxState.POSTED else OutboxState.SUPPRESSED, nowMs)
                null
            }
            is DeliveryDecision.Summary -> {
                val ids = decision.items.map { it.occurrenceId }
                val occs = ids.mapNotNull { dao.occurrence(it) }
                val posted = notifier.postSummary(occs, s)
                dao.markOutbox(ids, if (posted) OutboxState.SUMMARIZED else OutboxState.SUPPRESSED, nowMs)
                null
            }
        }
    }

    private fun scheduleNext(at: Instant?) {
        val work = WorkManager.getInstance(context)
        if (at == null) return
        val delay = Duration.between(clock.instant(), at).coerceAtLeast(Duration.ZERO)
        // REPLACE also cancels this very job when it is the one running; that is harmless because every
        // write above is committed and this enqueue is the last step of the pass.
        work.enqueueUniqueWork(
            NEXT_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ReconcileWorker>()
                .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                .addTag(TAG)
                .build(),
        )
    }

    companion object {
        private const val TAG = "LuckyCycle"
        const val NEXT_WORK = "lucky-next-slot"
        const val PERIODIC_WORK = "lucky-reconcile"
        const val NOW_WORK = "lucky-reconcile-now"

        /** Safety net when a targeted wake-up was dropped (e.g. after force-stop and relaunch). */
        fun ensurePeriodic(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<ReconcileWorker>(6, TimeUnit.HOURS)
                    .setConstraints(Constraints.NONE)
                    .addTag(TAG)
                    .build(),
            )
        }

        fun runSoon(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                NOW_WORK,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<ReconcileWorker>().addTag(TAG).build(),
            )
        }
    }
}

class ReconcileWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as LuckyApp).container
        return runCatching { container.cycle.run("worker") }
            .fold(onSuccess = { Result.success() }, onFailure = {
                Log.e("LuckyCycle", "reconcile failed", it)
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            })
    }
}
