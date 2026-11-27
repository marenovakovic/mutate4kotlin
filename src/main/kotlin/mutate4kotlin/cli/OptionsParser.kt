package mutate4kotlin.cli

object OptionsParser {
    private val flags = setOf("--scan", "--update-manifest", "--since-last-run", "--mutate-all", "--no-coverage", "--reuse-coverage")
    private val valued = setOf(
        "--lines", "--mutation", "--mutation-warning", "--timeout-factor", "--max-workers",
        "--test-command", "--coverage-command", "--coverage-report", "--variant",
    )
    private val execution = listOf(
        "--lines", "--mutation", "--since-last-run", "--mutate-all", "--timeout-factor", "--max-workers", "--test-command",
        "--coverage-command", "--coverage-report", "--no-coverage", "--reuse-coverage", "--variant",
    )
    private val exclusive = listOf("--lines", "--mutation", "--since-last-run", "--mutate-all")

    fun parse(args: List<String>): ParseResult {
        if ("--help" in args || "-h" in args) return ParseResult.Help
        val seen = linkedMapOf<String, String>()
        val positional = mutableListOf<String>()
        var index = 0
        while (index < args.size) {
            val arg = args[index]
            when {
                arg in flags -> seen[arg] = "true"
                arg in valued -> {
                    val value = args.getOrNull(index + 1)
                    if (value == null || value.isBlank()) return invalid("Missing value for $arg.")
                    seen[arg] = value
                    index++
                }
                arg.startsWith("--") -> return invalid("Unknown option: $arg")
                else -> positional += arg
            }
            index++
        }
        if (positional.isEmpty()) return invalid("Missing source file argument.")
        if (positional.size > 1) return invalid("Unexpected extra argument: ${positional[1]}")
        return conflict(seen.keys)?.let(::invalid) ?: build(positional.single(), seen)
    }

    private fun conflict(keys: Set<String>): String? {
        for (mode in listOf("--scan", "--update-manifest")) {
            if (mode !in keys) continue
            val other = (listOf("--scan", "--update-manifest") - mode).firstOrNull { it in keys }
            if (other != null) return "Cannot combine $mode with $other."
            execution.firstOrNull { it in keys }?.let { return "Cannot combine $mode with $it." }
        }
        val selectors = exclusive.filter { it in keys }
        if (selectors.size > 1) return "Cannot combine ${selectors[0]} with ${selectors[1]}."
        if ("--no-coverage" in keys) {
            listOf("--reuse-coverage", "--coverage-command", "--coverage-report").firstOrNull { it in keys }
                ?.let { return "Cannot combine --no-coverage with $it." }
        }
        if ("--reuse-coverage" in keys && "--coverage-command" in keys) return "Cannot combine --reuse-coverage with --coverage-command."
        if ("--test-command" in keys && "--coverage-command" !in keys && "--no-coverage" !in keys && "--reuse-coverage" !in keys) {
            return "A custom --test-command requires --coverage-command, --reuse-coverage, or --no-coverage so coverage cannot silently use a different test population."
        }
        return null
    }

    private fun build(source: String, seen: Map<String, String>): ParseResult {
        val lines = seen["--lines"]?.let { parseLines(it) ?: return invalid("Invalid value for --lines. Expected comma-separated positive integers.") }
        fun positive(name: String, default: Int?): Int? {
            val raw = seen[name] ?: return default
            return raw.toIntOrNull()?.takeIf { it > 0 } ?: throw InvalidValue("Invalid value for $name. Expected a positive integer.")
        }
        return try {
            ParseResult.Valid(
                Options(
                    sourcePath = source,
                    scan = "--scan" in seen,
                    updateManifest = "--update-manifest" in seen,
                    lines = lines,
                    mutation = seen["--mutation"],
                    sinceLastRun = "--since-last-run" in seen,
                    mutateAll = "--mutate-all" in seen,
                    mutationWarning = positive("--mutation-warning", 100)!!,
                    timeoutFactor = positive("--timeout-factor", 10)!!,
                    maxWorkers = positive("--max-workers", null),
                    testCommand = seen["--test-command"],
                    coverageCommand = seen["--coverage-command"],
                    coverageReport = seen["--coverage-report"],
                    noCoverage = "--no-coverage" in seen,
                    reuseCoverage = "--reuse-coverage" in seen,
                    variant = seen["--variant"],
                ),
            )
        } catch (error: InvalidValue) {
            invalid(error.message!!)
        }
    }

    private fun parseLines(value: String): Set<Int>? {
        val parsed = value.split(',').map { it.trim().toIntOrNull() }
        return if (parsed.all { it != null && it > 0 }) parsed.filterNotNull().toSet() else null
    }

    private fun invalid(message: String): ParseResult = ParseResult.Invalid(message)

    private class InvalidValue(message: String) : RuntimeException(message)
}
