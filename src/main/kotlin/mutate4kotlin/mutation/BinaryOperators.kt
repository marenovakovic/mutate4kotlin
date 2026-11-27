package mutate4kotlin.mutation

import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression

internal object BinaryOperators {
    private data class Swap(val rule: Rule, val replacement: String)

    private val swaps: Map<IElementType, Swap> = mapOf(
        KtTokens.PLUS to Swap(Rules.PLUS_TO_MINUS, "-"),
        KtTokens.MINUS to Swap(Rules.MINUS_TO_PLUS, "+"),
        KtTokens.MUL to Swap(Rules.TIMES_TO_DIV, "/"),
        KtTokens.DIV to Swap(Rules.DIV_TO_TIMES, "*"),
        KtTokens.PERC to Swap(Rules.REM_TO_TIMES, "*"),
        KtTokens.PLUSEQ to Swap(Rules.PLUS_ASSIGN_TO_MINUS, "-="),
        KtTokens.MINUSEQ to Swap(Rules.MINUS_ASSIGN_TO_PLUS, "+="),
        KtTokens.MULTEQ to Swap(Rules.TIMES_ASSIGN_TO_DIV, "/="),
        KtTokens.DIVEQ to Swap(Rules.DIV_ASSIGN_TO_TIMES, "*="),
        KtTokens.GT to Swap(Rules.GT_TO_GTE, ">="),
        KtTokens.GTEQ to Swap(Rules.GTE_TO_GT, ">"),
        KtTokens.LT to Swap(Rules.LT_TO_LTE, "<="),
        KtTokens.LTEQ to Swap(Rules.LTE_TO_LT, "<"),
        KtTokens.EQEQ to Swap(Rules.EQ_TO_NEQ, "!="),
        KtTokens.EXCLEQ to Swap(Rules.NEQ_TO_EQ, "=="),
        KtTokens.EQEQEQ to Swap(Rules.IDENTITY_TO_NOT, "!=="),
        KtTokens.EXCLEQEQEQ to Swap(Rules.NOT_IDENTITY_TO_IDENTITY, "==="),
        KtTokens.ANDAND to Swap(Rules.AND_TO_OR, "||"),
        KtTokens.OROR to Swap(Rules.OR_TO_AND, "&&"),
        KtTokens.RANGE to Swap(Rules.INCLUSIVE_TO_EXCLUSIVE, "..<"),
        KtTokens.RANGE_UNTIL to Swap(Rules.EXCLUSIVE_TO_INCLUSIVE, ".."),
    )

    fun candidates(expression: KtBinaryExpression): List<Candidate> {
        val operation = expression.operationReference
        if (expression.operationToken == KtTokens.ELVIS) return elvis(expression)
        if (expression.operationToken == KtTokens.IDENTIFIER && operation.text == "until") {
            return listOf(Candidate.replacing(Rules.UNTIL_TO_INCLUSIVE, operation, ".."))
        }
        val swap = swaps[expression.operationToken] ?: return emptyList()
        if (Equivalence.suppressesBinary(expression)) return emptyList()
        return listOf(Candidate.replacing(swap.rule, operation, swap.replacement))
    }

    private fun elvis(expression: KtBinaryExpression): List<Candidate> {
        val left = expression.left ?: return emptyList()
        val right = expression.right ?: return emptyList()
        val anchor = expression.operationReference.textRange.startOffset
        val asserted = if (Psi.isPostfixSafe(left)) "${left.text}!!" else "(${left.text})!!"
        return listOf(
            Candidate.replacing(Rules.ELVIS_TO_RIGHT, expression, right.text, anchor),
            Candidate.replacing(Rules.ELVIS_TO_ASSERT, expression, asserted, anchor),
        )
    }
}
