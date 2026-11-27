package mutate4kotlin.project

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText

data class BuildLayout(
    val root: Path,
    val moduleDir: Path,
    val projectPath: String,
    val android: Boolean,
    val wrapper: Path?,
    val gradle: Boolean,
) {
    fun taskPath(task: String): String = if (projectPath == ":") ":$task" else "$projectPath:$task"

    companion object {
        private val settingsFiles = listOf("settings.gradle.kts", "settings.gradle")
        private val buildFiles = listOf("build.gradle.kts", "build.gradle")
        private val androidPlugin = Regex("""com\.android\.(application|library|dynamic-feature|test)|android\.(application|library)|androidApplication|androidLibrary""")

        fun locate(source: Path, fallbackRoot: Path): BuildLayout {
            val directories = generateSequence(source.parent) { it.parent }.toList()
            val root = directories.firstOrNull { dir -> settingsFiles.any { Files.isRegularFile(dir.resolve(it)) } }
                ?: directories.firstOrNull(::hasBuildFile)
                ?: return BuildLayout(fallbackRoot, fallbackRoot, ":", android = false, wrapper = null, gradle = false)
            val moduleDir = directories.takeWhile { it.startsWith(root) }.firstOrNull(::hasBuildFile) ?: root
            val relative = root.relativize(moduleDir).joinToString(":") { it.toString() }
            val wrapper = root.resolve("gradlew").takeIf { Files.isExecutable(it) }
            return BuildLayout(
                root = root,
                moduleDir = moduleDir,
                projectPath = if (relative.isEmpty()) ":" else ":$relative",
                android = buildFileOf(moduleDir)?.let { androidPlugin.containsMatchIn(it.readText()) } ?: false,
                wrapper = wrapper,
                gradle = true,
            )
        }

        fun isProjectDir(dir: Path): Boolean = hasBuildFile(dir) || settingsFiles.any { Files.isRegularFile(dir.resolve(it)) }

        private fun hasBuildFile(dir: Path): Boolean = buildFileOf(dir) != null

        private fun buildFileOf(dir: Path): Path? = buildFiles.map { dir.resolve(it) }.firstOrNull { Files.isRegularFile(it) }
    }
}
