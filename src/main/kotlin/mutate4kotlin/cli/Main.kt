package mutate4kotlin.cli

import mutate4kotlin.exec.LiveProcesses
import java.nio.file.Path
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    Runtime.getRuntime().addShutdownHook(Thread { LiveProcesses.killAll() })
    val code = try {
        Cli(System.out, Path.of("").toAbsolutePath()).run(args.toList())
    } catch (error: Throwable) {
        System.out.flush()
        System.err.println("Internal mutation error: $error")
        error.printStackTrace()
        4
    }
    System.out.flush()
    exitProcess(code)
}
