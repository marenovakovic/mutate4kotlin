package mutate4kotlin.coverage

import mutate4kotlin.support.koverXml
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KoverReportTest {
    @TempDir
    lateinit var dir: Path

    @Test
    fun `reads line records by package and file name`() {
        val path = dir.resolve("report.xml")
        Files.writeString(path, koverXml("com/example/pricing", "Pricing.kt", mapOf(3 to 4, 5 to 0)))
        val report = KoverReport.parse(path)
        assertEquals(
            mapOf(3 to LineRecord(4, 0), 5 to LineRecord(0, 2)),
            report.linesFor("com.example.pricing", "Pricing.kt"),
        )
        assertNull(report.linesFor("com.example", "Pricing.kt"))
    }

    @Test
    fun `default package files are keyed by name`() {
        val path = dir.resolve("report.xml")
        Files.writeString(path, koverXml("", "Main.kt", mapOf(1 to 1)))
        assertEquals(mapOf(1 to LineRecord(1, 0)), KoverReport.parse(path).linesFor("", "Main.kt"))
    }
}
