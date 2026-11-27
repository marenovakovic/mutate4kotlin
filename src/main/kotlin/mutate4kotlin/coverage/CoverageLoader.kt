package mutate4kotlin.coverage

import mutate4kotlin.exec.ProcessRunner
import mutate4kotlin.exec.ProjectFiles
import mutate4kotlin.project.CommandPlan
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.io.path.isRegularFile

class CoverageLoader(private val runner: ProcessRunner) {
    fun load(plan: CommandPlan, root: Path, reuse: Boolean): CoverageOutcome {
        val command = plan.coverage ?: return CoverageOutcome.Disabled
        val report = plan.coverageReport ?: return CoverageOutcome.Disabled
        val expected = Provenance(command.display, plan.test.display)
        val exists = report.isRegularFile()
        val stale = !exists || Files.getLastModifiedTime(report).toMillis() < ProjectFiles.newestModification(root)
        val matches = Provenance.read(report) == expected
        if (reuse) return reuse(report, exists, stale, matches)
        if (exists && !stale && matches) return parsed(report, "Using fresh coverage from $report (generated ${generatedAt(report)}).")
        return regenerate(plan, root, report, expected)
    }

    private fun reuse(report: Path, exists: Boolean, stale: Boolean, matches: Boolean): CoverageOutcome = when {
        !exists -> CoverageOutcome.Failed("--reuse-coverage was requested, but $report does not exist. Run once without --reuse-coverage to generate it.")
        !matches -> CoverageOutcome.Failed("--reuse-coverage was requested, but $report was generated for a different or unknown test profile. Run without --reuse-coverage to regenerate it.")
        stale -> parsed(report, "Reusing stale coverage from $report (generated ${generatedAt(report)}); project files changed since it was generated.")
        else -> parsed(report, "Reusing fresh coverage from $report (generated ${generatedAt(report)}).")
    }

    private fun regenerate(plan: CommandPlan, root: Path, report: Path, expected: Provenance): CoverageOutcome {
        val command = plan.coverage!!
        val backup = report.resolveSibling("${report.fileName}.previous")
        val provenance = Provenance.pathFor(report)
        val provenanceBackup = provenance.resolveSibling("${provenance.fileName}.previous")
        moveIfPresent(report, backup)
        moveIfPresent(provenance, provenanceBackup)
        val result = runner.run(command, root)
        val outcome = when {
            !result.passed -> CoverageOutcome.Failed(
                "Coverage command failed with exit ${result.exitCode}: ${command.display}. Apply Kover to the module, or pass --coverage-command with --coverage-report, or --no-coverage.",
                result.tail(),
            )
            !report.isRegularFile() -> CoverageOutcome.Failed("Coverage command succeeded but did not write $report. Pass --coverage-report with the Kover XML path.", result.tail())
            else -> parsed(report, "Generated coverage with ${command.display} at ${generatedAt(report)}.")
        }
        if (outcome is CoverageOutcome.Ready) {
            Provenance.write(report, expected)
            Files.deleteIfExists(backup)
            Files.deleteIfExists(provenanceBackup)
        } else {
            moveIfPresent(backup, report)
            moveIfPresent(provenanceBackup, provenance)
        }
        return outcome
    }

    private fun moveIfPresent(from: Path, to: Path) {
        if (Files.exists(from)) Files.move(from, to, StandardCopyOption.REPLACE_EXISTING)
    }

    private fun parsed(report: Path, message: String): CoverageOutcome = try {
        CoverageOutcome.Ready(KoverReport.parse(report), message)
    } catch (error: Exception) {
        CoverageOutcome.Failed("Coverage report $report is not valid Kover XML: ${error.message}")
    }

    private fun generatedAt(report: Path): String =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
            .format(Instant.ofEpochMilli(Files.getLastModifiedTime(report).toMillis()).atZone(ZoneId.systemDefault()))
}
