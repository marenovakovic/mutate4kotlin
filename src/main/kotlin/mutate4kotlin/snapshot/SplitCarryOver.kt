package mutate4kotlin.snapshot

import java.nio.file.Path

class SplitCarryOver(
    private val store: SnapshotStore,
    private val currentFormsOf: (Path) -> Map<String, String>?,
) {
    fun augment(source: Path, prior: PriorState?, formHashes: Map<String, String>): PriorState? {
        val missing = formHashes.filterKeys { prior?.formHashes?.containsKey(it) != true }
        if (missing.isEmpty()) return prior
        val carriedHashes = mutableMapOf<String, String>()
        val carriedOutcomes = mutableMapOf<String, Outcome>()
        for (path in store.others(source)) {
            if (carriedHashes.keys.containsAll(missing.keys)) break
            val snapshot = store.readFile(path) ?: continue
            val pending = missing.filterKeys { it !in carriedHashes }
            for ((id, outcomes) in donations(snapshot, pending)) {
                carriedHashes[id] = pending.getValue(id)
                carriedOutcomes.putAll(outcomes)
            }
        }
        if (carriedHashes.isEmpty()) return prior
        val base = prior ?: PriorState(emptyMap(), emptyMap(), null, null, emptyList())
        return base.copy(
            formHashes = base.formHashes + carriedHashes,
            outcomes = base.outcomes + carriedOutcomes,
            carriedFormIds = base.carriedFormIds + carriedHashes.keys,
        )
    }

    private fun donations(snapshot: Snapshot, pending: Map<String, String>): Map<String, Map<String, Outcome>> {
        val donated = mutableMapOf<String, Map<String, Outcome>>()
        snapshot.departed.filter { pending[it.id] == it.hash }.forEach { donated[it.id] = it.outcomes }
        val live = snapshot.forms.filter { pending[it.id] == it.hash && it.id !in donated }
        if (live.isNotEmpty()) {
            val stillThere = currentFormsOf(store.sourceOf(snapshot)).orEmpty()
            live.filter { stillThere[it.id] != it.hash }
                .forEach { donated[it.id] = PriorState.outcomesOf(it.id, snapshot.outcomes) }
        }
        return donated
    }
}
