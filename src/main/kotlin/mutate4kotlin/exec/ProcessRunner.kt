package mutate4kotlin.exec

import mutate4kotlin.project.Command
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.TimeUnit

class ProcessRunner {
    fun run(command: Command, directory: Path, timeout: Duration? = null): CommandResult {
        val log = Files.createTempFile("mutate4kotlin-", ".log")
        val started = System.nanoTime()
        try {
            val process = try {
                ProcessBuilder(command.argv)
                    .directory(directory.toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .redirectInput(ProcessBuilder.Redirect.from(File("/dev/null")))
                    .start()
            } catch (error: IOException) {
                return CommandResult(127, "Cannot start ${command.display}: ${error.message}", elapsed(started), timedOut = false)
            }
            LiveProcesses.register(process)
            try {
                val finished = await(process, timeout)
                if (!finished) LiveProcesses.killTree(process)
                val exit = if (finished) process.exitValue() else 124
                return CommandResult(exit, readTail(log), elapsed(started), timedOut = !finished)
            } finally {
                LiveProcesses.unregister(process)
            }
        } finally {
            Files.deleteIfExists(log)
        }
    }

    private fun await(process: Process, timeout: Duration?): Boolean = try {
        if (timeout == null) {
            process.waitFor()
            true
        } else {
            process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)
        }
    } catch (interrupted: InterruptedException) {
        LiveProcesses.killTree(process)
        Thread.currentThread().interrupt()
        throw interrupted
    }

    private fun elapsed(started: Long): Long = (System.nanoTime() - started) / 1_000_000

    private fun readTail(log: Path): String {
        val bytes = Files.readAllBytes(log)
        val start = maxOf(0, bytes.size - MAX_OUTPUT_BYTES)
        return String(bytes, start, bytes.size - start, Charsets.UTF_8)
    }

    companion object {
        const val MAX_OUTPUT_BYTES = 4 * 1024 * 1024
    }
}
