package mutate4kotlin.engine

import mutate4kotlin.cli.Options
import mutate4kotlin.mutation.MutationSite

object Selection {
    fun differential(options: Options, hasPrior: Boolean): Boolean =
        options.mutation == null && options.lines == null && !options.mutateAll && (options.sinceLastRun || hasPrior)

    fun matchesMutation(site: MutationSite, selector: String): Boolean =
        site.displayId == selector || site.mutationId == selector

    fun scope(sites: List<MutationSite>, options: Options): List<MutationSite> = sites.filter { site ->
        (options.mutation == null || matchesMutation(site, options.mutation)) &&
            (options.lines == null || site.line in options.lines)
    }

    fun filterDescription(options: Options, count: Int): String? = when {
        options.mutation != null -> "Filtering to mutation ${options.mutation} -> $count mutation(s) to test."
        options.lines != null -> "Filtering to lines ${options.lines.sorted().joinToString(",")} -> $count mutation(s) to test."
        else -> null
    }
}
