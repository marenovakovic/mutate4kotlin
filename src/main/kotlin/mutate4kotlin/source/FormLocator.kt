package mutate4kotlin.source

import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.psi.KtAnonymousInitializer
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtEnumEntry
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtObjectDeclaration
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtSecondaryConstructor

class SourceForms(val forms: List<Form>, private val byElement: Map<PsiElement, Form>) {
    fun ownerOf(element: PsiElement): Form {
        var current: PsiElement? = element
        while (current != null) {
            byElement[current]?.let { return it }
            current = current.parent
        }
        return forms.first { it.kind == FormLocator.FILE_KIND }
    }
}

object FormLocator {
    const val FILE_KIND = "file"

    fun locate(source: ParsedSource): SourceForms {
        val candidates = mutableListOf<Candidate>()
        collect(source.file.declarations, source.packageName, candidates)
        candidates.add(Candidate("$FILE_KIND:${source.file.name}", FILE_KIND, source.file))
        val formElements = candidates.map { it.element }.toSet()
        val counts = mutableMapOf<String, Int>()
        val forms = candidates.map { candidate ->
            val occurrence = counts.merge(candidate.id, 1, Int::plus)!!
            val id = if (occurrence == 1) candidate.id else "${candidate.id}#$occurrence"
            val range = candidate.element.textRange
            Form(
                id = id,
                kind = candidate.kind,
                hash = TokenHash.of(candidate.element, formElements - candidate.element),
                element = candidate.element,
                startLine = source.lines.lineOf(range.startOffset),
                endLine = source.lines.lineOf(maxOf(range.startOffset, range.endOffset - 1)),
            )
        }
        return SourceForms(forms, forms.associateBy { it.element })
    }

    private fun collect(declarations: List<KtDeclaration>, qualifier: String, out: MutableList<Candidate>) {
        var initializers = 0
        for (declaration in declarations) {
            when (declaration) {
                is KtEnumEntry -> out.add(Candidate("entry:${FormIds.qualify(qualifier, declaration.name ?: "_")}", "entry", declaration))
                is KtObjectDeclaration -> if (!declaration.isObjectLiteral()) collectClass(declaration, qualifier, out)
                is KtClassOrObject -> collectClass(declaration, qualifier, out)
                is KtNamedFunction -> out.add(function(declaration, qualifier))
                is KtProperty -> out.add(
                    Candidate("prop:${FormIds.qualify(qualifier, FormIds.callable(declaration, declaration.name ?: "_"))}", "prop", declaration),
                )
                is KtSecondaryConstructor -> out.add(
                    Candidate("ctor:${FormIds.qualify(qualifier, "constructor" + FormIds.parameters(declaration.valueParameters))}", "ctor", declaration),
                )
                is KtAnonymousInitializer -> {
                    initializers++
                    out.add(Candidate("init:${FormIds.qualify(qualifier, initializers.toString())}", "init", declaration))
                }
                else -> Unit
            }
        }
    }

    private fun collectClass(declaration: KtClassOrObject, qualifier: String, out: MutableList<Candidate>) {
        val classQualifier = FormIds.nested(qualifier, FormIds.className(declaration))
        out.add(Candidate("class:$classQualifier", "class", declaration))
        declaration.primaryConstructor?.let {
            out.add(Candidate("ctor:${FormIds.qualify(classQualifier, "primary")}", "ctor", it))
        }
        collect(declaration.declarations, classQualifier, out)
    }

    private fun function(declaration: KtNamedFunction, qualifier: String): Candidate {
        val name = FormIds.callable(declaration, declaration.name ?: "_") + FormIds.parameters(declaration.valueParameters)
        return Candidate("fun:${FormIds.qualify(qualifier, name)}", "fun", declaration)
    }

    private data class Candidate(val id: String, val kind: String, val element: PsiElement)
}
