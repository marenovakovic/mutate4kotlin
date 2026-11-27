package mutate4kotlin.mutation

import mutate4kotlin.support.Mutant
import mutate4kotlin.support.mutantsOf
import mutate4kotlin.support.rulesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OperatorsTest {
    private fun inBody(body: String): List<Mutant> = mutantsOf("fun f(a: Int, b: Int, xs: List<Int>, s: String?, flag: Boolean) {\n$body\n}\n")

    private fun replacements(body: String): List<Pair<String, String>> = inBody(body).map { it.original to it.replacement }

    @Test
    fun `arithmetic operators swap`() {
        assertEquals(
            listOf("+" to "-", "-" to "+", "*" to "/", "/" to "*", "%" to "*"),
            replacements("val r = listOf(a + b, a - b, a * b, a / b, a % b)"),
        )
    }

    @Test
    fun `compound assignments and steps swap`() {
        assertEquals(
            listOf("+=" to "-=", "-=" to "+=", "*=" to "/=", "/=" to "*=", "++" to "--", "--" to "++", "++" to "--"),
            replacements("var x = a\nx += b\nx -= b\nx *= b\nx /= b\nx++\nx--\n++x"),
        )
    }

    @Test
    fun `comparisons equality and logic swap`() {
        assertEquals(
            listOf(">" to ">=", ">=" to ">", "<" to "<=", "<=" to "<", "==" to "!=", "!=" to "==", "===" to "!==", "!==" to "==="),
            replacements("val r = listOf(a > b, a >= b, a < b, a <= b, a == b, a != b, s === null, s !== null)"),
        )
        assertEquals(listOf("&&" to "||", "||" to "&&"), replacements("val r = flag && flag || flag"))
    }

    @Test
    fun `literals flip`() {
        assertEquals(
            listOf("true" to "false", "false" to "true", "0" to "1", "1" to "0", "0L" to "1L", "1L" to "0L"),
            replacements("val r = listOf(true, false, 0, 1, 0L, 1L, 2, 0.5)"),
        )
    }

    @Test
    fun `negations and unary minus are removed`() {
        assertEquals(listOf("!flag" to "flag", "-a" to "a"), replacements("val r = !flag\nval q = -a"))
    }

    @Test
    fun `if and subjectless when conditions are negated`() {
        assertEquals(listOf("a > b" to "!(a > b)", ">" to ">="), replacements("if (a > b) println()"))
        val whens = replacements("when { flag -> println()\n else -> println() }\nwhen (a) { 1 -> println() }")
        assertEquals(listOf("flag" to "!(flag)", "1" to "0"), whens)
    }

    @Test
    fun `ranges change their boundary`() {
        assertEquals(
            listOf(".." to "..<", "..<" to "..", "until" to ".."),
            replacements("for (i in a..b) {}\nfor (i in a..<b) {}\nfor (i in a until b) {}"),
        )
    }

    @Test
    fun `elvis loses either side`() {
        assertEquals(
            listOf("s ?: \"x\"" to "s!!", "s ?: \"x\"" to "\"x\""),
            replacements("val r = s ?: \"x\""),
        )
        assertTrue(replacements("val r = s?.length?.plus(1) ?: 2").any { it.second == "(s?.length?.plus(1))!!" || it.second == "s?.length?.plus(1)!!" })
    }

    @Test
    fun `collection numeric predicate and conditional calls swap`() {
        val swaps = replacements(
            "xs.first(); xs.firstOrNull(); xs.filter { it > 0 }; xs.take(1); xs.all { true }; xs.none { true }; xs.sorted(); xs.min(); maxOf(a, b); a.coerceAtLeast(b); xs.isEmpty(); \"\".isBlank(); s?.startsWith(\"x\"); a.takeIf { true }",
        ).filter { it.first.first().isLetter() && it.first !in setOf("true", "false") }
        assertEquals(
            listOf(
                "first" to "last", "firstOrNull" to "lastOrNull", "filter" to "filterNot", "take" to "drop", "all" to "any",
                "none" to "any", "sorted" to "sortedDescending", "min" to "max", "maxOf" to "minOf", "coerceAtLeast" to "coerceAtMost",
                "isEmpty" to "isNotEmpty", "isBlank" to "isNotBlank", "startsWith" to "endsWith", "takeIf" to "takeUnless",
            ),
            swaps,
        )
    }

    @Test
    fun `unqualified calls are only swapped for min and max helpers`() {
        assertEquals(emptyList(), rulesOf("fun first() = 2\nfun g() { first() }\n"))
        assertEquals(listOf("numeric.min-of-to-max-of"), rulesOf("fun g(a: Int, b: Int) { minOf(a, b) }\n"))
    }

    @Test
    fun `return values become type defaults`() {
        val mutants = mutantsOf(
            """
            fun i(a: Int): Int = a
            fun l(a: Long): Long { return a }
            fun d(a: Double): Double = a
            fun s(a: String): String = a
            fun n(a: String?): String? = a
            fun xs(a: List<Int>): List<Int> = a
            fun m(a: Map<String, Int>): Map<String, Int> = a
            fun b(a: Int): Boolean = a > 2
            fun u(a: Int) { println(a) }
            fun untyped(a: Int) = a
            """.trimIndent(),
        ).filter { it.rule == Rules.RETURN_VALUE.id }
        assertEquals(
            listOf("0", "0L", "0.0", "\"\"", "null", "emptyList()", "emptyMap()", "!(a > 2)"),
            mutants.map { it.replacement },
        )
    }

    @Test
    fun `return values that already equal another mutant are skipped`() {
        val returns = mutantsOf(
            """
            fun z(): Int = 0
            fun e(): String = ""
            fun t(): Boolean = true
            fun q(a: Int, b: Int): Boolean = a == b
            fun nn(): String? = null
            fun el(): List<Int> = emptyList()
            fun lbl(xs: List<Int>): Int { xs.forEach { return@forEach }; return 3 }
            """.trimIndent(),
        ).filter { it.rule == Rules.RETURN_VALUE.id }
        assertEquals(listOf("3" to "0"), returns.map { it.original to it.replacement })
    }

    @Test
    fun `annotations are never mutated`() {
        assertEquals(emptyList(), rulesOf("@Target(AnnotationTarget.CLASS)\nannotation class A(val n: Int)\n@A(1)\nclass C\n"))
        assertEquals(emptyList(), rulesOf("@Suppress(\"x\") @A(0, true) fun g() {}\n"))
    }
}
