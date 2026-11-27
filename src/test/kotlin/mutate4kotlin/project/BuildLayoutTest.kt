package mutate4kotlin.project

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BuildLayoutTest {
    @TempDir
    lateinit var root: Path

    private fun write(path: String, text: String = ""): Path {
        val file = root.resolve(path)
        Files.createDirectories(file.parent)
        Files.writeString(file, text)
        return file
    }

    @Test
    fun `nested modules resolve to the settings root and a project path`() {
        write("settings.gradle.kts", "include(\":libs:core\")")
        val wrapper = write("gradlew")
        Files.setPosixFilePermissions(wrapper, PosixFilePermissions.fromString("rwxr-xr-x"))
        write("libs/core/build.gradle.kts", "plugins { kotlin(\"jvm\") }")
        val source = write("libs/core/src/main/kotlin/a/B.kt")
        val layout = BuildLayout.locate(source, root)
        assertEquals(root, layout.root)
        assertEquals(root.resolve("libs/core"), layout.moduleDir)
        assertEquals(":libs:core", layout.projectPath)
        assertEquals(":libs:core:test", layout.taskPath("test"))
        assertEquals(wrapper, layout.wrapper)
        assertFalse(layout.android)
        assertTrue(layout.gradle)
    }

    @Test
    fun `android modules are detected from their plugins`() {
        write("settings.gradle.kts")
        write("app/build.gradle.kts", "plugins { alias(libs.plugins.android.application) }")
        write("lib/build.gradle", "plugins { id 'com.android.library' }")
        assertTrue(BuildLayout.locate(write("app/src/main/java/A.kt"), root).android)
        assertTrue(BuildLayout.locate(write("lib/src/main/java/A.kt"), root).android)
    }

    @Test
    fun `root projects and missing wrappers`() {
        write("build.gradle.kts")
        val layout = BuildLayout.locate(write("src/main/kotlin/A.kt"), root)
        assertEquals(":", layout.projectPath)
        assertEquals(":test", layout.taskPath("test"))
        assertNull(layout.wrapper)
    }

    @Test
    fun `sources outside any gradle build use the working directory`() {
        val layout = BuildLayout.locate(write("src/A.kt"), root)
        assertFalse(layout.gradle)
        assertEquals(root, layout.root)
    }
}
