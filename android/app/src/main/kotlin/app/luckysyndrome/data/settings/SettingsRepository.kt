package app.luckysyndrome.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import app.luckysyndrome.engine.ScheduleSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.SecureRandom
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Stable theme ids (development-plan: imperial / jade / harbour). Imperial Fortune is the default. */
enum class ThemeId(val key: String) {
    IMPERIAL("imperial"), JADE("jade"), HARBOUR("harbour");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: IMPERIAL
    }
}

enum class MotionLevel(val thai: String) {
    FULL("จัดเต็ม"), BALANCED("สมดุล"), REDUCED("ลดการเคลื่อนไหว");
}

/** "ช่วงรับพร": the delivery window plus the quiet hours around it. */
enum class RhythmPreset(
    val thai: String,
    val windowStart: LocalTime,
    val windowEnd: LocalTime,
    val quietStart: LocalTime,
    val quietEnd: LocalTime,
) {
    EARLY("เช้าตรู่", LocalTime.of(7, 0), LocalTime.of(20, 30), LocalTime.of(21, 0), LocalTime.of(7, 0)),
    STANDARD("มาตรฐาน", LocalTime.of(8, 0), LocalTime.of(21, 30), LocalTime.of(22, 0), LocalTime.of(8, 0)),
    LATE("ตื่นสาย", LocalTime.of(10, 0), LocalTime.of(23, 0), LocalTime.of(23, 30), LocalTime.of(10, 0)),
    ;

    val windowLabel: String get() = "${windowStart.hhmm()}–${windowEnd.hhmm()}"
    val quietLabel: String get() = "${quietStart.hhmm()}–${quietEnd.hhmm()}"
}

private fun LocalTime.hhmm() = "%02d:%02d".format(hour, minute)

data class UserSettings(
    val onboarded: Boolean = false,
    val nickname: String = "",
    val profileSeed: Long = 0,
    val firstDay: LocalDate? = null,
    val theme: ThemeId = ThemeId.IMPERIAL,
    val zoneId: String = ScheduleSettings.DEFAULT_ZONE.id,
    val rhythm: RhythmPreset = RhythmPreset.STANDARD,
    val moneyPerDay: Int = 6,
    val moneyEnabled: Boolean = true,
    val storyEnabled: Boolean = true,
    val blessingEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val motion: MotionLevel = MotionLevel.FULL,
    /** Default hides amounts and senders on the lock screen. */
    val showAmountsOnLockScreen: Boolean = false,
) {
    val zone: ZoneId get() = runCatching { ZoneId.of(zoneId) }.getOrDefault(ScheduleSettings.DEFAULT_ZONE)

    fun schedule() = ScheduleSettings(
        zone = zone,
        windowStart = rhythm.windowStart,
        windowEnd = rhythm.windowEnd,
        quietStart = rhythm.quietStart,
        quietEnd = rhythm.quietEnd,
        moneyPerDay = moneyPerDay.coerceIn(0, ScheduleSettings.MAX_MONEY_PER_DAY),
        moneyEnabled = moneyEnabled,
        storyEnabled = storyEnabled,
        blessingEnabled = blessingEnabled,
    )

    /** Changes that require re-planning future slots. */
    fun scheduleKey() = listOf(zoneId, rhythm, moneyPerDay, moneyEnabled, storyEnabled, blessingEnabled)
}

class SettingsRepository(private val store: DataStore<Preferences>) {
    private object K {
        val onboarded = booleanPreferencesKey("onboarded")
        val nickname = stringPreferencesKey("nickname")
        val seed = longPreferencesKey("profile_seed")
        val firstDay = stringPreferencesKey("first_day")
        val theme = stringPreferencesKey("theme_id")
        val zone = stringPreferencesKey("zone_id")
        val rhythm = stringPreferencesKey("rhythm")
        val moneyPerDay = intPreferencesKey("money_per_day")
        val money = booleanPreferencesKey("money_enabled")
        val story = booleanPreferencesKey("story_enabled")
        val blessing = booleanPreferencesKey("blessing_enabled")
        val sound = booleanPreferencesKey("sound_enabled")
        val haptics = booleanPreferencesKey("haptics_enabled")
        val motion = stringPreferencesKey("motion_level")
        val lockAmounts = booleanPreferencesKey("lock_screen_amounts")
    }

    val settings: Flow<UserSettings> = store.data.map(::read)

    private fun read(p: Preferences): UserSettings {
        val d = UserSettings()
        return UserSettings(
            onboarded = p[K.onboarded] ?: d.onboarded,
            nickname = p[K.nickname] ?: d.nickname,
            profileSeed = p[K.seed] ?: d.profileSeed,
            firstDay = p[K.firstDay]?.let(LocalDate::parse),
            theme = ThemeId.fromKey(p[K.theme]),
            zoneId = p[K.zone] ?: d.zoneId,
            rhythm = p[K.rhythm]?.let { v -> RhythmPreset.entries.firstOrNull { it.name == v } } ?: d.rhythm,
            moneyPerDay = p[K.moneyPerDay] ?: d.moneyPerDay,
            moneyEnabled = p[K.money] ?: d.moneyEnabled,
            storyEnabled = p[K.story] ?: d.storyEnabled,
            blessingEnabled = p[K.blessing] ?: d.blessingEnabled,
            soundEnabled = p[K.sound] ?: d.soundEnabled,
            hapticsEnabled = p[K.haptics] ?: d.hapticsEnabled,
            motion = p[K.motion]?.let { v -> MotionLevel.entries.firstOrNull { it.name == v } } ?: d.motion,
            showAmountsOnLockScreen = p[K.lockAmounts] ?: d.showAmountsOnLockScreen,
        )
    }

    suspend fun current(): UserSettings = settings.first()

    /** The profile seed makes plans and picks replayable; it is created once and never rotated. */
    suspend fun ensureProfileSeed(systemReducedMotion: Boolean) {
        store.edit { p ->
            if (p[K.seed] == null) {
                p[K.seed] = SecureRandom().nextLong()
                if (systemReducedMotion) p[K.motion] = MotionLevel.REDUCED.name
            }
        }
    }

    suspend fun completeOnboarding(nickname: String, rhythm: RhythmPreset, moneyPerDay: Int, today: LocalDate) {
        store.edit { p ->
            p[K.nickname] = nickname.trim()
            p[K.rhythm] = rhythm.name
            p[K.moneyPerDay] = moneyPerDay
            if (p[K.firstDay] == null) p[K.firstDay] = today.toString()
            p[K.onboarded] = true
        }
    }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        store.edit { p ->
            val s = transform(read(p))
            p[K.nickname] = s.nickname
            p[K.theme] = s.theme.key
            p[K.zone] = s.zoneId
            p[K.rhythm] = s.rhythm.name
            p[K.moneyPerDay] = s.moneyPerDay
            p[K.money] = s.moneyEnabled
            p[K.story] = s.storyEnabled
            p[K.blessing] = s.blessingEnabled
            p[K.sound] = s.soundEnabled
            p[K.haptics] = s.hapticsEnabled
            p[K.motion] = s.motion.name
            p[K.lockAmounts] = s.showAmountsOnLockScreen
        }
    }
}
