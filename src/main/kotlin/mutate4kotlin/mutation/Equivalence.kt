package mutate4kotlin.mutation

import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.com.intellij.psi.util.PsiTreeUtil
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtPrefixExpression
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.KtValueArgumentList

internal object Equivalence {
    private val zeros = arrayOf("0", "0L", "0.0", "0.0f", "0f")
    private val ones = arrayOf("1", "1L", "1.0", "1.0f", "1f")
    private val comparisons = setOf(KtTokens.GT, KtTokens.GTEQ, KtTokens.LT, KtTokens.LTEQ)
    private val randomCalls = setOf("random", "nextDouble", "nextFloat")
    private val poolBuilders = setOf("listOf", "arrayOf", "setOf", "mutableListOf", "mutableSetOf", "intArrayOf", "longArrayOf", "sequenceOf")
    private val poolPickers = setOf("random", "randomOrNull")

    fun suppressesBinary(expression: KtBinaryExpression): Boolean = when (expression.operationToken) {
        KtTokens.PLUS -> Psi.isStringy(expression.left) || Psi.isStringy(expression.right) || Psi.isLiteral(expression.right, *zeros)
        KtTokens.PLUSEQ -> Psi.isStringy(expression.right) || Psi.isLiteral(expression.right, *zeros)
        KtTokens.MINUS, KtTokens.MINUSEQ -> Psi.isLiteral(expression.right, *zeros)
        KtTokens.MUL, KtTokens.DIV, KtTokens.MULTEQ, KtTokens.DIVEQ -> Psi.isLiteral(expression.right, *ones)
        KtTokens.EQEQ, KtTokens.EXCLEQ -> isSingleElementGuardCondition(expression)
        in comparisons -> comparesRandom(expression) || isTrimBoundary(expression)
        else -> false
    }

    fun suppressesConstant(element: PsiElement): Boolean =
        PsiTreeUtil.getParentOfType(element, KtAnnotationEntry::class.java) != null ||
            isInRandomPool(element) ||
            isInSingleElementGuardCondition(element)

    fun suppressesNegation(condition: KtExpression?, owner: KtIfExpression?): Boolean {
        val unwrapped = Psi.unwrap(condition) ?: return true
        if (unwrapped is KtPrefixExpression && unwrapped.operationToken == KtTokens.EXCL) return true
        if (Psi.isBooleanLiteral(unwrapped) || Psi.isEquality(unwrapped)) return true
        return owner != null && isSingleElementGuard(owner)
    }

    private fun comparesRandom(expression: KtBinaryExpression): Boolean =
        Psi.callName(expression.left) in randomCalls || Psi.callName(expression.right) in randomCalls

    private fun isTrimBoundary(expression: KtBinaryExpression): Boolean {
        val owner = conditionOwner(expression) ?: return false
        val left = Psi.unwrap(expression.left) ?: return false
        val right = Psi.unwrap(expression.right) ?: return false
        val (collection, bound) = sizeReceiver(left)?.let { it to right } ?: sizeReceiver(right)?.let { it to left } ?: return false
        val target = Psi.compact(collection.text)
        val limit = Psi.compact(bound.text)
        val trims = setOf("$target.take($limit)", "$target.subList(0,$limit)")
        val then = Psi.compact(owner.then?.text ?: return false)
        val otherwise = Psi.compact(owner.`else`?.text ?: return false)
        return (then in trims && otherwise == target) || (then == target && otherwise in trims)
    }

    private fun isSingleElementGuardCondition(expression: KtBinaryExpression): Boolean =
        conditionOwner(expression)?.let(::isSingleElementGuard) ?: false

    private fun isInSingleElementGuardCondition(element: PsiElement): Boolean {
        val comparison = element.parent as? KtBinaryExpression ?: return false
        return isSingleElementGuardCondition(comparison)
    }

    private fun isSingleElementGuard(owner: KtIfExpression): Boolean {
        val condition = Psi.unwrap(owner.condition) as? KtBinaryExpression ?: return false
        if (!Psi.isEquality(condition)) return false
        val left = Psi.unwrap(condition.left) ?: return false
        val right = Psi.unwrap(condition.right) ?: return false
        val collection = when {
            Psi.isLiteral(right, "1") -> sizeReceiver(left)
            Psi.isLiteral(left, "1") -> sizeReceiver(right)
            else -> null
        } ?: return false
        val target = Psi.compact(collection.text)
        val branches = setOf(Psi.compact(owner.then?.text ?: return false), Psi.compact(owner.`else`?.text ?: return false))
        val first = setOf("$target.first()", "$target[0]")
        return branches.any { it in first } && "$target.random()" in branches
    }

    private fun conditionOwner(expression: KtExpression): KtIfExpression? {
        var current: PsiElement = expression
        while (current.parent is KtParenthesizedExpression) current = current.parent
        val owner = current.parent?.parent as? KtIfExpression ?: return null
        return if (Psi.unwrap(owner.condition) == expression) owner else null
    }

    private fun sizeReceiver(expression: KtExpression): KtExpression? {
        val qualified = expression as? KtDotQualifiedExpression ?: return null
        return if (qualified.selectorExpression?.text == "size") qualified.receiverExpression else null
    }

    private fun isInRandomPool(element: PsiElement): Boolean {
        var current: PsiElement = element
        var builder: KtCallExpression? = null
        while (true) {
            val parent = current.parent ?: return false
            when {
                parent is KtValueArgument || parent is KtValueArgumentList || parent is KtPrefixExpression -> current = parent
                parent is KtCallExpression && Psi.callName(parent) in poolBuilders -> {
                    builder = parent
                    current = parent
                }
                else -> break
            }
        }
        val top = builder ?: return false
        val qualified = top.parent as? KtDotQualifiedExpression ?: return false
        return qualified.receiverExpression == top && Psi.callName(qualified.selectorExpression) in poolPickers
    }
}
