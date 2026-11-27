package mutate4kotlin.exec

import mutate4kotlin.project.BuildLayout
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

object ProjectFiles {
    const val VCS_DIRECTORY = ".git"
    private const val RETRY_DELAY_MILLIS = 500L
    private val ignoredDirectories = setOf(".gradle", ".kotlin", ".idea", ".metrics", "node_modules", ".cxx", ".externalNativeBuild", VCS_DIRECTORY)

    fun isIgnoredDirectory(directory: Path): Boolean {
        val name = directory.fileName?.toString() ?: return false
        if (name in ignoredDirectories) return true
        return name == "build" && directory.parent?.let(BuildLayout::isProjectDir) == true
    }

    fun newestModification(root: Path): Long {
        var newest = 0L
        visit(root, onFile = { _, attributes -> newest = maxOf(newest, attributes.lastModifiedTime().toMillis()) })
        return newest
    }

    fun visit(
        root: Path,
        onDirectory: (Path) -> Unit = {},
        onIgnored: (Path) -> Unit = {},
        onFile: (Path, BasicFileAttributes) -> Unit,
    ) {
        Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (dir != root && isIgnoredDirectory(dir)) {
                    onIgnored(dir)
                    return FileVisitResult.SKIP_SUBTREE
                }
                onDirectory(dir)
                return FileVisitResult.CONTINUE
            }

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (attrs.isDirectory && isIgnoredDirectory(file)) {
                    onIgnored(file)
                } else {
                    onFile(file, attrs)
                }
                return FileVisitResult.CONTINUE
            }
        })
    }

    fun deleteTree(root: Path, attempts: Int = 1) {
        repeat(attempts - 1) {
            try {
                deleteOnce(root)
                return
            } catch (_: IOException) {
                Thread.sleep(RETRY_DELAY_MILLIS)
            }
        }
        deleteOnce(root)
    }

    private fun deleteOnce(root: Path) {
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) return
        Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                Files.deleteIfExists(file)
                return FileVisitResult.CONTINUE
            }

            override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
                Files.deleteIfExists(dir)
                return FileVisitResult.CONTINUE
            }
        })
    }
}
