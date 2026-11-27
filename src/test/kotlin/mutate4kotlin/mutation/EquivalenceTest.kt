package mutate4kotlin.mutation

import mutate4kotlin.support.rulesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EquivalenceTest {
    private fun rules(body: String): List<String> = rulesOf("fun f(a: Int, xs: List<Int>, s: String, n: Int) {\n$body\n}\n")

    @Test
    fun `string concatenation is not treated as arithmetic`() {
        assertEquals(emptyList(), rules("val r = \"x\" + a + s\nvar t = s\nt += \"y\""))
        assertEquals(listOf(Rules.PLUS_TO_MINUS.id), rules("val r = a + n"))
    }

    @Test
    fun `identity arithmetic is suppressed`() {
        assertEquals(listOf(Rules.ZERO_TO_ONE.id, Rules.ZERO_TO_ONE.id), rules("val r = a + 0\nval q = a - 0").sorted())
        assertEquals(listOf(Rules.ONE_TO_ZERO.id, Rules.ONE_TO_ZERO.id), rules("val r = a * 1\nval q = a / 1").sorted())
    }

    @Test
    fun `comparisons against random values are suppressed`() {
        val rules = rules("val r = kotlin.random.Random.nextDouble() < 0.5\nval q = Math.random() >= 0.1")
        assertFalse(rules.any { it.startsWith("comparison.") })
    }

    @Test
    fun `constants in random pools are suppressed`() {
        assertEquals(emptyList(), rules("val r = listOf(0, 1).random()\nval q = listOf(listOf(1, 0), listOf(0, 1)).random()"))
        assertEquals(listOf(Rules.ZERO_TO_ONE.id, Rules.ONE_TO_ZERO.id), rules("val r = listOf(0, 1).first()").filter { it.startsWith("constant.") })
    }

    @Test
    fun `trim boundary comparisons are suppressed`() {
        val trimmed = rules("val r = if (xs.size > n) xs.take(n) else xs\nval q = if (n < xs.size) xs else xs.subList(0, n)")
        assertFalse(trimmed.any { it.startsWith("comparison.") })
        assertTrue(rules("val r = if (xs.size > n) xs.drop(n) else xs").contains(Rules.GT_TO_GTE.id))
    }

    @Test
    fun `single element random guards are suppressed`() {
        val guarded = rules("val r = if (xs.size == 1) xs.first() else xs.random()")
        assertFalse(guarded.contains(Rules.EQ_TO_NEQ.id))
        assertFalse(guarded.contains(Rules.NEGATE_IF.id))
        assertFalse(guarded.contains(Rules.ONE_TO_ZERO.id))
        assertTrue(guarded.contains("collection.first-to-last"))
    }

    @Test
    fun `negating already negated or equality conditions is suppressed`() {
        val rules = rules("if (!(a > n)) println()\nif (a == n) println()\nif (true) println()")
        assertFalse(rules.contains(Rules.NEGATE_IF.id))
        assertTrue(rules.contains(Rules.REMOVE_NEGATION.id))
        assertTrue(rules.contains(Rules.EQ_TO_NEQ.id))
    }
}
