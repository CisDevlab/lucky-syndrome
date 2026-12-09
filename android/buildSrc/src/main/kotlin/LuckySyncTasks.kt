import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import javax.inject.Inject

/** Copies the bundled content JSON from `<repo>/content` into a generated assets directory. */
abstract class SyncLuckyContent : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val contentFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val fs: FileSystemOperations

    @TaskAction
    fun sync() {
        fs.sync {
            from(contentFiles)
            into(outputDir.dir("content"))
        }
    }
}

/** Copies fonts/audio/art from `<repo>/assets` into a generated res directory with resource-safe names. */
abstract class SyncLuckyResources : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val fonts: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val audio: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val art: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val fs: FileSystemOperations

    @TaskAction
    fun sync() {
        fs.sync {
            into(outputDir)
            // NotoSansThai-Regular.ttf → noto_sans_thai_regular.ttf
            from(fonts) {
                into("font")
                rename { it.replace("-", "").replace(Regex("(?<=[a-z])([A-Z])"), "_$1").lowercase() }
            }
            from(audio) {
                into("raw")
                rename { it.replace('-', '_').lowercase() }
            }
            from(art) {
                into("drawable-nodpi")
                rename { "art_" + it.replace('-', '_').lowercase() }
            }
        }
    }
}
