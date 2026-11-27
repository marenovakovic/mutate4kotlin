package mutate4kotlin.coverage

sealed interface CoverageOutcome {
    data object Disabled : CoverageOutcome
    data class Ready(val report: KoverReport, val message: String) : CoverageOutcome
    data class Failed(val message: String, val output: String? = null) : CoverageOutcome
}
