package mutate4kotlin.engine

import mutate4kotlin.mutation.Analysis
import mutate4kotlin.project.BuildLayout
import mutate4kotlin.project.ConfigurationException
import mutate4kotlin.snapshot.PriorState
import mutate4kotlin.snapshot.RetryPolicy
import mutate4kotlin.snapshot.SnapshotStore
import mutate4kotlin.snapshot.SplitCarryOver
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.io.path.name

class SourceContext(
    val displayPath: String,
    val source: Path,
    val layout: BuildLayout,
    val store: SnapshotStore,
    val text: String,
    val analysis: Analysis,
    val prior: PriorState?,
    val snapshotExists: Boolean,
) {
    val sourceRelative: Path get() = layout.root.relativize(source)

    fun changedSites() = RetryPolicy.sitesToRetry(analysis.sites, analysis.formHashes, prior)

    companion object {
        fun load(sourcePath: String, workingDirectory: Path): SourceContext {
            val source = workingDirectory.resolve(sourcePath).toAbsolutePath().normalize()
            if (!source.isRegularFile()) throw ConfigurationException("Source file not found: $sourcePath")
            if (!source.name.endsWith(".kt")) throw ConfigurationException("Source file must be a Kotlin .kt file: $sourcePath")
            val layout = BuildLayout.locate(source, workingDirectory.toAbsolutePath().normalize())
            if (!source.startsWith(layout.root)) throw ConfigurationException("Source file $sourcePath is outside the build root ${layout.root}")
            val store = SnapshotStore(layout.root)
            val text = Files.readString(source)
            val analysis = Analysis.of(source.name, text)
            val snapshot = store.read(source)
            val carryOver = SplitCarryOver(store) { path -> formsOf(path) }
            val prior = carryOver.augment(source, snapshot?.let(PriorState::of), analysis.formHashes)
            return SourceContext(sourcePath, source, layout, store, text, analysis, prior, snapshot != null)
        }

        private fun formsOf(path: Path): Map<String, String>? {
            if (!path.isRegularFile()) return null
            return try {
                Analysis.of(path.name, Files.readString(path)).formHashes
            } catch (_: Exception) {
                null
            }
        }
    }
}
