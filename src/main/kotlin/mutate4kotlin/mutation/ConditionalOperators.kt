package mutate4kotlin.mutation

import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtWhenConditionWithExpression
import org.jetbrains.kotlin.psi.KtWhenEntry
import org.jetbrains.kotlin.psi.KtWhenExpression

internal object ConditionalOperators {
    fun ifCondition(expression: KtIfExpression): List<Candidate> {
        val condition = expression.condition ?: return emptyList()
        if (Equivalence.suppressesNegation(condition, expression)) return emptyList()
        return listOf(negate(Rules.NEGATE_IF, condition))
    }

    fun whenCondition(condition: KtWhenConditionWithExpression): List<Candidate> {
        val whenExpression = (condition.parent as? KtWhenEntry)?.parent as? KtWhenExpression ?: return emptyList()
        if (whenExpression.subjectExpression != null) return emptyList()
        val expression = condition.expression ?: return emptyList()
        if (Equivalence.suppressesNegation(expression, null)) return emptyList()
        return listOf(negate(Rules.NEGATE_WHEN, expression))
    }

    private fun negate(rule: Rule, condition: KtExpression): Candidate =
        Candidate.replacing(rule, condition, "!(${condition.text})")
}
