package mutate4kotlin.project

import java.nio.file.Path

data class CommandPlan(
    val test: Command,
    val coverage: Command?,
    val coverageReport: Path?,
) {
    companion object {
        fun resolve(
            layout: BuildLayout,
            testCommand: String?,
            coverageCommand: String?,
            coverageReport: Path?,
            noCoverage: Boolean,
            variant: String?,
        ): CommandPlan {
            val android = layout.android || variant != null
            val suffix = if (android) (variant ?: "debug").replaceFirstChar { it.uppercase() } else ""
            val test = testCommand?.let(Command::shell)
                ?: gradle(layout, listOf(if (android) "test${suffix}UnitTest" else "test"))
            if (noCoverage) return CommandPlan(test, null, null)
            val coverage = coverageCommand?.let(Command::shell)
                ?: gradle(layout, listOf(if (android) "test${suffix}UnitTest" else "test", "koverXmlReport$suffix"))
            val report = coverageReport ?: layout.moduleDir.resolve("build/reports/kover/report$suffix.xml")
            return CommandPlan(test, coverage, report)
        }

        private fun gradle(layout: BuildLayout, tasks: List<String>): Command {
            val wrapper = layout.wrapper ?: throw ConfigurationException(
                if (layout.gradle) {
                    "No executable Gradle wrapper at ${layout.root.resolve("gradlew")}. Add the wrapper or pass --test-command with --coverage-command or --no-coverage."
                } else {
                    "No Gradle build found for the source file. Pass --test-command with --coverage-command and --coverage-report, or --no-coverage."
                },
            )
            val argv = listOf(wrapper.toString(), "--console=plain", "--build-cache") + tasks.map(layout::taskPath)
            return Command.of(argv, (listOf("./gradlew") + argv.drop(1)).joinToString(" "))
        }
    }
}
