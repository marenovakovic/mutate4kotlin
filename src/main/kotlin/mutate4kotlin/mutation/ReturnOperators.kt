package mutate4kotlin.mutation

import org.jetbrains.kotlin.com.intellij.psi.util.PsiTreeUtil
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtPrefixExpression
import org.jetbrains.kotlin.psi.KtReturnExpression

internal object ReturnOperators {
    private val numericDefaults = mapOf("Int" to "0", "Short" to "0", "Byte" to "0", "Long" to "0L", "Double" to "0.0", "Float" to "0.0f")
    private val numericLiterals = setOf("0", "1", "0L", "1L", "0.0", "0.0f")
    private val collectionDefaults = mapOf(
        "List" to "emptyList()",
        "Collection" to "emptyList()",
        "Iterable" to "emptyList()",
        "Set" to "emptySet()",
        "Map" to "emptyMap()",
        "Sequence" to "emptySequence()",
    )
    private val emptyBuilders = setOf("emptyList", "emptySet", "emptyMap", "emptySequence", "listOf", "setOf", "mapOf", "sequenceOf")

    fun returned(expression: KtReturnExpression): List<Candidate> {
        if (expression.getTargetLabel() != null) return emptyList()
        val value = expression.returnedExpression ?: return emptyList()
        val function = PsiTreeUtil.getParentOfType(expression, KtNamedFunction::class.java) ?: return emptyList()
        return candidate(function, value)
    }

    fun expressionBody(function: KtNamedFunction): List<Candidate> {
        if (function.hasBlockBody()) return emptyList()
        val body = function.bodyExpression ?: return emptyList()
        return candidate(function, body)
    }

    private fun candidate(function: KtNamedFunction, value: KtExpression): List<Candidate> {
        val type = Psi.compact(function.typeReference?.text ?: return emptyList())
        val replacement = replacementFor(type, value) ?: return emptyList()
        val shown = if (type == "Boolean") "negated" else replacement
        return listOf(Candidate.replacing(Rules.RETURN_VALUE, value, replacement, description = "return value -> $shown"))
    }

    internal fun replacementFor(type: String, value: KtExpression): String? {
        val unwrapped = Psi.unwrap(value) ?: return null
        val text = Psi.compact(unwrapped.text)
        val replacement = when {
            type == "Boolean" -> booleanReplacement(unwrapped)
            type in numericDefaults -> if (text in numericLiterals) null else numericDefaults.getValue(type)
            type == "String" -> "\"\""
            type.endsWith("?") -> "null"
            else -> collectionDefaults[type.substringBefore('<')]?.takeUnless { isEmptyBuilder(unwrapped) }
        }
        return replacement?.takeUnless { it == text }
    }

    private fun booleanReplacement(value: KtExpression): String? {
        if (Psi.isBooleanLiteral(value) || Psi.isEquality(value)) return null
        if (value is KtPrefixExpression && value.operationToken == KtTokens.EXCL) return null
        return "!(${value.text})"
    }

    private fun isEmptyBuilder(value: KtExpression): Boolean {
        val call = value as? KtCallExpression ?: return false
        return Psi.callName(call) in emptyBuilders && call.valueArguments.isEmpty()
    }
}
