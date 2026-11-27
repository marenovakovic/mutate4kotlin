package mutate4kotlin.mutation

import org.jetbrains.kotlin.psi.KtConstantExpression

internal object ConstantOperators {
    private val replacements = mapOf(
        "true" to (Rules.TRUE_TO_FALSE to "false"),
        "false" to (Rules.FALSE_TO_TRUE to "true"),
        "0" to (Rules.ZERO_TO_ONE to "1"),
        "1" to (Rules.ONE_TO_ZERO to "0"),
        "0L" to (Rules.ZERO_TO_ONE to "1L"),
        "1L" to (Rules.ONE_TO_ZERO to "0L"),
    )

    fun candidates(expression: KtConstantExpression): List<Candidate> {
        val (rule, replacement) = replacements[expression.text] ?: return emptyList()
        if (Equivalence.suppressesConstant(expression)) return emptyList()
        return listOf(Candidate.replacing(rule, expression, replacement))
    }
}
