package mutate4kotlin.engine

import mutate4kotlin.cli.Options
import mutate4kotlin.coverage.CoverageLoader
import mutate4kotlin.coverage.CoverageOutcome
import mutate4kotlin.coverage.CoverageSplit
import mutate4kotlin.coverage.SiteCoverage
import mutate4kotlin.exec.MutantStatus
import mutate4kotlin.exec.ProcessRunner
import mutate4kotlin.exec.WorkerEvents
import mutate4kotlin.exec.WorkerPool
import mutate4kotlin.project.CommandPlan
import mutate4kotlin.report.HeaderCounts
import mutate4kotlin.report.Reporter
import mutate4kotlin.snapshot.Outcome
import kotlin.io.path.name

class MutationRun(
    private val runner: ProcessRunner,
    private val reporter: Reporter,
    private val defaultWorkers: Int,
) {
    fun run(options: Options, context: SourceContext): ExitStatus {
        val sites = context.analysis.sites
        if (options.mutation != null && sites.none { Selection.matchesMutation(it, options.mutation) }) {
            reporter.error("No mutation matches ${options.mutation}. Run --scan to list the mutations in this file.")
            return ExitStatus.CONFIGURATION_ERROR
        }
        val differential = Selection.differential(options, context.prior != null)
        val candidates = if (differential) context.changedSites() else sites
        if (differential && candidates.isEmpty()) return noChanges(context)
        val plan = CommandPlan.resolve(
            context.layout,
            options.testCommand,
            options.coverageCommand,
            options.coverageReport?.let { context.layout.root.resolve(it).normalize() },
            options.noCoverage,
            options.variant,
        )
        reporter.line("=== Mutation Testing: ${context.displayPath} ===")
        reporter.line("Baseline: ${plan.test.display}")
        val baseline = runner.run(plan.test, context.layout.root)
        if (!baseline.passed) {
            reporter.line(baseline.tail())
            reporter.line("Baseline FAIL - tests do not pass without mutations. Aborting.")
            return ExitStatus.BASELINE_FAILED
        }
        reporter.line("Baseline PASS (%.1fs)".format(baseline.durationMillis / 1000.0))
        val split = when (val coverage = CoverageLoader(runner).load(plan, context.layout.root, options.reuseCoverage)) {
            is CoverageOutcome.Failed -> {
                coverage.output?.let(reporter::line)
                reporter.error(coverage.message)
                return ExitStatus.CONFIGURATION_ERROR
            }
            CoverageOutcome.Disabled -> {
                reporter.line("Coverage disabled; running mutations without coverage filtering.")
                CoverageSplit(candidates, emptyList())
            }
            is CoverageOutcome.Ready -> {
                reporter.line(coverage.message)
                val lines = coverage.report.linesFor(context.analysis.source.packageName, context.source.name)
                if (lines == null) reporter.line("WARNING: ${context.displayPath} is not in the coverage report ${plan.coverageReport}; every mutation is uncovered.")
                SiteCoverage.split(candidates, lines)
            }
        }
        return execute(options, context, plan, split, candidates.size, coverageEnabled = plan.coverage != null)
    }

    private fun execute(
        options: Options,
        context: SourceContext,
        plan: CommandPlan,
        split: CoverageSplit,
        changed: Int,
        coverageEnabled: Boolean,
    ): ExitStatus {
        val toRun = Selection.scope(split.covered, options)
        val uncovered = Selection.scope(split.uncovered, options)
        reporter.header(
            context.prior?.testedAt,
            HeaderCounts(
                total = context.analysis.sites.size,
                covered = split.covered.size,
                uncovered = split.uncovered.size,
                changed = changed,
                coverageEnabled = coverageEnabled,
                snapshotExists = context.snapshotExists,
                moduleHashChanged = context.prior?.moduleHash?.let { it != context.analysis.moduleHash },
                filter = Selection.filterDescription(options, toRun.size + uncovered.size),
            ),
            options.mutationWarning,
        )
        reporter.uncovered(uncovered)
        val uncoveredOutcomes = uncovered.associate { it.mutationId to Outcome.UNCOVERED }
        if (toRun.isEmpty()) {
            SnapshotWriter.persist(context, uncoveredOutcomes)
            reporter.summary(emptyList(), uncovered)
            return if (uncovered.isEmpty()) ExitStatus.PASSED else ExitStatus.UNCOVERED
        }
        val workers = minOf(toRun.size, options.maxWorkers ?: defaultWorkers)
        reporter.start(toRun.size, workers)
        val results = WorkerPool(runner, WorkerEvents(reporter::warmedUp, reporter::retrying, reporter::progress, reporter::cleanupFailed)).run(
            context.layout.root,
            context.sourceRelative,
            context.analysis.source.text,
            toRun,
            workers,
            plan.test,
            options.timeoutFactor,
        )
        SnapshotWriter.persist(context, uncoveredOutcomes + results.associate { it.site.mutationId to outcomeOf(it.status) })
        reporter.summary(results, uncovered)
        return when {
            results.any { it.status == MutantStatus.SURVIVED } -> ExitStatus.SURVIVORS
            uncovered.isNotEmpty() -> ExitStatus.UNCOVERED
            else -> ExitStatus.PASSED
        }
    }

    private fun noChanges(context: SourceContext): ExitStatus {
        if (context.prior?.moduleHash != context.analysis.moduleHash || !context.snapshotExists) {
            SnapshotWriter.persist(context, emptyMap())
        }
        reporter.line("=== Mutation Testing: ${context.displayPath} ===")
        val since = context.prior?.testedAt?.let { "the mutation run at $it" } ?: "the results carried over from a file split"
        reporter.line("No changes since $since.")
        reporter.line("No mutations to test.")
        return ExitStatus.NO_CHANGES
    }

    private fun outcomeOf(status: MutantStatus): Outcome = when (status) {
        MutantStatus.KILLED, MutantStatus.TIMEOUT -> Outcome.KILLED
        MutantStatus.SURVIVED -> Outcome.SURVIVED
        MutantStatus.NOT_VIABLE -> Outcome.NOT_VIABLE
    }

}
