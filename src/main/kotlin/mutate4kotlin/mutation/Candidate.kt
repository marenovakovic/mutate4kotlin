package mutate4kotlin.mutation

import org.jetbrains.kotlin.com.intellij.psi.PsiElement

data class Candidate(
    val rule: Rule,
    val element: PsiElement,
    val start: Int,
    val end: Int,
    val replacement: String,
    val anchor: Int = start,
    val description: String = rule.description,
) {
    companion object {
        fun replacing(rule: Rule, element: PsiElement, replacement: String, anchor: Int = element.textRange.startOffset, description: String = rule.description) =
            Candidate(rule, element, element.textRange.startOffset, element.textRange.endOffset, replacement, anchor, description)
    }
}
