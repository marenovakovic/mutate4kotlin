package mutate4kotlin.mutation

data class MutationSite(
    val displayId: String,
    val mutationId: String,
    val formId: String,
    val ruleId: String,
    val category: String,
    val description: String,
    val start: Int,
    val end: Int,
    val original: String,
    val replacement: String,
    val line: Int,
    val column: Int,
    val statementLines: IntRange,
    val formLines: IntRange,
)
