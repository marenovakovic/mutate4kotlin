# mutate4kotlin

Mutation testing for Kotlin projects built with Gradle, including multi-module Android builds.
It discovers mutation sites in one source file, applies each mutant in an isolated copy of the build, runs the module's tests, and reports killed, surviving, uncovered, and non-viable mutants.
Its behavior follows [clj-mutate](https://github.com/unclebob/clj-mutate): differential runs by default, a sidecar snapshot under `.metrics/mutate/`, coverage filtering, and the same exit statuses.

## Requirements

- Java 21 or newer on `PATH` (or `JAVA_HOME`).
- A Gradle build with an executable `gradlew` at its root, unless you pass your own commands.
- The [Kover](https://github.com/Kotlin/kotlinx-kover) plugin applied to the module under test, unless you pass `--no-coverage`.

## Installation

Clone the repository and run the tool through its Babashka task from the project you want to measure:

```bash
git clone <mutate4kotlin repository> ~/tools/mutate4kotlin
cd ~/work/my-project
bb --config ~/tools/mutate4kotlin/bb.edn mutate4kotlin app/src/main/kotlin/com/example/Foo.kt --scan
```

The `mutate4kotlin` task in `bb.edn` delegates to `bin/mutate4kotlin`, which builds `build/libs/mutate4kotlin.jar` on first use (and whenever the tool sources change) and then runs it in the current directory.
You can also call `bin/mutate4kotlin` directly.
The task passes the tool's exit status through unchanged.

## Usage

```bash
mutate4kotlin <source-file.kt> [options]
```

| Option | Meaning |
| --- | --- |
| `--scan` | Report mutation counts and list every site without running Gradle |
| `--update-manifest` | Human override: record every current mutant as killed without running tests |
| `--lines L1,L2,...` | Run only mutations on these source lines |
| `--mutation ID` | Run one mutation by display id (`M007`) or persistent id |
| `--since-last-run` | Retry survivors, uncovered mutants, and new or changed forms (the default once a snapshot exists) |
| `--mutate-all` | Run every covered mutation even if a snapshot exists |
| `--mutation-warning N` | Warn when the file has more than N mutation sites (default 100) |
| `--timeout-factor N` | Mutant timeout as a multiple of the slowest worker run (default 10) |
| `--max-workers N` | Limit parallel workers to N (default: half the CPUs, never more than the mutants to run) |
| `--test-command CMD` | Shell command run from the build root for the baseline and every mutant |
| `--coverage-command CMD` | Shell command run from the build root that writes the Kover XML report |
| `--coverage-report PATH` | Kover XML report to read, relative to the build root |
| `--no-coverage` | Run every selected mutant without coverage filtering |
| `--reuse-coverage` | Reuse the existing report and its recorded profile without regenerating it |
| `--variant NAME` | Android build variant used by the default commands (default `debug`) |
| `--help` | Print usage and exit |

Option rules:

- `--scan` and `--update-manifest` cannot be combined with each other or with any execution option.
- `--lines`, `--mutation`, `--since-last-run`, and `--mutate-all` are mutually exclusive.
- `--no-coverage` cannot be combined with `--reuse-coverage`, `--coverage-command`, or `--coverage-report`.
- A custom `--test-command` requires `--coverage-command`, `--reuse-coverage`, or `--no-coverage`, so coverage can never silently describe a different test population.

### Recommended workflow

Mutate one file at a time.
Run `--scan` on changed files first; more than 100 sites is a hint that the file may mix several jobs.
Then run the file with a worker limit, cover every uncovered mutant, kill every survivor, and rerun until it exits 0.

```bash
mutate4kotlin feature/src/main/kotlin/com/example/Scoring.kt --scan
mutate4kotlin feature/src/main/kotlin/com/example/Scoring.kt --max-workers 4
```

Once a snapshot exists the run is differential: previously killed and non-viable mutants on unchanged forms are skipped, and survivors, uncovered mutants, and every site in a new or changed form are retried.
If nothing needs retrying, the run prints `No mutations to test` without starting Gradle.
Use `--mutate-all` before a release to verify the whole file.

## How a run works

1. The build root is the nearest directory above the source that contains `settings.gradle(.kts)`; the module is the nearest directory with `build.gradle(.kts)`.
   The module directory gives the Gradle project path, for example `libs/core` becomes `:libs:core`.
2. The default commands are run from the build root with the root wrapper.
   For a JVM module they are `./gradlew --console=plain --build-cache :mod:test` and `... :mod:test :mod:koverXmlReport`, reading `mod/build/reports/kover/report.xml`.
   For an Android module (detected from the `com.android.*` plugins) they are `:mod:testDebugUnitTest` and `:mod:koverXmlReportDebug`, reading `mod/build/reports/kover/reportDebug.xml`; `--variant release` switches all three to the release variant.
   There is no fallback to a global `gradle`.
3. The baseline test command must pass in the real project, otherwise the run exits 2.
4. Coverage is regenerated unless the report is newer than every project file and was produced by the same coverage and test commands.
   Coverage lookup uses the file's `package` declaration, not its directory.
   A site is covered when its line executed; lines without bytecode fall back to the enclosing statement, and declarations with no bytecode at all (such as `const val`) are run rather than reported as uncovered.
5. Each worker is a copy of the whole build root without build outputs, Gradle caches, IDE files, or `.metrics` (`.git` is linked, not copied).
   Every worker first runs the unmutated tests; if that fails the run stops with exit 1 instead of counting every mutant as killed.
6. Mutants run in parallel.
   A mutant is `KILLED` when the tests fail, `SURVIVED` when they pass, `TIMEOUT` (counted as killed) when it exceeds the timeout, and `NOT-VIABLE` when Kotlin or Java compilation fails.
   Non-viable mutants are excluded from the score and never fail a run.
   The timeout is the timeout factor times the slowest successful run so far (at least 20 seconds); mutants that timed out under a smaller budget are retried once with the final budget.
   On timeout the whole process tree, and any process still referencing the worker directory, is killed.
7. The snapshot is written and the worker directories are deleted.

## Mutation operators

| Category | Mutations |
| --- | --- |
| Arithmetic | `+` and `-`, `*` and `/`, `%` to `*`, `+=` and `-=`, `*=` and `/=`, `++` and `--`, `-x` to `x` |
| Comparison | `>` and `>=`, `<` and `<=` |
| Equality | `==` and `!=`, `===` and `!==` |
| Logic | `&&` and `||` |
| Boolean | `true` and `false` |
| Constant | `0` and `1`, `0L` and `1L` |
| Conditional | negate `if` conditions and subjectless `when` conditions, remove `!`, `takeIf` and `takeUnless` |
| Range | `..` and `..<`, `until` to `..` |
| Null safety | `a ?: b` to `b`, `a ?: b` to `a!!` |
| Return value | replace a returned value with the default of the declared return type (`0`, `0L`, `0.0`, `""`, `null`, `emptyList()`, `emptySet()`, `emptyMap()`, `emptySequence()`, or a negated Boolean) |
| Collection | `first` and `last`, `firstOrNull` and `lastOrNull`, `filter` and `filterNot`, `take` and `drop`, `takeLast` and `dropLast`, `takeWhile` and `dropWhile`, `all` and `any`, `none` to `any`, `sorted` and `sortedDescending`, `sortedBy` and `sortedByDescending` |
| Numeric | `min` and `max`, `minOf` and `maxOf`, `minOrNull` and `maxOrNull`, `minBy` and `maxBy`, `minByOrNull` and `maxByOrNull`, `coerceAtLeast` and `coerceAtMost` |
| Predicate | `isEmpty` and `isNotEmpty`, `isBlank` and `isNotBlank`, `startsWith` and `endsWith` |

Known-equivalent or duplicate mutants are suppressed:

- `+` on string operands and `+=` with a string right side.
- `x + 0`, `x - 0`, `x * 1`, and `x / 1`.
- Comparisons against `random()`, `nextDouble()`, or `nextFloat()`.
- Constants inside a collection literal picked with `.random()`.
- Boundary changes in `if (xs.size > n) xs.take(n) else xs` and the `subList(0, n)` form.
- The comparison, negation, and constant in `if (xs.size == 1) xs.first() else xs.random()`.
- Negating a condition that is already a negation, an equality, or a Boolean literal.
- Return-value mutants that would duplicate a literal mutant.
- Anything inside an annotation.
- Any mutant whose rendered source is identical to an earlier one.

## Mutation identities

Every mutant has a display id such as `M017` (file-global, by position) and a persistent id such as `fun:com.example.Checkout#total(List<Money>)/arithmetic.plus-to-minus/1`.
The persistent id is the form id, the rule id, and the occurrence of that rule inside the form.
Form ids never contain line numbers:

| Form | Id |
| --- | --- |
| Top-level function | `fun:com.example#format(Money)` |
| Extension function | `fun:com.example#String.shout()` |
| Member function | `fun:com.example.Box#get(Int)` |
| Property | `prop:com.example.Box#size` |
| Constructors | `ctor:com.example.Box#primary`, `ctor:com.example.Box#constructor(String)` |
| Initializer block | `init:com.example.Box#1` |
| Enum entry | `entry:com.example.Color#RED` |
| Class-level code | `class:com.example.Box` |
| Everything else in the file | `file:Box.kt` |

Repeated identities get occurrence suffixes such as `fun:com.example#f()#2`.
Local functions, local classes, lambdas, and object literals belong to the enclosing form.
Each form hash is a SHA-256 of its tokens without whitespace and comments, so reformatting, comments, and moving code around do not invalidate results.

## Snapshots

Results live in `.metrics/mutate/` under the build root, never in the source file.
`app/src/main/kotlin/com/example/Foo.kt` maps to `.metrics/mutate/app/src/main/kotlin/com/example/Foo.json`.
Commit `.metrics/` in the project you measure, and never edit it by hand.

```json
{
    "version": 1,
    "tool": "mutate4kotlin",
    "rulesVersion": "1",
    "source": "app/src/main/kotlin/com/example/Foo.kt",
    "testedAt": "2026-11-27T19:32:21.847909+01:00",
    "moduleHash": "c3238cfb...",
    "forms": [
        { "id": "fun:com.example#total(List<Money>)", "hash": "1e0fc16c...", "killed": 5, "survived": 1 }
    ],
    "outcomes": {
        "fun:com.example#total(List<Money>)/arithmetic.plus-to-minus/1": "killed"
    },
    "departed": [
        { "id": "fun:com.example#format(Money)", "hash": "90a62d6f...", "outcomes": { "fun:com.example#format(Money)/return.replace-return-value/1": "killed" } }
    ]
}
```

- `forms` lists each form with the hash it was last fully tested at, plus `killed`, `survived`, `uncovered`, and `notViable` counts (zero counts are omitted).
- `outcomes` maps persistent mutation ids to `killed`, `survived`, `uncovered`, or `not-viable`.
- `departed` remembers forms that left the file, so their results can follow them.
- A changed form only takes its new hash once every one of its mutants was evaluated, so `--lines` and `--mutation` runs never mark untested code as done.
- When a file is split, forms that arrive in the new file with the same id and hash take over the outcomes recorded for the old file, as long as the old file no longer contains them.
- `--update-manifest` records every current mutant as killed; use it only with authorization.
- A leftover embedded `/* mutate4kotlin-manifest ... */` block from older versions is removed from the source after the snapshot is written.

Coverage provenance is stored next to the report as `<report>.mutate4kotlin.json`.

## Exit statuses

| Status | Meaning |
| ---: | --- |
| `0` | All selected mutants were killed or not viable, nothing needed testing, or a scan or override succeeded |
| `1` | Invalid arguments, missing inputs, no Gradle wrapper, coverage failure, missing or mismatched reused coverage, or a worker copy that cannot pass the tests |
| `2` | The unmodified baseline tests failed |
| `3` | Survivors or in-scope uncovered mutants remain |
| `4` | Internal mutation-engine failure, such as a mutation target that no longer matches the source |

## Limitations

- Mutation sites are found syntactically; a mutant that does not type-check is reported as `NOT-VIABLE` after a compile attempt.
- Only the module's own tests run against its mutants by default; pass `--test-command` and `--coverage-command` to use a wider test population.
- Included builds outside the build root (`includeBuild("../shared")`) are not copied into workers.

## Development

```bash
./gradlew test             # unit and engine tests
./gradlew integrationTest  # end-to-end runs against real Gradle fixtures, including Android (needs ANDROID_HOME and network access on first run)
```

The fixture projects live in `src/integrationTest/fixtures/`.
