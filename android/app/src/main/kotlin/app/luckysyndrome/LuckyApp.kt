package app.luckysyndrome

import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import app.luckysyndrome.audio.SoundPlayer
import app.luckysyndrome.data.ContentRepository
import app.luckysyndrome.data.FortuneRepository
import app.luckysyndrome.data.db.LuckyDatabase
import app.luckysyndrome.data.settings.SettingsRepository
import app.luckysyndrome.notifications.FortuneCycle
import app.luckysyndrome.notifications.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** Manual dependency container; small enough that a DI framework would add more than it saves. */
class AppContainer(app: Application) {
    val scope = CoroutineScope(SupervisorJob())
    val database = LuckyDatabase.create(app)
    val settings = SettingsRepository(app.settingsStore)
    val content = ContentRepository(app.assets)
    val fortune = FortuneRepository(database, content, settings)
    val notifier = Notifier(app)
    val cycle = FortuneCycle(app, database, fortune, settings, notifier)
    val sound = SoundPlayer(app)
}

class LuckyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifier.ensureChannels()
        val systemReducedMotion = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
        container.scope.launch { container.settings.ensureProfileSeed(systemReducedMotion) }
        FortuneCycle.ensurePeriodic(this)

        // Catch up whenever the app comes to the foreground; the cycle is idempotent.
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                container.scope.launch { runCatching { container.cycle.run("foreground") } }
            }
        })
    }
}
