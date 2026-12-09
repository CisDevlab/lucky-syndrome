package app.luckysyndrome.data

import android.content.res.AssetManager
import app.luckysyndrome.engine.Catalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Bundled content copied from `<repo>/content` at build time (see app/build.gradle.kts). */
class ContentRepository(private val assets: AssetManager) {
    private val lock = Mutex()
    @Volatile private var cached: Catalog? = null

    suspend fun catalog(): Catalog = cached ?: lock.withLock {
        cached ?: withContext(Dispatchers.IO) {
            val events = assets.open("content/events.json").bufferedReader().use { it.readText() }
            val patrons = assets.open("content/patrons.json").bufferedReader().use { it.readText() }
            Catalog.parse(events, patrons).also { catalog ->
                val problems = catalog.validate()
                check(problems.isEmpty()) { "bundled content invalid: $problems" }
                cached = catalog
            }
        }
    }
}
