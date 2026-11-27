package mutate4kotlin.mutation

object Mutator {
    fun render(text: String, start: Int, end: Int, replacement: String): String =
        text.substring(0, start) + replacement + text.substring(end)

    fun apply(text: String, site: MutationSite): String {
        if (site.end > text.length || text.substring(site.start, site.end) != site.original) {
            throw EngineException("Mutation target mismatch for ${site.displayId} (${site.mutationId}) at ${site.line}:${site.column}")
        }
        return render(text, site.start, site.end, site.replacement)
    }
}
