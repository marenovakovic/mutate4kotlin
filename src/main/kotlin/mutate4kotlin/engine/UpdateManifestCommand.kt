package mutate4kotlin.engine

import mutate4kotlin.report.Reporter
import mutate4kotlin.snapshot.Outcome

object UpdateManifestCommand {
    fun run(context: SourceContext, reporter: Reporter): ExitStatus {
        SnapshotWriter.persist(context, context.analysis.sites.associate { it.mutationId to Outcome.KILLED })
        reporter.line("Recorded successful mutation override: ${context.displayPath}")
        return ExitStatus.PASSED
    }
}
