package mutate4kotlin.exec

import mutate4kotlin.mutation.MutationSite
import mutate4kotlin.mutation.Mutator
import mutate4kotlin.project.Command
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.time.Duration
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class WorkerPool(private val runner: ProcessRunner, private val events: WorkerEvents) {
    fun run(
        root: Path,
        sourceRelative: Path,
        originalText: String,
        sites: List<MutationSite>,
        workers: Int,
        test: Command,
        timeoutFactor: Int,
    ): List<MutantResult> {
        val base = root.resolve("build/mutate4kotlin")
        val runRoot = base.resolve("run-${UUID.randomUUID()}")
        val cleanup = Thread { ProjectFiles.deleteTree(runRoot) }
        Runtime.getRuntime().addShutdownHook(cleanup)
        val pool = Executors.newFixedThreadPool(workers)
        try {
            val workerRoots = (1..workers).map { runRoot.resolve("worker-$it") }
            parallel(pool, workerRoots) { WorkerTree.copy(root, it) }
            val warmups = parallel(pool, workerRoots) { runner.run(test, it) }
            warmups.firstOrNull { !it.passed }?.let {
                throw WorkerSetupException("The unmutated tests fail inside a worker copy of $root.", it.output)
            }
            val budget = TimeoutBudget(timeoutFactor, warmups.maxOf { it.durationMillis })
            events.warmedUp(budget.current())
            val workerSet = workerRoots.map { Worker(it, it.resolve(sourceRelative.toString()), originalText) }
            val first = drain(pool, workerSet, sites, test, budget)
            val retry = first.filter(budget::needsRetry)
            if (retry.isEmpty()) return ordered(sites, first)
            events.retrying(retry.size, budget.current())
            val retried = drain(pool, workerSet, retry.map { it.site }, test, budget).associateBy { it.site.mutationId }
            return ordered(sites, first.map { retried[it.site.mutationId] ?: it })
        } finally {
            pool.shutdownNow()
            Runtime.getRuntime().removeShutdownHook(cleanup)
            release(base, runRoot)
        }
    }

    private fun release(base: Path, runRoot: Path) {
        try {
            LiveProcesses.killReferencing(runRoot)
            ProjectFiles.deleteTree(runRoot, attempts = CLEANUP_ATTEMPTS)
            Files.list(base).use { if (!it.findAny().isPresent) Files.deleteIfExists(base) }
        } catch (error: Exception) {
            events.cleanupFailed(runRoot, error)
        }
    }

    private fun drain(pool: ExecutorService, workers: List<Worker>, sites: List<MutationSite>, test: Command, budget: TimeoutBudget): List<MutantResult> {
        val queue = ConcurrentLinkedQueue(sites)
        return parallel(pool, workers) { it.drain(queue, test, budget) }.flatten()
    }

    private fun ordered(sites: List<MutationSite>, results: List<MutantResult>): List<MutantResult> {
        val order = sites.withIndex().associate { it.value.mutationId to it.index }
        return results.sortedBy { order.getValue(it.site.mutationId) }
    }

    private inner class Worker(private val root: Path, private val file: Path, private val originalText: String) {
        private var stamp = 0L

        fun drain(queue: ConcurrentLinkedQueue<MutationSite>, test: Command, budget: TimeoutBudget): List<MutantResult> {
            val results = mutableListOf<MutantResult>()
            while (true) {
                val site = queue.poll() ?: break
                write(Mutator.apply(originalText, site))
                val timeout = budget.current()
                val outcome = runner.run(test, root, Duration.ofMillis(timeout))
                if (outcome.timedOut) LiveProcesses.killReferencing(root)
                val result = MutantResult(site, MutantStatus.of(outcome), outcome.durationMillis, timeout)
                budget.observe(result)
                synchronized(events) { events.result(result) }
                results += result
            }
            return results
        }

        private fun write(text: String) {
            Files.writeString(file, text)
            stamp = maxOf(System.currentTimeMillis(), stamp + STAMP_STEP_MILLIS)
            Files.setLastModifiedTime(file, FileTime.fromMillis(stamp))
        }
    }

    private fun <T, R> parallel(pool: ExecutorService, items: List<T>, task: (T) -> R): List<R> {
        val futures = items.map { item -> pool.submit<R> { task(item) } }
        try {
            return futures.map { it.get() }
        } catch (error: ExecutionException) {
            futures.forEach { it.cancel(true) }
            throw error.cause ?: error
        }
    }

    companion object {
        const val STAMP_STEP_MILLIS = 2_000L
        const val CLEANUP_ATTEMPTS = 10
    }
}
