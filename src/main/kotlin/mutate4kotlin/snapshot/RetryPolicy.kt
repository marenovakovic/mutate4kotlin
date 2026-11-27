package mutate4kotlin.snapshot

import mutate4kotlin.mutation.MutationSite

object RetryPolicy {
    fun sitesToRetry(sites: List<MutationSite>, formHashes: Map<String, String>, prior: PriorState?): List<MutationSite> {
        if (prior == null) return sites
        return sites.filterNot { site ->
            prior.isUnchanged(site.formId, formHashes[site.formId]) && prior.outcomes[site.mutationId]?.settled == true
        }
    }
}
