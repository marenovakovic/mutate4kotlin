package mutate4kotlin.cli

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class OptionsParserTest {
    private fun valid(vararg args: String): Options = assertIs<ParseResult.Valid>(OptionsParser.parse(args.toList())).options

    private fun invalid(vararg args: String): String = assertIs<ParseResult.Invalid>(OptionsParser.parse(args.toList())).message

    @Test
    fun `defaults match the documented values`() {
        val options = valid("Foo.kt")
        assertEquals(Options(sourcePath = "Foo.kt"), options)
        assertEquals(100, options.mutationWarning)
        assertEquals(10, options.timeoutFactor)
    }

    @Test
    fun `help wins over everything else`() {
        assertEquals(ParseResult.Help, OptionsParser.parse(listOf("Foo.kt", "--bogus", "--help")))
    }

    @Test
    fun `parses every valued option`() {
        val options = valid(
            "Foo.kt", "--lines", "3, 9", "--mutation-warning", "50", "--timeout-factor", "4", "--max-workers", "2",
            "--test-command", "make test", "--coverage-command", "make cov", "--coverage-report", "r.xml", "--variant", "release",
        )
        assertEquals(setOf(3, 9), options.lines)
        assertEquals(50, options.mutationWarning)
        assertEquals(4, options.timeoutFactor)
        assertEquals(2, options.maxWorkers)
        assertEquals("make test", options.testCommand)
        assertEquals("make cov", options.coverageCommand)
        assertEquals("r.xml", options.coverageReport)
        assertEquals("release", options.variant)
    }

    @Test
    fun `parses flags`() {
        val options = valid("--no-coverage", "Foo.kt", "--since-last-run")
        assertTrue(options.noCoverage)
        assertTrue(options.sinceLastRun)
        assertTrue(valid("Foo.kt", "--mutation", "M003").mutation == "M003")
        assertTrue(valid("Foo.kt", "--reuse-coverage").reuseCoverage)
        assertTrue(valid("Foo.kt", "--scan", "--mutation-warning", "5").scan)
    }

    @Test
    fun `rejects malformed input`() {
        assertEquals("Missing source file argument.", invalid("--scan"))
        assertEquals("Unexpected extra argument: Bar.kt", invalid("Foo.kt", "Bar.kt"))
        assertEquals("Unknown option: --fast", invalid("Foo.kt", "--fast"))
        assertEquals("Missing value for --lines.", invalid("Foo.kt", "--lines"))
        assertTrue(invalid("Foo.kt", "--lines", "1,x").startsWith("Invalid value for --lines"))
        assertTrue(invalid("Foo.kt", "--lines", "0").startsWith("Invalid value for --lines"))
        assertTrue(invalid("Foo.kt", "--max-workers", "0").startsWith("Invalid value for --max-workers"))
        assertTrue(invalid("Foo.kt", "--timeout-factor", "-2").startsWith("Invalid value for --timeout-factor"))
    }

    @Test
    fun `rejects conflicting modes`() {
        assertEquals("Cannot combine --scan with --update-manifest.", invalid("Foo.kt", "--scan", "--update-manifest"))
        assertEquals("Cannot combine --scan with --max-workers.", invalid("Foo.kt", "--scan", "--max-workers", "4"))
        assertEquals("Cannot combine --update-manifest with --lines.", invalid("Foo.kt", "--update-manifest", "--lines", "3"))
        assertEquals("Cannot combine --lines with --mutation.", invalid("Foo.kt", "--mutation", "M1", "--lines", "3"))
        assertEquals("Cannot combine --since-last-run with --mutate-all.", invalid("Foo.kt", "--mutate-all", "--since-last-run"))
        assertEquals("Cannot combine --no-coverage with --reuse-coverage.", invalid("Foo.kt", "--no-coverage", "--reuse-coverage"))
        assertEquals("Cannot combine --no-coverage with --coverage-command.", invalid("Foo.kt", "--no-coverage", "--coverage-command", "x"))
        assertEquals("Cannot combine --reuse-coverage with --coverage-command.", invalid("Foo.kt", "--reuse-coverage", "--coverage-command", "x"))
    }

    @Test
    fun `custom test command needs a matching coverage decision`() {
        assertTrue(invalid("Foo.kt", "--test-command", "make test").startsWith("A custom --test-command requires"))
        assertEquals("make test", valid("Foo.kt", "--test-command", "make test", "--no-coverage").testCommand)
        assertEquals("make test", valid("Foo.kt", "--test-command", "make test", "--reuse-coverage").testCommand)
    }
}
