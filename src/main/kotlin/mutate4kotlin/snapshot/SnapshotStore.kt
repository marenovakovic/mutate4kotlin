package mutate4kotlin.snapshot

import kotlinx.serialization.json.Json
import mutate4kotlin.project.ConfigurationException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.extension
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile

class SnapshotStore(private val root: Path) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    val metricsRoot: Path = root.resolve(".metrics").resolve("mutate")

    fun relativeSource(source: Path): String = root.relativize(source).invariantSeparatorsPathString

    fun pathFor(source: Path): Path {
        val relative = relativeSource(source)
        require(!relative.startsWith("..")) { "Source $source is outside the project root $root" }
        return metricsRoot.resolve(relative.removeSuffix(".kt") + ".json")
    }

    fun read(source: Path): Snapshot? = readFile(pathFor(source))

    fun readFile(path: Path): Snapshot? {
        if (!path.isRegularFile()) return null
        val snapshot = try {
            json.decodeFromString(Snapshot.serializer(), Files.readString(path))
        } catch (error: Exception) {
            throw ConfigurationException("Snapshot $path is not readable (${error.message}). Snapshots are tool-owned; restore it from version control.")
        }
        if (snapshot.version > Snapshot.CURRENT_VERSION) {
            throw ConfigurationException("Snapshot $path has version ${snapshot.version}; this mutate4kotlin supports ${Snapshot.CURRENT_VERSION}.")
        }
        return snapshot
    }

    fun write(source: Path, snapshot: Snapshot): Path {
        val target = pathFor(source)
        Files.createDirectories(target.parent)
        val temporary = Files.createTempFile(target.parent, ".snapshot-", ".tmp")
        try {
            Files.writeString(temporary, json.encodeToString(Snapshot.serializer(), snapshot) + "\n")
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            Files.deleteIfExists(temporary)
        }
        return target
    }

    fun others(source: Path): List<Path> {
        if (!Files.isDirectory(metricsRoot)) return emptyList()
        val own = pathFor(source)
        Files.walk(metricsRoot).use { paths ->
            return paths.filter { it.isRegularFile() && it.extension == "json" && it != own }.sorted().toList()
        }
    }

    fun sourceOf(snapshot: Snapshot): Path = root.resolve(snapshot.source).normalize()
}
