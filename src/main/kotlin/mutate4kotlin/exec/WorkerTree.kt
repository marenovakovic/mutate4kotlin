package mutate4kotlin.exec

import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.StandardCopyOption

object WorkerTree {
    fun copy(root: Path, target: Path) {
        Files.createDirectories(target)
        ProjectFiles.visit(
            root,
            onDirectory = { dir -> Files.createDirectories(target.resolve(root.relativize(dir).toString())) },
            onIgnored = { dir ->
                if (dir.fileName.toString() == ProjectFiles.VCS_DIRECTORY) {
                    Files.createSymbolicLink(target.resolve(root.relativize(dir).toString()), dir.toAbsolutePath())
                }
            },
            onFile = { file, _ ->
                Files.copy(
                    file,
                    target.resolve(root.relativize(file).toString()),
                    StandardCopyOption.COPY_ATTRIBUTES,
                    LinkOption.NOFOLLOW_LINKS,
                )
            },
        )
    }
}
