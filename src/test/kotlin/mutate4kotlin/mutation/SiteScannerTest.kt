package mutate4kotlin.mutation

import mutate4kotlin.support.analyze
import mutate4kotlin.support.sitesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SiteScannerTest {
    private val source = """
        package p

        class Calc {
            fun add(a: Int, b: Int): Int {
                val x = a + b
                return x + b
            }
        }
    """.trimIndent() + "\n"

    @Test
    fun `sites carry display ids persistent ids and positions`() {
        val sites = sitesOf(source)
        assertEquals(listOf("M001", "M002", "M003"), sites.map { it.displayId })
        assertEquals(
            listOf(
                "fun:p.Calc#add(Int,Int)/arithmetic.plus-to-minus/1",
                "fun:p.Calc#add(Int,Int)/return.replace-return-value/1",
                "fun:p.Calc#add(Int,Int)/arithmetic.plus-to-minus/2",
            ),
            sites.map { it.mutationId },
        )
        assertEquals(
            listOf(
                "x + b" to "0",
                "+" to "-",
            ),
            sites.drop(1).map { it.original to it.replacement },
        )
        val first = sites.first()
        assertEquals(5 to 19, first.line to first.column)
        assertEquals(5..5, first.statementLines)
        assertEquals(4..7, first.formLines)
    }

    @Test
    fun `persistent ids survive line shifts and unrelated edits`() {
        val shifted = "// header\n\n" + source.replace("class Calc {", "class Calc {\n    fun other() = 2\n")
        val before = sitesOf(source).map { it.mutationId }.toSet()
        val after = sitesOf(shifted).map { it.mutationId }.toSet()
        assertEquals(before, after - "fun:p.Calc#other()/return.replace-return-value/1")
    }

    @Test
    fun `identical rendered mutants are deduplicated`() {
        val sites = sitesOf("fun f(): Int = 1\n")
        assertEquals(listOf("constant.one-to-zero"), sites.map { it.ruleId })
    }

    @Test
    fun `statement lines span multi-line expressions`() {
        val sites = sitesOf("fun f(a: Int, b: Int) {\n    val x = a +\n        b\n    println(x)\n}\n")
        assertEquals(2..3, sites.single().statementLines)
    }

    @Test
    fun `mutator applies sites and rejects stale targets`() {
        val analysis = analyze(source)
        val site = analysis.sites.first()
        assertEquals(source.replaceFirst("a + b", "a - b"), Mutator.apply(analysis.source.text, site))
        assertFailsWith<EngineException> { Mutator.apply(analysis.source.text.replace("a + b", "a * b"), site) }
    }

    @Test
    fun `crlf sources are normalized before analysis`() {
        assertEquals(sitesOf(source).map { it.mutationId }, sitesOf(source.replace("\n", "\r\n")).map { it.mutationId })
    }
}
