package mutate4kotlin.source

import org.jetbrains.kotlin.psi.KtCallableDeclaration
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtParameter

internal object FormIds {
    fun qualify(qualifier: String, member: String): String =
        if (qualifier.isEmpty()) member else "$qualifier#$member"

    fun nested(qualifier: String, name: String): String =
        if (qualifier.isEmpty()) name else "$qualifier.$name"

    fun className(declaration: KtClassOrObject): String = declaration.name ?: "Companion"

    fun callable(declaration: KtCallableDeclaration, name: String): String {
        val receiver = declaration.receiverTypeReference?.text?.let { compact(it) + "." } ?: ""
        return receiver + name
    }

    fun parameters(parameters: List<KtParameter>): String =
        parameters.joinToString(",", "(", ")") { parameter ->
            val type = parameter.typeReference?.text?.let(::compact) ?: "_"
            if (parameter.isVarArg) "...$type" else type
        }

    fun compact(text: String): String = text.filterNot { it.isWhitespace() }
}
