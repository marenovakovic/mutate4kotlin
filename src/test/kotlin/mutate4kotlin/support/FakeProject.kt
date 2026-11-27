package mutate4kotlin.support

import mutate4kotlin.cli.Cli
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

class FakeProject(val root: Path) {
    val source = "src/main/kotlin/demo/Calc.kt"
    var output = ""
        private set

    init {
        write("settings.gradle.kts", "rootProject.name = \"fake\"\n")
        write("build.gradle.kts", "")
        write(source, "package demo\n\nfun add(a: Int, b: Int): Int = a + b\n\nfun neg(x: Boolean): Boolean = !x\n")
        executable(
            "gradlew",
            """
            #!/bin/sh
            echo "${'$'}@" >> "${'$'}(dirname "${'$'}0")/invocations.log"
            cover=
            for arg in "${'$'}@"; do case "${'$'}arg" in *koverXmlReport*) cover=1 ;; esac; done
            if [ -n "${'$'}cover" ] && [ -f fail-coverage ]; then echo "coverage broke"; exit 9; fi
            ./check.sh || exit 1
            if [ -n "${'$'}cover" ]; then mkdir -p build/reports/kover && cp coverage.xml build/reports/kover/report.xml; fi
            """.trimIndent() + "\n",
        )
        coverLines(3, 5)
        killEverything()
    }

    fun write(path: String, text: String) {
        val file = root.resolve(path)
        Files.createDirectories(file.parent)
        Files.writeString(file, text)
    }

    fun read(path: String): String = Files.readString(root.resolve(path))

    fun exists(path: String): Boolean = Files.exists(root.resolve(path))

    fun executable(path: String, text: String) {
        write(path, text)
        Files.setPosixFilePermissions(root.resolve(path), PosixFilePermissions.fromString("rwxr-xr-x"))
    }

    fun check(script: String) = executable("check.sh", "#!/bin/sh\nfile=$source\n$script\n")

    fun killEverything() = check("grep -q 'Int = a + b\$' \$file && grep -q 'Boolean = !x\$' \$file")

    fun coverLines(vararg lines: Int) = write("coverage.xml", koverXml("demo", "Calc.kt", listOf(3, 5).associateWith { if (it in lines) 1 else 0 }))

    fun run(vararg args: String): Int {
        val bytes = ByteArrayOutputStream()
        val code = Cli(PrintStream(bytes, true), root, defaultWorkers = 2).run(listOf(source) + args)
        output = bytes.toString()
        return code
    }
}
