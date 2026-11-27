package mutate4kotlin.mutation

import org.jetbrains.kotlin.com.intellij.psi.util.PsiTreeUtil
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtPostfixExpression
import org.jetbrains.kotlin.psi.KtPrefixExpression
import org.jetbrains.kotlin.psi.KtReturnExpression
import org.jetbrains.kotlin.psi.KtTreeVisitorVoid
import org.jetbrains.kotlin.psi.KtWhenConditionWithExpression

internal class CandidateCollector : KtTreeVisitorVoid() {
    private val found = mutableListOf<Candidate>()

    fun collect(file: KtFile): List<Candidate> {
        file.accept(this)
        return found.filter { PsiTreeUtil.getParentOfType(it.element, KtAnnotationEntry::class.java, false) == null }
    }

    override fun visitBinaryExpression(expression: KtBinaryExpression) {
        found += BinaryOperators.candidates(expression)
        super.visitBinaryExpression(expression)
    }

    override fun visitPrefixExpression(expression: KtPrefixExpression) {
        found += UnaryOperators.prefix(expression)
        super.visitPrefixExpression(expression)
    }

    override fun visitPostfixExpression(expression: KtPostfixExpression) {
        found += UnaryOperators.postfix(expression)
        super.visitPostfixExpression(expression)
    }

    override fun visitConstantExpression(expression: KtConstantExpression) {
        found += ConstantOperators.candidates(expression)
        super.visitConstantExpression(expression)
    }

    override fun visitIfExpression(expression: KtIfExpression) {
        found += ConditionalOperators.ifCondition(expression)
        super.visitIfExpression(expression)
    }

    override fun visitWhenConditionWithExpression(condition: KtWhenConditionWithExpression) {
        found += ConditionalOperators.whenCondition(condition)
        super.visitWhenConditionWithExpression(condition)
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        found += CallOperators.candidates(expression)
        super.visitCallExpression(expression)
    }

    override fun visitReturnExpression(expression: KtReturnExpression) {
        found += ReturnOperators.returned(expression)
        super.visitReturnExpression(expression)
    }

    override fun visitNamedFunction(function: KtNamedFunction) {
        found += ReturnOperators.expressionBody(function)
        super.visitNamedFunction(function)
    }
}
