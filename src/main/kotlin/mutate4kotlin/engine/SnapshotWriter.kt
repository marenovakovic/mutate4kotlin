package mutate4kotlin.engine

import mutate4kotlin.snapshot.LegacyManifest
import mutate4kotlin.snapshot.Outcome
import mutate4kotlin.snapshot.SnapshotBuilder
import mutate4kotlin.snapshot.SnapshotInput
import java.nio.file.Files
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

object SnapshotWriter {
    fun persist(context: SourceContext, runOutcomes: Map<String, Outcome>) {
        val analysis = context.analysis
        val snapshot = SnapshotBuilder.build(
            SnapshotInput(
                source = context.store.relativeSource(context.source),
                testedAt = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                moduleHash = analysis.moduleHash,
                formIds = analysis.forms.map { it.id },
                formHashes = analysis.formHashes,
                sites = analysis.sites,
                prior = context.prior,
                runOutcomes = runOutcomes,
            ),
        )
        context.store.write(context.source, snapshot)
        val current = Files.readString(context.source)
        if (current == context.text) LegacyManifest.strip(current)?.let { Files.writeString(context.source, it) }
    }
}
