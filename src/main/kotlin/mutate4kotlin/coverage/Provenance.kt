package mutate4kotlin.coverage

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path

@Serializable
data class Provenance(val coverageCommand: String, val testCommand: String) {
    companion object {
        private val json = Json { prettyPrint = true }

        fun pathFor(report: Path): Path = report.resolveSibling("${report.fileName}.mutate4kotlin.json")

        fun read(report: Path): Provenance? = try {
            json.decodeFromString(serializer(), Files.readString(pathFor(report)))
        } catch (_: Exception) {
            null
        }

        fun write(report: Path, provenance: Provenance) {
            Files.writeString(pathFor(report), json.encodeToString(serializer(), provenance) + "\n")
        }
    }
}
