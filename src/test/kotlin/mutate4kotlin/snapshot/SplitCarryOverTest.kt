package mutate4kotlin.snapshot

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SplitCarryOverTest {
    @TempDir
    lateinit var root: Path

    private fun snapshot(source: String, forms: Map<String, String>, departed: List<DepartedForm> = emptyList()) = Snapshot(
        version = 1,
        tool = Snapshot.TOOL,
        rulesVersion = "1",
        source = source,
        testedAt = "t",
        moduleHash = "m",
        forms = forms.map { FormRecord(it.key, it.value) },
        outcomes = forms.keys.associate { "$it/r/1" to Outcome.KILLED },
        departed = departed,
    )

    @Test
    fun `moved forms keep their outcomes when the donor no longer has them`() {
        val store = SnapshotStore(root)
        store.write(root.resolve("A.kt"), snapshot("A.kt", mapOf("fun:p#moved()" to "h1", "fun:p#stays()" to "h2")))
        val carry = SplitCarryOver(store) { mapOf("fun:p#stays()" to "h2") }
        val prior = carry.augment(root.resolve("B.kt"), null, mapOf("fun:p#moved()" to "h1", "fun:p#fresh()" to "h3"))!!
        assertEquals(mapOf("fun:p#moved()" to "h1"), prior.formHashes)
        assertEquals(mapOf("fun:p#moved()/r/1" to Outcome.KILLED), prior.outcomes)
        assertEquals(setOf("fun:p#moved()"), prior.carriedFormIds)
    }

    @Test
    fun `copies that still exist in the donor are not carried`() {
        val store = SnapshotStore(root)
        store.write(root.resolve("A.kt"), snapshot("A.kt", mapOf("fun:p#dup()" to "h1")))
        val carry = SplitCarryOver(store) { mapOf("fun:p#dup()" to "h1") }
        assertNull(carry.augment(root.resolve("B.kt"), null, mapOf("fun:p#dup()" to "h1")))
    }

    @Test
    fun `departed forms and changed hashes are honoured`() {
        val store = SnapshotStore(root)
        store.write(
            root.resolve("A.kt"),
            snapshot("A.kt", mapOf("fun:p#edited()" to "old"), listOf(DepartedForm("fun:p#gone()", "h9", mapOf("fun:p#gone()/r/1" to Outcome.SURVIVED)))),
        )
        val carry = SplitCarryOver(store) { null }
        val own = PriorState(mapOf("fun:p#mine()" to "h0"), emptyMap(), "t", "m", emptyList())
        val prior = carry.augment(root.resolve("B.kt"), own, mapOf("fun:p#mine()" to "h0", "fun:p#gone()" to "h9", "fun:p#edited()" to "new"))!!
        assertEquals(mapOf("fun:p#mine()" to "h0", "fun:p#gone()" to "h9"), prior.formHashes)
        assertEquals(mapOf("fun:p#gone()/r/1" to Outcome.SURVIVED), prior.outcomes)
    }
}
