package mutate4kotlin.mutation

import mutate4kotlin.source.Form
import mutate4kotlin.source.ParsedSource
import mutate4kotlin.source.SourceForms
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.psi.KtBlockExpression

object SiteScanner {
    fun scan(source: ParsedSource, forms: SourceForms): List<MutationSite> {
        val candidates = CandidateCollector().collect(source.file)
            .sortedWith(compareBy<Candidate> { it.start }.thenBy { it.end }.thenBy { it.rule.id })
        val rendered = HashSet<String>()
        val unique = candidates.filter { candidate ->
            val original = source.text.substring(candidate.start, candidate.end)
            if (original == candidate.replacement) throw EngineException("No-op mutation ${candidate.rule.id} at offset ${candidate.start}")
            rendered.add(Mutator.render(source.text, candidate.start, candidate.end, candidate.replacement))
        }
        val occurrences = mutableMapOf<String, Int>()
        return unique.mapIndexed { index, candidate ->
            val form = forms.ownerOf(candidate.element)
            val key = "${form.id}/${candidate.rule.id}"
            val occurrence = occurrences.merge(key, 1, Int::plus)!!
            site(source, form, candidate, index, "$key/$occurrence")
        }
    }

    private fun site(source: ParsedSource, form: Form, candidate: Candidate, index: Int, mutationId: String): MutationSite {
        val statement = statementOf(candidate.element, form.element).textRange
        return MutationSite(
            displayId = "M%03d".format(index + 1),
            mutationId = mutationId,
            formId = form.id,
            ruleId = candidate.rule.id,
            category = candidate.rule.category,
            description = candidate.description,
            start = candidate.start,
            end = candidate.end,
            original = source.text.substring(candidate.start, candidate.end),
            replacement = candidate.replacement,
            line = source.lines.lineOf(candidate.anchor),
            column = source.lines.columnOf(candidate.anchor),
            statementLines = source.lines.lineOf(statement.startOffset)..source.lines.lineOf(maxOf(statement.startOffset, statement.endOffset - 1)),
            formLines = form.startLine..form.endLine,
        )
    }

    private fun statementOf(element: PsiElement, formElement: PsiElement): PsiElement {
        var current = element
        while (true) {
            val parent = current.parent ?: return current
            if (parent is KtBlockExpression || parent == formElement) return current
            current = parent
        }
    }
}
