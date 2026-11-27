package mutate4kotlin.source

import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.com.intellij.psi.PsiErrorElement
import org.jetbrains.kotlin.com.intellij.psi.PsiFileFactory
import org.jetbrains.kotlin.com.intellij.psi.util.PsiTreeUtil
import org.jetbrains.kotlin.config.CommonConfigurationKeys
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.idea.KotlinLanguage
import org.jetbrains.kotlin.psi.KtFile

class SourceSyntaxException(message: String) : RuntimeException(message)

object KotlinParser {
    private val environment: KotlinCoreEnvironment by lazy { createEnvironment() }

    fun parse(fileName: String, text: String): ParsedSource {
        val normalized = text.replace("\r\n", "\n")
        val ktFile = synchronized(this) {
            PsiFileFactory.getInstance(environment.project)
                .createFileFromText(fileName, KotlinLanguage.INSTANCE, normalized) as KtFile
        }
        val error = PsiTreeUtil.findChildOfType(ktFile, PsiErrorElement::class.java)
        if (error != null) {
            val line = LineIndex(normalized).lineOf(error.textRange.startOffset)
            throw SourceSyntaxException("$fileName:$line: ${error.errorDescription}")
        }
        return ParsedSource(normalized, ktFile)
    }

    private fun createEnvironment(): KotlinCoreEnvironment {
        val disposable = Disposer.newDisposable("mutate4kotlin")
        val configuration = CompilerConfiguration()
        configuration.put(CommonConfigurationKeys.MESSAGE_COLLECTOR_KEY, MessageCollector.NONE)
        return KotlinCoreEnvironment.createForProduction(
            disposable,
            configuration,
            EnvironmentConfigFiles.JVM_CONFIG_FILES,
        )
    }
}

class ParsedSource(val text: String, val file: KtFile) {
    val lines = LineIndex(text)
    val packageName: String = file.packageFqName.asString()
}
