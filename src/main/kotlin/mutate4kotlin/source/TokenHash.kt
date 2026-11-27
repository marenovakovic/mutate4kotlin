package mutate4kotlin.source

import org.jetbrains.kotlin.com.intellij.psi.PsiComment
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.com.intellij.psi.PsiWhiteSpace
import java.security.MessageDigest

object TokenHash {
    fun of(root: PsiElement, excluded: Set<PsiElement> = emptySet()): String {
        val digest = MessageDigest.getInstance("SHA-256")
        appendTokens(root, excluded) { token ->
            digest.update(token.toByteArray(Charsets.UTF_8))
            digest.update(0)
        }
        return hex(digest.digest())
    }

    fun ofText(text: String): String =
        hex(MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)))

    private fun appendTokens(element: PsiElement, excluded: Set<PsiElement>, sink: (String) -> Unit) {
        if (element is PsiWhiteSpace || element is PsiComment) return
        if (element.firstChild == null) {
            sink(element.text)
            return
        }
        var child = element.firstChild
        while (child != null) {
            if (child !in excluded) appendTokens(child, excluded, sink)
            child = child.nextSibling
        }
    }

    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }
}
