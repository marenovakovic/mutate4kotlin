package mutate4kotlin.engine

import mutate4kotlin.support.FakeProject
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MutationRunTest {
    @TempDir
    lateinit var dir: Path
    private lateinit var project: FakeProject
    private val snapshot = ".metrics/mutate/src/main/kotlin/demo/Calc.json"

    @BeforeTest
    fun setUp() {
        project = FakeProject(dir)
    }

    private fun assertRun(expected: Int, vararg args: String) {
        val code = project.run(*args)
        assertEquals(expected, code, project.output)
    }

    @Test
    fun `all killed passes, writes the snapshot, then has nothing to do`() {
        assertRun(0)
        assertTrue(project.output.contains("3/3 mutants killed (100.0%)"))
        assertTrue(project.read(snapshot).contains("\"fun:demo#neg(Boolean)/conditional.remove-negation/1\": \"killed\""))
        assertFalse(Files.exists(dir.resolve("build/mutate4kotlin")))
        assertRun(0)
        assertTrue(project.output.contains("No mutations to test."))
    }

    @Test
    fun `survivors exit 3 and are retried after the tests improve`() {
        project.check("grep -q 'Int = a + b\$' \$file")
        assertRun(3)
        assertTrue(project.output.contains("Survivors:\n  M003"))
        project.killEverything()
        assertRun(0)
        assertTrue(project.output.contains("Running 1 mutants"))
    }

    @Test
    fun `uncovered mutants exit 3 and are recorded as uncovered`() {
        project.coverLines(3)
        assertRun(3)
        assertTrue(project.output.contains("Coverage Gaps (1 mutations on uncovered lines)"))
        assertTrue(project.read(snapshot).contains("\"uncovered\""))
        assertRun(3)
        project.coverLines(3, 5)
        assertRun(0)
    }

    @Test
    fun `a file missing from the coverage report is entirely uncovered`() {
        project.write("coverage.xml", mutate4kotlin.support.koverXml("other", "Calc.kt", mapOf(3 to 1)))
        assertRun(3)
        assertTrue(project.output.contains("is not in the coverage report"))
    }

    @Test
    fun `compile errors are not viable and do not count as killed`() {
        project.check("if grep -q 'a - b' \$file; then echo 'e: file:///Calc.kt:3:1 boom'; exit 1; fi\ngrep -q 'Int = a + b\$' \$file && grep -q 'Boolean = !x\$' \$file")
        assertRun(0)
        assertTrue(project.output.contains("NOT-VIABLE"))
        assertTrue(project.output.contains("2/2 mutants killed"))
        assertTrue(project.read(snapshot).contains("\"not-viable\""))
    }

    @Test
    fun `baseline failures exit 2`() {
        project.check("exit 1")
        assertRun(2)
        assertFalse(project.exists(snapshot))
    }

    @Test
    fun `coverage failures exit 1 and leave no snapshot`() {
        project.write("fail-coverage", "")
        assertRun(1)
        assertTrue(project.output.contains("coverage broke"))
        assertFalse(project.exists(snapshot))
    }

    @Test
    fun `a worker copy that cannot pass the baseline is a configuration error`() {
        project.check("case \"\$(pwd)\" in *worker-*) echo 'not in settings'; exit 1 ;; esac\nexit 0")
        assertRun(1)
        assertTrue(project.output.contains("The unmutated tests fail inside a worker copy"))
        assertFalse(project.exists(snapshot))
    }

    @Test
    fun `missing gradle wrapper is a configuration error`() {
        Files.delete(dir.resolve("gradlew"))
        assertRun(1)
        assertTrue(project.output.contains("No executable Gradle wrapper"))
    }

    @Test
    fun `reuse without a report fails`() {
        assertRun(1, "--reuse-coverage")
        assertTrue(project.output.contains("does not exist"))
    }

    @Test
    fun `lines restrict the run and the snapshot`() {
        project.check("grep -q 'Int = a + b\$' \$file")
        assertRun(3, "--lines", "5")
        assertTrue(project.output.contains("Filtering to lines 5 -> 1 mutation(s) to test."))
        val written = project.read(snapshot)
        assertFalse(written.contains("fun:demo#add"))
        project.killEverything()
        assertRun(0)
        assertTrue(project.output.contains("Running 3 mutants"))
    }

    @Test
    fun `mutation selects one mutant by display or persistent id`() {
        assertRun(0, "--mutation", "M002")
        assertTrue(project.output.contains("Running 1 mutants"))
        assertRun(0, "--mutation", "fun:demo#neg(Boolean)/conditional.remove-negation/1")
        assertTrue(project.output.contains("M003  KILLED"))
        assertRun(1, "--mutation", "M999")
    }

    @Test
    fun `differential runs retest only changed forms and mutate-all retests everything`() {
        assertRun(0)
        project.write(project.source, project.read(project.source).replace("fun neg(x: Boolean): Boolean = !x", "fun neg(x: Boolean): Boolean = !x && true"))
        project.check("grep -q 'Int = a + b\$' \$file && grep -q 'Boolean = !x && true\$' \$file")
        assertRun(0)
        assertTrue(project.output.contains("Changed mutation sites: 4"), project.output)
        assertRun(0, "--mutate-all")
        assertTrue(project.output.contains("Running 6 mutants"))
    }

    @Test
    fun `no coverage runs every mutant`() {
        project.coverLines()
        assertRun(0, "--no-coverage")
        assertTrue(project.output.contains("Coverage disabled"))
    }

    @Test
    fun `scan and update manifest do not run gradle`() {
        assertRun(0, "--scan")
        assertTrue(project.output.contains("Found 3 mutation sites.\nChanged mutation sites: 3"))
        assertRun(0, "--update-manifest")
        assertRun(0, "--scan")
        assertTrue(project.output.contains("Changed mutation sites: 0"))
        assertFalse(project.exists("invocations.log"))
    }

    @Test
    fun `invalid usage exits 1`() {
        assertEquals(1, project.run("--max-workers", "0"))
        assertEquals(1, mutate4kotlin.cli.Cli(java.io.PrintStream(java.io.ByteArrayOutputStream()), dir).run(listOf("missing.kt")))
    }
}
