package mutate4kotlin.coverage

import mutate4kotlin.support.site
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SiteCoverageTest {
    private val covered = LineRecord(3, 0)
    private val missed = LineRecord(0, 3)

    @Test
    fun `a site follows its own line record`() {
        assertTrue(SiteCoverage.isCovered(site("f", line = 4), mapOf(4 to covered)))
        assertFalse(SiteCoverage.isCovered(site("f", line = 4), mapOf(4 to missed)))
    }

    @Test
    fun `lines without records fall back to the enclosing statement`() {
        val multiLine = site("f", line = 5, statement = 4..6, form = 1..9)
        assertTrue(SiteCoverage.isCovered(multiLine, mapOf(4 to covered, 6 to missed)))
        assertFalse(SiteCoverage.isCovered(multiLine, mapOf(4 to missed, 6 to covered)))
        assertTrue(SiteCoverage.isCovered(multiLine, mapOf(6 to covered, 8 to missed)))
    }

    @Test
    fun `forms without bytecode are run and missing files are uncovered`() {
        assertTrue(SiteCoverage.isCovered(site("const", line = 3, form = 3..3), mapOf(10 to missed)))
        assertFalse(SiteCoverage.isCovered(site("f", line = 3, form = 1..5), mapOf(1 to covered)))
        assertFalse(SiteCoverage.isCovered(site("f", line = 3), null))
    }

    @Test
    fun `split partitions sites`() {
        val a = site("a", 1, line = 1)
        val b = site("b", 2, line = 2)
        assertEquals(CoverageSplit(listOf(a), listOf(b)), SiteCoverage.split(listOf(a, b), mapOf(1 to covered, 2 to missed)))
    }
}
