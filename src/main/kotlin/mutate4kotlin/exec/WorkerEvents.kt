package mutate4kotlin.exec

import java.nio.file.Path

class WorkerEvents(
    val warmedUp: (timeoutMillis: Long) -> Unit = {},
    val retrying: (count: Int, timeoutMillis: Long) -> Unit = { _, _ -> },
    val result: (MutantResult) -> Unit = {},
    val cleanupFailed: (Path, Exception) -> Unit = { _, _ -> },
)
