package mutate4kotlin.support

import mutate4kotlin.mutation.Analysis
import mutate4kotlin.mutation.MutationSite

data class Mutant(val rule: String, val original: String, val replacement: String)

fun analyze(text: String): Analysis = Analysis.of("Sample.kt", text)

fun sitesOf(text: String): List<MutationSite> = analyze(text).sites

fun mutantsOf(text: String): List<Mutant> = sitesOf(text).map { Mutant(it.ruleId, it.original, it.replacement) }

fun rulesOf(text: String): List<String> = sitesOf(text).map { it.ruleId }
