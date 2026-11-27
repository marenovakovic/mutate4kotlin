package mutate4kotlin.coverage

import mutate4kotlin.exec.ProcessRunner
import mutate4kotlin.project.Command
import mutate4kotlin.project.CommandPlan
import mutate4kotlin.support.koverXml
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CoverageLoaderTest {
    @TempDir
    lateinit var root: Path
    private lateinit var report: Path
    private val loader = CoverageLoader(ProcessRunner())

    @BeforeTest
    fun setUp() {
        report = root.resolve("build/reports/kover/report.xml")
        Files.createDirectories(root.resolve("src"))
        Files.writeString(root.resolve("src/A.kt"), "fun a() = 1\n")
        Files.writeString(root.resolve("report.template"), koverXml("p", "A.kt", mapOf(1 to 1)))
        Files.writeString(root.resolve("settings.gradle.kts"), "")
        for (file in listOf("src/A.kt", "report.template", "settings.gradle.kts")) {
            Files.setLastModifiedTime(root.resolve(file), FileTime.fromMillis(System.currentTimeMillis() - 60_000))
        }
    }

    private fun plan(coverage: String) = CommandPlan(Command.shell("true"), Command.shell(coverage), report)

    private val writes = "mkdir -p build/reports/kover && echo ran >> build/runs.log && cp report.template build/reports/kover/report.xml"

    private fun runs(): Int = root.resolve("build/runs.log").let { if (Files.exists(it)) Files.readAllLines(it).size else 0 }

    @Test
    fun `generates then reuses fresh coverage for the same profile`() {
        val generated = assertIs<CoverageOutcome.Ready>(loader.load(plan(writes), root, reuse = false))
        assertTrue(generated.message.startsWith("Generated coverage"))
        assertEquals(mapOf(1 to LineRecord(1, 0)), generated.report.linesFor("p", "A.kt"))
        val fresh = assertIs<CoverageOutcome.Ready>(loader.load(plan(writes), root, reuse = false))
        assertTrue(fresh.message.startsWith("Using fresh coverage"))
        assertEquals(1, runs())
    }

    @Test
    fun `regenerates when sources change or the profile differs`() {
        loader.load(plan(writes), root, reuse = false)
        Files.writeString(root.resolve("src/A.kt"), "fun a() = 2\n")
        Files.setLastModifiedTime(root.resolve("src/A.kt"), FileTime.fromMillis(System.currentTimeMillis() + 5_000))
        loader.load(plan(writes), root, reuse = false)
        assertEquals(2, runs())
        loader.load(plan("$writes # other"), root, reuse = false)
        assertEquals(3, runs())
    }

    @Test
    fun `failed regeneration restores the previous report and fails`() {
        loader.load(plan(writes), root, reuse = false)
        val failed = assertIs<CoverageOutcome.Failed>(loader.load(plan("echo boom; exit 7"), root, reuse = false))
        assertTrue(failed.message.contains("exit 7"))
        assertTrue(failed.output!!.contains("boom"))
        assertTrue(Files.exists(report))
        assertIs<CoverageOutcome.Ready>(loader.load(plan(writes), root, reuse = true))
    }

    @Test
    fun `a command that writes no report fails`() {
        val failed = assertIs<CoverageOutcome.Failed>(loader.load(plan("true"), root, reuse = false))
        assertTrue(failed.message.contains("did not write"))
    }

    @Test
    fun `reuse requires an existing report with matching provenance`() {
        assertTrue(assertIs<CoverageOutcome.Failed>(loader.load(plan(writes), root, reuse = true)).message.contains("does not exist"))
        Files.createDirectories(report.parent)
        Files.copy(root.resolve("report.template"), report)
        assertTrue(assertIs<CoverageOutcome.Failed>(loader.load(plan(writes), root, reuse = true)).message.contains("different or unknown"))
        loader.load(plan(writes), root, reuse = false)
        Files.setLastModifiedTime(root.resolve("src/A.kt"), FileTime.fromMillis(System.currentTimeMillis() + 5_000))
        assertTrue(assertIs<CoverageOutcome.Ready>(loader.load(plan(writes), root, reuse = true)).message.startsWith("Reusing stale"))
    }

    @Test
    fun `invalid xml is rejected`() {
        val failed = loader.load(plan("mkdir -p build/reports/kover && echo nope > build/reports/kover/report.xml"), root, reuse = false)
        assertTrue(assertIs<CoverageOutcome.Failed>(failed).message.contains("not valid Kover XML"))
    }

    @Test
    fun `no coverage command means disabled`() {
        assertEquals(CoverageOutcome.Disabled, loader.load(CommandPlan(Command.shell("true"), null, null), root, reuse = false))
    }
}
