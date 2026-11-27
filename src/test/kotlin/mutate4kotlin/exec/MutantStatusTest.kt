package mutate4kotlin.exec

import kotlin.test.Test
import kotlin.test.assertEquals

class MutantStatusTest {
    private fun status(exit: Int, output: String = "", timedOut: Boolean = false) = MutantStatus.of(CommandResult(exit, output, 1, timedOut))

    @Test
    fun `classifies outcomes`() {
        assertEquals(MutantStatus.SURVIVED, status(0))
        assertEquals(MutantStatus.TIMEOUT, status(124, timedOut = true))
        assertEquals(MutantStatus.KILLED, status(1, "> Task :lib:test FAILED\nExecution failed for task ':lib:test'."))
    }

    @Test
    fun `compile failures are not viable instead of killed`() {
        assertEquals(MutantStatus.NOT_VIABLE, status(1, "Execution failed for task ':lib:compileKotlin'."))
        assertEquals(MutantStatus.NOT_VIABLE, status(1, "Execution failed for task ':app:compileDebugKotlin'."))
        assertEquals(MutantStatus.NOT_VIABLE, status(1, "e: file:///p/A.kt:3:5 Unresolved reference 'last'."))
        assertEquals(MutantStatus.NOT_VIABLE, status(1, "Compilation error. See log for more details"))
    }
}
