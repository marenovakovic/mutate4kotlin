package mutate4kotlin.mutation

import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtArrayAccessExpression
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtPostfixExpression
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtThisExpression

internal object Psi {
    private val equalityTokens = setOf(KtTokens.EQEQ, KtTokens.EXCLEQ, KtTokens.EQEQEQ, KtTokens.EXCLEQEQEQ)

    fun compact(text: String): String = text.filterNot { it.isWhitespace() }

    fun unwrap(expression: KtExpression?): KtExpression? {
        var current = expression
        while (current is KtParenthesizedExpression) current = current.expression
        return current
    }

    fun isStringy(expression: KtExpression?): Boolean {
        val unwrapped = unwrap(expression)
        return when (unwrapped) {
            is KtStringTemplateExpression -> true
            is KtBinaryExpression -> unwrapped.operationToken == KtTokens.PLUS &&
                (isStringy(unwrapped.left) || isStringy(unwrapped.right))
            else -> false
        }
    }

    fun isLiteral(expression: KtExpression?, vararg texts: String): Boolean {
        val unwrapped = unwrap(expression)
        return unwrapped is KtConstantExpression && unwrapped.text in texts
    }

    fun isEquality(expression: KtExpression?): Boolean {
        val unwrapped = unwrap(expression)
        return unwrapped is KtBinaryExpression && unwrapped.operationToken in equalityTokens
    }

    fun isBooleanLiteral(expression: KtExpression?): Boolean = isLiteral(expression, "true", "false")

    fun isPostfixSafe(expression: KtExpression): Boolean = expression is KtNameReferenceExpression ||
        expression is KtQualifiedExpression ||
        expression is KtCallExpression ||
        expression is KtParenthesizedExpression ||
        expression is KtArrayAccessExpression ||
        expression is KtThisExpression ||
        expression is KtPostfixExpression

    fun callName(expression: KtExpression?): String? {
        val call = when (val unwrapped = unwrap(expression)) {
            is KtCallExpression -> unwrapped
            is KtQualifiedExpression -> unwrapped.selectorExpression as? KtCallExpression
            else -> null
        } ?: return null
        return (call.calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
    }
}
