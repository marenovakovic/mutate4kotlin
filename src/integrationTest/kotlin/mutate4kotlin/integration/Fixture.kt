package mutate4kotlin.integration

import mutate4kotlin.exec.ProcessRunner
import mutate4kotlin.exec.ProjectFiles
import mutate4kotlin.project.Command
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.test.assertEquals

class Fixture private constructor(val root: Path, private val template: Path) {
    var output = ""
        private set

    fun run(vararg args: String): Int {
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val flags = if (Runtime.version().feature() >= 23) listOf("--sun-misc-unsafe-memory-access=allow") else emptyList()
        val result = ProcessRunner().run(Command.of(listOf(java) + flags + listOf("-jar", System.getProperty("mutate4kotlin.jar")) + args), root)
        output = result.output
        println("$ mutate4kotlin ${args.joinToString(" ")}  (exit ${result.exitCode})\n$output")
        return result.exitCode
    }

    fun expect(code: Int, vararg args: String): String {
        val actual = run(*args)
        assertEquals(code, actual, output)
        return output
    }

    fun overlay(fromTemplate: String, to: String) {
        Files.copy(template.resolve(fromTemplate), root.resolve(to), StandardCopyOption.REPLACE_EXISTING)
    }

    fun write(path: String, text: String) {
        Files.writeString(root.resolve(path), text)
    }

    fun read(path: String): String = Files.readString(root.resolve(path))

    fun exists(path: String): Boolean = Files.exists(root.resolve(path))

    companion object {
        private val extras = setOf("improved", "split")

        fun create(name: String, gradleVersion: String? = null, androidSdk: String? = null): Fixture {
            val template = Path.of(System.getProperty("mutate4kotlin.fixtures"), name)
            val tool = Path.of(System.getProperty("mutate4kotlin.wrapper"))
            val base = System.getProperty("mutate4kotlin.fixtureRoot")?.takeIf { it.isNotBlank() } ?: System.getProperty("java.io.tmpdir")
            val root = Path.of(base).resolve("$name-${UUID.randomUUID()}").toAbsolutePath()
            Files.walk(template).use { paths ->
                paths.filter { Files.isRegularFile(it) }.forEach { file ->
                    val relative = template.relativize(file)
                    if (relative.getName(0).toString() !in extras) {
                        val target = root.resolve(relative.invariantSeparatorsPathString)
                        Files.createDirectories(target.parent)
                        Files.copy(file, target)
                    }
                }
            }
            Files.createDirectories(root.resolve("gradle/wrapper"))
            Files.copy(tool.resolve("gradlew"), root.resolve("gradlew"), StandardCopyOption.COPY_ATTRIBUTES)
            Files.copy(tool.resolve("gradle/wrapper/gradle-wrapper.jar"), root.resolve("gradle/wrapper/gradle-wrapper.jar"))
            val properties = Files.readString(tool.resolve("gradle/wrapper/gradle-wrapper.properties"))
            val wrapper = gradleVersion?.let { properties.replace(Regex("gradle-[0-9.]+-bin"), "gradle-$it-bin") } ?: properties
            Files.writeString(root.resolve("gradle/wrapper/gradle-wrapper.properties"), wrapper)
            androidSdk?.let { Files.writeString(root.resolve("local.properties"), "sdk.dir=$it\n") }
            return Fixture(root, template)
        }

        fun delete(fixture: Fixture) = ProjectFiles.deleteTree(fixture.root)
    }
}
