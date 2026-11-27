package mutate4kotlin.exec

import mutate4kotlin.support.site
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimeoutBudgetTest {
    private fun result(status: MutantStatus, duration: Long, timeout: Long) = MutantResult(site("f"), status, duration, timeout)

    @Test
    fun `timeout grows with the slowest finished mutant`() {
        val budget = TimeoutBudget(10, 1_000)
        assertEquals(TimeoutBudget.MIN_TIMEOUT_MILLIS, budget.current())
        budget.observe(result(MutantStatus.KILLED, 5_000, 20_000))
        assertEquals(50_000, budget.current())
        budget.observe(result(MutantStatus.TIMEOUT, 90_000, 50_000))
        assertEquals(50_000, budget.current())
    }

    @Test
    fun `timeouts below the final budget are retried`() {
        val budget = TimeoutBudget(10, 1_000)
        val early = result(MutantStatus.TIMEOUT, 20_000, 20_000)
        budget.observe(result(MutantStatus.SURVIVED, 4_000, 20_000))
        assertTrue(budget.needsRetry(early))
        assertFalse(budget.needsRetry(result(MutantStatus.TIMEOUT, 40_000, 40_000)))
        assertFalse(budget.needsRetry(result(MutantStatus.KILLED, 1, 20_000)))
    }
}
