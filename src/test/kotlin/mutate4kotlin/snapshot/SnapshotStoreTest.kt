package mutate4kotlin.snapshot

import mutate4kotlin.project.ConfigurationException
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SnapshotStoreTest {
    @TempDir
    lateinit var root: Path

    private val snapshot = Snapshot(
        version = 1,
        tool = Snapshot.TOOL,
        rulesVersion = "1",
        source = "app/src/main/kotlin/a/B.kt",
        testedAt = "2026-01-01T00:00:00Z",
        moduleHash = "m",
        forms = listOf(FormRecord("fun:a#f()", "h", killed = 1)),
        outcomes = mapOf("fun:a#f()/r/1" to Outcome.KILLED),
    )

    @Test
    fun `maps sources to sidecar json under metrics`() {
        val store = SnapshotStore(root)
        assertEquals(root.resolve(".metrics/mutate/app/src/main/kotlin/a/B.json"), store.pathFor(root.resolve("app/src/main/kotlin/a/B.kt")))
    }

    @Test
    fun `round trips compact json without defaults`() {
        val store = SnapshotStore(root)
        val source = root.resolve(snapshot.source)
        val path = store.write(source, snapshot)
        val json = Files.readString(path)
        assertFalse(json.contains("survived"))
        assertFalse(json.contains("departed"))
        assertTrue(json.contains("\"killed\""))
        assertEquals(snapshot, store.read(source))
        assertNull(store.read(root.resolve("Other.kt")))
        assertEquals(emptyList(), store.others(source))
    }

    @Test
    fun `corrupt or future snapshots are configuration errors`() {
        val store = SnapshotStore(root)
        val source = root.resolve("X.kt")
        Files.createDirectories(store.pathFor(source).parent)
        Files.writeString(store.pathFor(source), "{not json")
        assertFailsWith<ConfigurationException> { store.read(source) }
        Files.writeString(store.pathFor(source), """{"version":99,"tool":"mutate4kotlin","rulesVersion":"1","source":"X.kt","testedAt":"t","moduleHash":"m"}""")
        assertFailsWith<ConfigurationException> { store.read(source) }
    }
}
