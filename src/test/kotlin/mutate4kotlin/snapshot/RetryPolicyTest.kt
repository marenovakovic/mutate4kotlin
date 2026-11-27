package mutate4kotlin.snapshot

import mutate4kotlin.support.site
import kotlin.test.Test
import kotlin.test.assertEquals

class RetryPolicyTest {
    private val sites = (1..5).map { site("fun:a()", it) } + site("fun:b()", 6)
    private val hashes = mapOf("fun:a()" to "h", "fun:b()" to "h")

    @Test
    fun `without a prior snapshot every site is retried`() {
        assertEquals(sites, RetryPolicy.sitesToRetry(sites, hashes, null))
    }

    @Test
    fun `only settled outcomes on unchanged forms are skipped`() {
        val outcomes = mapOf(
            sites[0].mutationId to Outcome.KILLED,
            sites[1].mutationId to Outcome.NOT_VIABLE,
            sites[2].mutationId to Outcome.SURVIVED,
            sites[3].mutationId to Outcome.UNCOVERED,
            sites[5].mutationId to Outcome.KILLED,
        )
        val prior = PriorState(mapOf("fun:a()" to "h", "fun:b()" to "changed"), outcomes, null, null, emptyList())
        assertEquals(listOf(3, 4, 5, 6), RetryPolicy.sitesToRetry(sites, hashes, prior).map { it.mutationId.substringAfterLast('/').toInt() })
    }
}
