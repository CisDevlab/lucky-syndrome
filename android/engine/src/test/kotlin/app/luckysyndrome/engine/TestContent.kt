package app.luckysyndrome.engine

import java.io.File

/** Loads the real bundled catalog from `<repo>/content` (path injected by engine/build.gradle.kts). */
object TestContent {
    val catalog: Catalog by lazy {
        val dir = File(System.getProperty("lucky.contentDir") ?: "../../content")
        Catalog.parse(File(dir, "events.json").readText(), File(dir, "patrons.json").readText())
    }
}
