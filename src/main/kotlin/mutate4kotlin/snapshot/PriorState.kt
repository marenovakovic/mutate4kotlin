package mutate4kotlin.snapshot

data class PriorState(
    val formHashes: Map<String, String>,
    val outcomes: Map<String, Outcome>,
    val testedAt: String?,
    val moduleHash: String?,
    val departed: List<DepartedForm>,
    val carriedFormIds: Set<String> = emptySet(),
) {
    fun isUnchanged(formId: String, currentHash: String?): Boolean =
        currentHash != null && formHashes[formId] == currentHash

    companion object {
        fun of(snapshot: Snapshot): PriorState = PriorState(
            formHashes = snapshot.forms.associate { it.id to it.hash },
            outcomes = snapshot.outcomes,
            testedAt = snapshot.testedAt,
            moduleHash = snapshot.moduleHash,
            departed = snapshot.departed,
        )

        fun outcomesOf(formId: String, outcomes: Map<String, Outcome>): Map<String, Outcome> =
            outcomes.filterKeys { it.startsWith("$formId/") }
    }
}
