package mutate4kotlin.snapshot

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Outcome {
    @SerialName("killed") KILLED,
    @SerialName("survived") SURVIVED,
    @SerialName("uncovered") UNCOVERED,
    @SerialName("not-viable") NOT_VIABLE,
    ;

    val settled: Boolean get() = this == KILLED || this == NOT_VIABLE
}

@Serializable
data class FormRecord(
    val id: String,
    val hash: String,
    val killed: Int = 0,
    val survived: Int = 0,
    val uncovered: Int = 0,
    val notViable: Int = 0,
)

@Serializable
data class DepartedForm(
    val id: String,
    val hash: String,
    val outcomes: Map<String, Outcome> = emptyMap(),
)

@Serializable
data class Snapshot(
    val version: Int,
    val tool: String,
    val rulesVersion: String,
    val source: String,
    val testedAt: String,
    val moduleHash: String,
    val forms: List<FormRecord> = emptyList(),
    val outcomes: Map<String, Outcome> = emptyMap(),
    val departed: List<DepartedForm> = emptyList(),
) {
    companion object {
        const val CURRENT_VERSION = 1
        const val TOOL = "mutate4kotlin"
    }
}
