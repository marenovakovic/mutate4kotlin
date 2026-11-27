package mutate4kotlin.exec

import mutate4kotlin.mutation.MutationSite

data class MutantResult(
    val site: MutationSite,
    val status: MutantStatus,
    val durationMillis: Long,
    val timeoutMillis: Long,
)
