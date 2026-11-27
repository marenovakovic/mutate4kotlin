package mutate4kotlin.exec

enum class MutantStatus(val label: String) {
    KILLED("KILLED"),
    SURVIVED("SURVIVED"),
    TIMEOUT("TIMEOUT"),
    NOT_VIABLE("NOT-VIABLE"),
    ;

    companion object {
        private val compileFailures = listOf(
            Regex("""Execution failed for task '[^']*:(compile|ksp|kapt)\w*'"""),
            Regex("""Compilation error\. See log for more details"""),
            Regex("""Compilation failed; see the compiler error output"""),
            Regex("""(?m)^e: (file:|/)"""),
        )

        fun of(result: CommandResult): MutantStatus = when {
            result.timedOut -> TIMEOUT
            result.exitCode == 0 -> SURVIVED
            compileFailures.any { it.containsMatchIn(result.output) } -> NOT_VIABLE
            else -> KILLED
        }
    }
}
