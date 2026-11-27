package mutate4kotlin.snapshot

import mutate4kotlin.support.site
import kotlin.test.Test
import kotlin.test.assertEquals

class SnapshotBuilderTest {
    private val a1 = site("fun:a()", 1)
    private val a2 = site("fun:a()", 2)
    private val b1 = site("fun:b()", 3)

    private fun input(hashes: Map<String, String>, prior: PriorState?, run: Map<String, Outcome>, sites: List<mutate4kotlin.mutation.MutationSite> = listOf(a1, a2, b1)) =
        SnapshotInput("src/X.kt", "now", "module", hashes.keys.toList(), hashes, sites, prior, run)

    private fun prior(hashes: Map<String, String>, outcomes: Map<String, Outcome>, departed: List<DepartedForm> = emptyList()) =
        PriorState(hashes, outcomes, "then", "old", departed)

    @Test
    fun `first run records hashes, outcomes and counts`() {
        val snapshot = SnapshotBuilder.build(
            input(mapOf("fun:a()" to "h1", "fun:b()" to "h2"), null, mapOf(a1.mutationId to Outcome.KILLED, a2.mutationId to Outcome.SURVIVED, b1.mutationId to Outcome.UNCOVERED)),
        )
        assertEquals(listOf(FormRecord("fun:a()", "h1", killed = 1, survived = 1), FormRecord("fun:b()", "h2", uncovered = 1)), snapshot.forms)
        assertEquals(3, snapshot.outcomes.size)
        assertEquals(listOf(a1.mutationId, a2.mutationId, b1.mutationId).sorted(), snapshot.outcomes.keys.toList())
    }

    @Test
    fun `unchanged forms keep prior outcomes and take new ones`() {
        val prior = prior(mapOf("fun:a()" to "h1", "fun:b()" to "h2"), mapOf(a1.mutationId to Outcome.KILLED, a2.mutationId to Outcome.SURVIVED, b1.mutationId to Outcome.KILLED))
        val snapshot = SnapshotBuilder.build(input(mapOf("fun:a()" to "h1", "fun:b()" to "h2"), prior, mapOf(a2.mutationId to Outcome.KILLED)))
        assertEquals(mapOf(a1.mutationId to Outcome.KILLED, a2.mutationId to Outcome.KILLED, b1.mutationId to Outcome.KILLED), snapshot.outcomes)
    }

    @Test
    fun `partially tested changed forms keep the old hash and drop stale outcomes`() {
        val prior = prior(mapOf("fun:a()" to "old", "fun:b()" to "h2"), mapOf(a1.mutationId to Outcome.KILLED, a2.mutationId to Outcome.KILLED, b1.mutationId to Outcome.KILLED))
        val snapshot = SnapshotBuilder.build(input(mapOf("fun:a()" to "new", "fun:b()" to "h2"), prior, mapOf(a1.mutationId to Outcome.KILLED)))
        assertEquals(FormRecord("fun:a()", "old"), snapshot.forms.first())
        assertEquals(mapOf(b1.mutationId to Outcome.KILLED), snapshot.outcomes)
        assertEquals(2, RetryPolicy.sitesToRetry(listOf(a1, a2, b1), mapOf("fun:a()" to "new", "fun:b()" to "h2"), PriorState.of(snapshot)).size)
    }

    @Test
    fun `partially tested new forms are not recorded`() {
        val snapshot = SnapshotBuilder.build(input(mapOf("fun:a()" to "h1", "fun:b()" to "h2"), null, mapOf(b1.mutationId to Outcome.KILLED)))
        assertEquals(listOf("fun:b()"), snapshot.forms.map { it.id })
    }

    @Test
    fun `fully tested changed forms take the new hash`() {
        val prior = prior(mapOf("fun:a()" to "old"), mapOf(a1.mutationId to Outcome.SURVIVED))
        val snapshot = SnapshotBuilder.build(input(mapOf("fun:a()" to "new"), prior, mapOf(a1.mutationId to Outcome.KILLED, a2.mutationId to Outcome.KILLED), listOf(a1, a2)))
        assertEquals(FormRecord("fun:a()", "new", killed = 2), snapshot.forms.single())
    }

    @Test
    fun `removed forms are remembered as departed`() {
        val prior = prior(
            mapOf("fun:a()" to "h1", "fun:gone()" to "hg"),
            mapOf(a1.mutationId to Outcome.KILLED, "fun:gone()/r/1" to Outcome.KILLED),
            listOf(DepartedForm("fun:a()", "h0"), DepartedForm("fun:older()", "ho")),
        )
        val snapshot = SnapshotBuilder.build(input(mapOf("fun:a()" to "h1"), prior, emptyMap(), listOf(a1)))
        assertEquals(
            listOf(DepartedForm("fun:gone()", "hg", mapOf("fun:gone()/r/1" to Outcome.KILLED)), DepartedForm("fun:older()", "ho")),
            snapshot.departed,
        )
    }
}
