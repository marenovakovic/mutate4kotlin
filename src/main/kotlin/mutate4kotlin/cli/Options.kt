package mutate4kotlin.cli

data class Options(
    val sourcePath: String,
    val scan: Boolean = false,
    val updateManifest: Boolean = false,
    val lines: Set<Int>? = null,
    val mutation: String? = null,
    val sinceLastRun: Boolean = false,
    val mutateAll: Boolean = false,
    val mutationWarning: Int = 100,
    val timeoutFactor: Int = 10,
    val maxWorkers: Int? = null,
    val testCommand: String? = null,
    val coverageCommand: String? = null,
    val coverageReport: String? = null,
    val noCoverage: Boolean = false,
    val reuseCoverage: Boolean = false,
    val variant: String? = null,
)

sealed interface ParseResult {
    data object Help : ParseResult
    data class Invalid(val message: String) : ParseResult
    data class Valid(val options: Options) : ParseResult
}
