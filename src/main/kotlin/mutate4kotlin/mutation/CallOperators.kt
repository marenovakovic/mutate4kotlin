package mutate4kotlin.mutation

import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtQualifiedExpression

internal object CallOperators {
    private data class Swap(val rule: Rule, val replacement: String)

    private val swaps: Map<String, Swap> = buildMap {
        pair("collection", "first", "last")
        pair("collection", "firstOrNull", "lastOrNull")
        pair("collection", "filter", "filterNot")
        pair("collection", "take", "drop")
        pair("collection", "takeLast", "dropLast")
        pair("collection", "takeWhile", "dropWhile")
        pair("collection", "all", "any")
        one("collection", "none", "any")
        pair("collection", "sorted", "sortedDescending")
        pair("collection", "sortedBy", "sortedByDescending")
        pair("numeric", "min", "max")
        pair("numeric", "minOf", "maxOf")
        pair("numeric", "minOrNull", "maxOrNull")
        pair("numeric", "minBy", "maxBy")
        pair("numeric", "minByOrNull", "maxByOrNull")
        pair("numeric", "coerceAtLeast", "coerceAtMost")
        pair("predicate", "isEmpty", "isNotEmpty")
        pair("predicate", "isBlank", "isNotBlank")
        pair("predicate", "startsWith", "endsWith")
        pair("conditional", "takeIf", "takeUnless")
    }

    private val unqualified = setOf("min", "max", "minOf", "maxOf")

    fun candidates(call: KtCallExpression): List<Candidate> {
        val callee = call.calleeExpression as? KtNameReferenceExpression ?: return emptyList()
        val name = callee.getReferencedName()
        val swap = swaps[name] ?: return emptyList()
        val parent = call.parent
        val qualified = parent is KtQualifiedExpression && parent.selectorExpression == call
        if (!qualified && name !in unqualified) return emptyList()
        return listOf(Candidate.replacing(swap.rule, callee, swap.replacement))
    }

    private fun MutableMap<String, Swap>.pair(category: String, left: String, right: String) {
        one(category, left, right)
        one(category, right, left)
    }

    private fun MutableMap<String, Swap>.one(category: String, from: String, to: String) {
        put(from, Swap(Rules.rule(category, "${kebab(from)}-to-${kebab(to)}", "$from -> $to"), to))
    }

    private fun kebab(name: String): String = name.replace(Regex("([a-z])([A-Z])"), "$1-$2").lowercase()
}
