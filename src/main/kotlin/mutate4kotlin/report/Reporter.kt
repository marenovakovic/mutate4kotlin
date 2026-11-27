package mutate4kotlin.report

import mutate4kotlin.exec.MutantResult
import mutate4kotlin.exec.MutantStatus
import mutate4kotlin.mutation.MutationSite
import java.io.PrintStream
import java.nio.file.Path

class Reporter(private val out: PrintStream) {
    private var total = 0
    private var done = 0

    fun line(text: String = "") {
        out.println(text)
        out.flush()
    }

    fun error(text: String) = line("Error: $text")

    fun previous(testedAt: String?) {
        if (testedAt != null) line("Previous mutation test: $testedAt")
    }

    fun warning(threshold: Int, count: Int) {
        if (count > threshold) line("WARNING: Found $count mutations. Consider splitting this module.")
    }

    fun scan(path: String, testedAt: String?, sites: List<MutationSite>, changed: Int, threshold: Int) {
        line("=== Mutation Scan: $path ===")
        previous(testedAt)
        line("Found ${sites.size} mutation sites.")
        line("Changed mutation sites: $changed")
        warning(threshold, sites.size)
        sites.forEach { line("  ${describe(it)}") }
    }

    fun header(testedAt: String?, counts: HeaderCounts, threshold: Int) {
        previous(testedAt)
        line("Total mutation sites: ${counts.total}")
        if (counts.coverageEnabled) {
            line("Covered mutation sites: ${counts.covered}")
            line("Uncovered mutation sites: ${counts.uncovered}")
        } else {
            line("Coverage filtering disabled; ${counts.covered} sites will be tested.")
        }
        line("Changed mutation sites: ${counts.changed}")
        line("Snapshot exists: ${if (counts.snapshotExists) "yes" else "no"}")
        line("Module hash changed: ${counts.moduleHashChanged?.let { if (it) "yes" else "no" } ?: "n/a"}")
        warning(threshold, counts.total)
        counts.filter?.let(::line)
        line()
    }

    fun uncovered(sites: List<MutationSite>) {
        if (sites.isEmpty()) return
        line("=== Coverage Gaps (${sites.size} mutations on uncovered lines) ===")
        sites.forEach { line("  ${describe(it)}") }
        line()
    }

    fun start(count: Int, workers: Int) {
        total = count
        done = 0
        line("Running $count mutants on $workers worker(s).")
    }

    fun warmedUp(timeoutMillis: Long) = line("Workers ready; initial mutant timeout ${"%.1f".format(timeoutMillis / 1000.0)}s.")

    fun retrying(count: Int, timeoutMillis: Long) {
        total += count
        line("Retrying $count timed-out mutant(s) with timeout ${"%.1f".format(timeoutMillis / 1000.0)}s.")
    }

    fun progress(result: MutantResult) {
        done++
        val site = result.site
        line("[%3d/%d] %s  %-10s  %s".format(done, total, site.displayId, result.status.label, describeTail(site)))
    }

    fun cleanupFailed(path: Path, error: Exception) = line("WARNING: could not delete worker directory $path ($error); delete it manually.")

    fun summary(results: List<MutantResult>, uncovered: List<MutationSite>) {
        line()
        line("=== Summary ===")
        val viable = results.filter { it.status != MutantStatus.NOT_VIABLE }
        val killed = viable.count { it.status == MutantStatus.KILLED || it.status == MutantStatus.TIMEOUT }
        if (viable.isEmpty()) {
            line("No covered mutations to test.")
        } else {
            line("%d/%d mutants killed (%.1f%%)".format(killed, viable.size, 100.0 * killed / viable.size))
        }
        val notViable = results.size - viable.size
        if (notViable > 0) line("$notViable mutants did not compile and were not counted")
        if (uncovered.isNotEmpty()) line("${uncovered.size} uncovered mutations remain")
        val survivors = results.filter { it.status == MutantStatus.SURVIVED }
        if (survivors.isNotEmpty()) {
            line("Survivors:")
            survivors.forEach { line("  ${describe(it.site)}") }
        }
    }

    private fun describe(site: MutationSite): String = "${site.displayId}  ${describeTail(site)}"

    private fun describeTail(site: MutationSite): String = "${site.line}:${site.column}  ${site.description}  [${site.mutationId}]"
}

data class HeaderCounts(
    val total: Int,
    val covered: Int,
    val uncovered: Int,
    val changed: Int,
    val coverageEnabled: Boolean,
    val snapshotExists: Boolean,
    val moduleHashChanged: Boolean?,
    val filter: String?,
)
