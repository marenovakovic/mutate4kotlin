package mutate4kotlin.cli

object Usage {
    val text = """
        Usage: mutate4kotlin <source-file.kt> [options]
           or: bb mutate4kotlin <source-file.kt> [options]

        Options:
          --scan                   Report mutation counts without running tests or coverage
          --update-manifest        Record every current mutant as killed (human override)
          --lines L1,L2,...        Run only mutations on these source lines
          --mutation ID            Run one mutation by M-number or persistent mutation ID
          --since-last-run         Retry survivors, uncovered, and new or changed forms (default with a snapshot)
          --mutate-all             Run every covered mutation even if a snapshot exists
          --mutation-warning N     Warn when more than N mutations are found (default 100)
          --timeout-factor N       Mutant timeout as a multiple of the worker baseline (default 10)
          --max-workers N          Limit parallel workers to N (default: half the CPUs)
          --test-command CMD       Shell command for the baseline and every mutant (run in the build root)
          --coverage-command CMD   Shell command that writes the Kover XML report
          --coverage-report PATH   Kover XML report to read (default: <module>/build/reports/kover/report[Variant].xml)
          --no-coverage            Run every selected mutant without coverage filtering
          --reuse-coverage         Reuse the existing coverage report without regenerating it
          --variant NAME           Android build variant for the default commands (default debug)
          --help                   Print this help and exit

        Rules:
          A custom --test-command requires --coverage-command or --no-coverage.
          --scan and --update-manifest cannot be combined with execution options.
          Snapshots are written to .metrics/mutate/ under the build root and must not be edited by hand.

        Exit status: 0 passed or nothing to test, 1 usage or configuration error,
        2 baseline tests failed, 3 survivors or uncovered mutants remain, 4 internal engine error.
    """.trimIndent()
}
