package mutate4kotlin.exec

import mutate4kotlin.project.Command
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProcessRunnerTest {
    @TempDir
    lateinit var dir: Path
    private val runner = ProcessRunner()

    @Test
    fun `captures exit code and combined output in the working directory`() {
        val result = runner.run(Command.shell("pwd; echo out; echo err >&2; exit 3"), dir)
        assertEquals(3, result.exitCode)
        assertFalse(result.timedOut)
        assertTrue(result.output.contains(dir.toRealPath().toString()))
        assertTrue(result.output.contains("out") && result.output.contains("err"))
    }

    @Test
    fun `large output does not deadlock`() {
        val result = runner.run(Command.shell("head -c 3000000 /dev/zero | tr '\\0' 'x'; echo done"), dir, Duration.ofSeconds(30))
        assertEquals(0, result.exitCode)
        assertTrue(result.output.endsWith("done\n"))
    }

    @Test
    fun `timeouts kill the whole process tree`() {
        val marker = dir.resolve("child.pid")
        val result = runner.run(Command.shell("sh -c 'echo \$\$ > $marker; exec sleep 60' & wait"), dir, Duration.ofMillis(1500))
        assertTrue(result.timedOut)
        assertEquals(124, result.exitCode)
        val pid = Files.readString(marker).trim().toLong()
        val deadline = System.currentTimeMillis() + 5_000
        while (ProcessHandle.of(pid).map { it.isAlive }.orElse(false) && System.currentTimeMillis() < deadline) Thread.sleep(50)
        assertFalse(ProcessHandle.of(pid).map { it.isAlive }.orElse(false), "grandchild $pid survived the timeout")
    }

    @Test
    fun `missing executables are reported instead of thrown`() {
        val result = runner.run(Command.of(listOf("/nonexistent/gradle", "test")), dir)
        assertEquals(127, result.exitCode)
        assertTrue(result.output.contains("Cannot start"))
    }

    @Test
    fun `stdin is closed`() {
        assertEquals(0, runner.run(Command.shell("cat"), dir, Duration.ofSeconds(10)).exitCode)
    }
}
