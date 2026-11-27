package mutate4kotlin.exec

import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap

object LiveProcesses {
    private val processes = ConcurrentHashMap.newKeySet<Process>()

    fun register(process: Process) {
        processes.add(process)
    }

    fun unregister(process: Process) {
        processes.remove(process)
    }

    fun killAll() {
        processes.toList().forEach(::killTree)
    }

    fun killReferencing(path: Path) {
        val marker = path.toAbsolutePath().toString()
        val self = ProcessHandle.current().pid()
        ProcessHandle.allProcesses()
            .filter { it.pid() != self && it.info().commandLine().orElse("").contains(marker) }
            .forEach { it.destroyForcibly() }
    }

    fun killTree(process: Process) {
        repeat(2) {
            process.toHandle().descendants().toList().reversed().forEach { it.destroyForcibly() }
        }
        process.destroyForcibly()
        process.waitFor()
    }
}
