package mutate4kotlin.cli

import mutate4kotlin.engine.ExitStatus
import mutate4kotlin.engine.MutationRun
import mutate4kotlin.engine.ScanCommand
import mutate4kotlin.engine.SourceContext
import mutate4kotlin.engine.UpdateManifestCommand
import mutate4kotlin.exec.ProcessRunner
import mutate4kotlin.exec.WorkerSetupException
import mutate4kotlin.mutation.EngineException
import mutate4kotlin.project.ConfigurationException
import mutate4kotlin.report.Reporter
import mutate4kotlin.source.SourceSyntaxException
import java.io.PrintStream
import java.nio.file.Path

class Cli(
    private val out: PrintStream,
    private val workingDirectory: Path,
    private val runner: ProcessRunner = ProcessRunner(),
    private val defaultWorkers: Int = maxOf(1, Runtime.getRuntime().availableProcessors() / 2),
) {
    fun run(args: List<String>): Int = execute(args).code

    private fun execute(args: List<String>): ExitStatus {
        val reporter = Reporter(out)
        val options = when (val parsed = OptionsParser.parse(args)) {
            ParseResult.Help -> {
                reporter.line(Usage.text)
                return ExitStatus.PASSED
            }
            is ParseResult.Invalid -> {
                reporter.line(parsed.message)
                reporter.line()
                reporter.line(Usage.text)
                return ExitStatus.CONFIGURATION_ERROR
            }
            is ParseResult.Valid -> parsed.options
        }
        return try {
            val context = SourceContext.load(options.sourcePath, workingDirectory)
            when {
                options.scan -> ScanCommand.run(options, context, reporter)
                options.updateManifest -> UpdateManifestCommand.run(context, reporter)
                else -> MutationRun(runner, reporter, defaultWorkers).run(options, context)
            }
        } catch (error: ConfigurationException) {
            reporter.error(error.message ?: "configuration error")
            ExitStatus.CONFIGURATION_ERROR
        } catch (error: SourceSyntaxException) {
            reporter.error("Cannot parse source: ${error.message}")
            ExitStatus.CONFIGURATION_ERROR
        } catch (error: WorkerSetupException) {
            reporter.line(error.output.lines().takeLast(60).joinToString("\n"))
            reporter.error(error.message ?: "worker setup failed")
            ExitStatus.CONFIGURATION_ERROR
        } catch (error: EngineException) {
            reporter.line("Internal mutation error: ${error.message}")
            ExitStatus.ENGINE_ERROR
        }
    }
}
