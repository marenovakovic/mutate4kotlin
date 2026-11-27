package mutate4kotlin.exec

class TimeoutBudget(private val factor: Int, baselineMillis: Long) {
    private var longest = baselineMillis

    @Synchronized
    fun current(): Long = maxOf(MIN_TIMEOUT_MILLIS, factor.toLong() * longest)

    @Synchronized
    fun observe(result: MutantResult) {
        if (result.status != MutantStatus.TIMEOUT) longest = maxOf(longest, result.durationMillis)
    }

    fun needsRetry(result: MutantResult): Boolean = result.status == MutantStatus.TIMEOUT && result.timeoutMillis < current()

    companion object {
        const val MIN_TIMEOUT_MILLIS = 20_000L
    }
}
