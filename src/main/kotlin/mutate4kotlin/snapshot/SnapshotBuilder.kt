package mutate4kotlin.snapshot

import mutate4kotlin.mutation.MutationSite
import mutate4kotlin.mutation.Rules
import java.util.TreeMap

class SnapshotInput(
    val source: String,
    val testedAt: String,
    val moduleHash: String,
    val formIds: List<String>,
    val formHashes: Map<String, String>,
    val sites: List<MutationSite>,
    val prior: PriorState?,
    val runOutcomes: Map<String, Outcome>,
)

object SnapshotBuilder {
    fun build(input: SnapshotInput): Snapshot {
        val sitesByForm = input.sites.groupBy { it.formId }
        val outcomes = TreeMap<String, Outcome>()
        val forms = input.formIds.mapNotNull { formId ->
            val formSites = sitesByForm[formId].orEmpty()
            val currentHash = input.formHashes.getValue(formId)
            val unchanged = input.prior?.isUnchanged(formId, currentHash) == true
            val complete = formSites.all { it.mutationId in input.runOutcomes }
            val recordedHash = when {
                unchanged || complete -> currentHash
                else -> input.prior?.formHashes?.get(formId)
            } ?: return@mapNotNull null
            val formOutcomes = if (unchanged || complete) outcomesFor(formSites, input, unchanged) else emptyMap()
            outcomes.putAll(formOutcomes)
            record(formId, recordedHash, formOutcomes.values)
        }
        return Snapshot(
            version = Snapshot.CURRENT_VERSION,
            tool = Snapshot.TOOL,
            rulesVersion = Rules.VERSION,
            source = input.source,
            testedAt = input.testedAt,
            moduleHash = input.moduleHash,
            forms = forms.sortedBy { it.id },
            outcomes = outcomes,
            departed = departed(input),
        )
    }

    private fun outcomesFor(sites: List<MutationSite>, input: SnapshotInput, unchanged: Boolean): Map<String, Outcome> =
        sites.mapNotNull { site ->
            val outcome = input.runOutcomes[site.mutationId] ?: input.prior?.outcomes?.get(site.mutationId)?.takeIf { unchanged }
            outcome?.let { site.mutationId to it }
        }.toMap()

    private fun record(formId: String, hash: String, outcomes: Collection<Outcome>): FormRecord = FormRecord(
        id = formId,
        hash = hash,
        killed = outcomes.count { it == Outcome.KILLED },
        survived = outcomes.count { it == Outcome.SURVIVED },
        uncovered = outcomes.count { it == Outcome.UNCOVERED },
        notViable = outcomes.count { it == Outcome.NOT_VIABLE },
    )

    private fun departed(input: SnapshotInput): List<DepartedForm> {
        val prior = input.prior ?: return emptyList()
        val current = input.formIds.toSet()
        val fromForms = prior.formHashes
            .filterKeys { it !in current && it !in prior.carriedFormIds }
            .map { (id, hash) -> DepartedForm(id, hash, TreeMap(PriorState.outcomesOf(id, prior.outcomes))) }
        val merged = (prior.departed + fromForms).associateBy { it.id }
        return merged.values.filter { it.id !in current }.sortedBy { it.id }
    }
}
