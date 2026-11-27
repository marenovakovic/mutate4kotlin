package mutate4kotlin.exec

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorkerTreeTest {
    @TempDir
    lateinit var dir: Path

    private fun write(path: String) {
        val file = dir.resolve("project").resolve(path)
        Files.createDirectories(file.parent)
        Files.writeString(file, path)
    }

    @Test
    fun `copies sources but not build outputs or caches and links git`() {
        listOf(
            "settings.gradle.kts", "gradlew", "local.properties", "app/build.gradle.kts", "app/src/main/kotlin/a/build/Gen.kt",
            "app/build/out.class", "build/root.txt", ".gradle/cache", ".idea/x.xml", ".metrics/mutate/a.json", ".git/HEAD", "docs/build/keep.md",
        ).forEach(::write)
        val root = dir.resolve("project")
        val target = dir.resolve("worker")
        WorkerTree.copy(root, target)
        listOf("settings.gradle.kts", "gradlew", "local.properties", "app/build.gradle.kts", "app/src/main/kotlin/a/build/Gen.kt", "docs/build/keep.md")
            .forEach { assertTrue(Files.exists(target.resolve(it)), it) }
        listOf("app/build", "build", ".gradle", ".idea", ".metrics").forEach { assertFalse(Files.exists(target.resolve(it)), it) }
        assertTrue(Files.isSymbolicLink(target.resolve(".git")))
        assertEquals(".git/HEAD", Files.readString(target.resolve(".git/HEAD")))
        ProjectFiles.deleteTree(target)
        assertTrue(Files.exists(root.resolve(".git/HEAD")))
        assertFalse(Files.exists(target))
    }
}
