package mutate4kotlin.engine

import mutate4kotlin.cli.Options
import mutate4kotlin.report.Reporter

object ScanCommand {
    fun run(options: Options, context: SourceContext, reporter: Reporter): ExitStatus {
        reporter.scan(context.displayPath, context.prior?.testedAt, context.analysis.sites, context.changedSites().size, options.mutationWarning)
        return ExitStatus.PASSED
    }
}
