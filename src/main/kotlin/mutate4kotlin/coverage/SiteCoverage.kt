package mutate4kotlin.coverage

import mutate4kotlin.mutation.MutationSite

data class CoverageSplit(val covered: List<MutationSite>, val uncovered: List<MutationSite>)

object SiteCoverage {
    fun split(sites: List<MutationSite>, lines: Map<Int, LineRecord>?): CoverageSplit {
        val (covered, uncovered) = sites.partition { isCovered(it, lines) }
        return CoverageSplit(covered, uncovered)
    }

    fun isCovered(site: MutationSite, lines: Map<Int, LineRecord>?): Boolean {
        if (lines == null) return false
        lines[site.line]?.let { return it.covered }
        val before = (site.line - 1 downTo site.statementLines.first).asSequence()
        val after = (site.line + 1..site.statementLines.last).asSequence()
        (before + after).firstNotNullOfOrNull { lines[it] }?.let { return it.covered }
        return site.formLines.none { it in lines }
    }
}
