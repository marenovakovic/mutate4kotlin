package mutate4kotlin.exec

data class CommandResult(
    val exitCode: Int,
    val output: String,
    val durationMillis: Long,
    val timedOut: Boolean,
) {
    val passed: Boolean get() = exitCode == 0 && !timedOut

    fun tail(lines: Int = 60): String = output.lines().takeLast(lines).joinToString("\n")
}
