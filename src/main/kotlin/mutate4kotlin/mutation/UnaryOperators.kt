package mutate4kotlin.mutation

import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtPostfixExpression
import org.jetbrains.kotlin.psi.KtPrefixExpression
import org.jetbrains.kotlin.psi.KtUnaryExpression

internal object UnaryOperators {
    fun prefix(expression: KtPrefixExpression): List<Candidate> {
        val base = expression.baseExpression ?: return emptyList()
        return when (expression.operationToken) {
            KtTokens.EXCL -> listOf(Candidate.replacing(Rules.REMOVE_NEGATION, expression, base.text))
            KtTokens.MINUS -> listOf(Candidate.replacing(Rules.REMOVE_UNARY_MINUS, expression, base.text))
            else -> step(expression)
        }
    }

    fun postfix(expression: KtPostfixExpression): List<Candidate> = step(expression)

    private fun step(expression: KtUnaryExpression): List<Candidate> {
        val operation = expression.operationReference
        return when (expression.operationToken) {
            KtTokens.PLUSPLUS -> listOf(Candidate.replacing(Rules.INCREMENT_TO_DECREMENT, operation, "--"))
            KtTokens.MINUSMINUS -> listOf(Candidate.replacing(Rules.DECREMENT_TO_INCREMENT, operation, "++"))
            else -> emptyList()
        }
    }
}
