package mutate4kotlin.support

import mutate4kotlin.mutation.MutationSite

fun site(formId: String, index: Int = 1, line: Int = 1, statement: IntRange = line..line, form: IntRange = line..line): MutationSite =
    MutationSite(
        displayId = "M%03d".format(index),
        mutationId = "$formId/arithmetic.plus-to-minus/$index",
        formId = formId,
        ruleId = "arithmetic.plus-to-minus",
        category = "arithmetic",
        description = "+ -> -",
        start = 0,
        end = 1,
        original = "+",
        replacement = "-",
        line = line,
        column = 1,
        statementLines = statement,
        formLines = form,
    )
