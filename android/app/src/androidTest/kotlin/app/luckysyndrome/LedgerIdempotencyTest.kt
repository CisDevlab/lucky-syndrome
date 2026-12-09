package app.luckysyndrome

import android.database.sqlite.SQLiteConstraintException
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.luckysyndrome.data.ContentRepository
import app.luckysyndrome.data.FortuneRepository
import app.luckysyndrome.data.db.LedgerEntryEntity
import app.luckysyndrome.data.db.LuckyDatabase
import app.luckysyndrome.data.settings.RhythmPreset
import app.luckysyndrome.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Acceptance (development-plan): "retry 100 ครั้งต่อ occurrence มียอดเพิ่มครั้งเดียว; commit ล้มเหลว rollback ทุกตาราง".
 * Runs against a real Room/SQLite database on the device.
 */
@RunWith(AndroidJUnit4::class)
class LedgerIdempotencyTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val zone = ZoneId.of("Asia/Bangkok")
    private val day = LocalDate.of(2026, 12, 9)
    private lateinit var db: LuckyDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var content: ContentRepository

    private fun at(h: Int, m: Int) = Clock.fixed(ZonedDateTime.of(day, LocalTime.of(h, m), zone).toInstant(), zone)
    private fun repo(clock: Clock) = FortuneRepository(db, content, settings, clock)

    @Before
    fun setUp() = runTest {
        db = Room.inMemoryDatabaseBuilder(context, LuckyDatabase::class.java).build()
        settings = SettingsRepository(
            PreferenceDataStoreFactory.create(produceFile = { File(context.cacheDir, "test-${UUID.randomUUID()}.preferences_pb") }),
        )
        content = ContentRepository(context.assets)
        settings.ensureProfileSeed(systemReducedMotion = false)
        settings.completeOnboarding("ทดสอบ", RhythmPreset.STANDARD, 6, day)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun dailyGiftTappedOneHundredTimesCreditsOnce() = runTest {
        val repository = repo(at(9, 0))
        val ids = List(100) { repository.claimDailyGift() }.toSet()
        assertEquals(1, ids.size)
        assertEquals(12_000_000L * 100, db.fortuneDao().balanceMinor())
        assertEquals(1, db.fortuneDao().ledgerFor(ids.single()).size)
    }

    @Test
    fun reconcileRetriedOneHundredTimesGrantsEachSlotOnce() = runTest {
        repo(at(0, 5)).reconcile() // plans today (slots after 00:05) plus the 7-day lookahead
        val evening = repo(at(23, 0))
        val first = evening.reconcile()
        assertTrue("today's slots should materialise", first.materialized >= 3)
        val balance = db.fortuneDao().balanceMinor()
        val occurrences = db.fortuneDao().observeAll().first().size
        repeat(100) { assertEquals(0, evening.reconcile().materialized) }
        assertEquals(balance, db.fortuneDao().balanceMinor())
        assertEquals(occurrences, db.fortuneDao().observeAll().first().size)
    }

    @Test
    fun duplicateLedgerRowAbortsTheWholeTransaction() = runTest {
        val id = repo(at(9, 0)).claimDailyGift()
        val before = db.fortuneDao().balanceMinor()
        val failed = runCatching {
            db.withTransaction {
                db.fortuneDao().markRead(id, 1L)
                db.fortuneDao().insertLedger(listOf(LedgerEntryEntity(occurrenceId = id, rewardIndex = 0, assetType = "CURRENCY", label = "ซ้ำ", amountMinor = 1, quantity = 1, createdAtUtc = 0)))
            }
        }.exceptionOrNull()
        assertTrue("expected constraint failure, got $failed", failed is SQLiteConstraintException)
        assertEquals(before, db.fortuneDao().balanceMinor())
        assertEquals(null, db.fortuneDao().occurrence(id)!!.readAtUtc) // rolled back with the failed insert
    }
}
