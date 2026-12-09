package app.luckysyndrome.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Version 1 schema is exported to app/schemas. Every later change needs a Migration plus a migration
 * test proving SeenOnce and the ledger survive — never fallbackToDestructiveMigration.
 */
@Database(
    entities = [
        DailyPlanEntity::class,
        PlannedSlotEntity::class,
        OccurrenceEntity::class,
        SeenOnceEntity::class,
        LedgerEntryEntity::class,
        ActiveBuffEntity::class,
        OutboxEntity::class,
        DailyClaimEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class LuckyDatabase : RoomDatabase() {
    abstract fun fortuneDao(): FortuneDao

    companion object {
        const val FILE_NAME = "lucky.db"

        fun create(context: Context): LuckyDatabase =
            Room.databaseBuilder(context, LuckyDatabase::class.java, FILE_NAME).build()
    }
}
