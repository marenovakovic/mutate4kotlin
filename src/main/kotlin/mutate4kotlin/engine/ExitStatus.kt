package mutate4kotlin.engine

enum class ExitStatus(val code: Int) {
    PASSED(0),
    NO_CHANGES(0),
    CONFIGURATION_ERROR(1),
    BASELINE_FAILED(2),
    SURVIVORS(3),
    UNCOVERED(3),
    ENGINE_ERROR(4),
}
