package mutate4kotlin.source

import org.jetbrains.kotlin.com.intellij.psi.PsiElement

data class Form(
    val id: String,
    val kind: String,
    val hash: String,
    val element: PsiElement,
    val startLine: Int,
    val endLine: Int,
)
