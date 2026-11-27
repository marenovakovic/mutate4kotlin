package mutate4kotlin.mutation

import mutate4kotlin.source.Form
import mutate4kotlin.source.FormLocator
import mutate4kotlin.source.KotlinParser
import mutate4kotlin.source.ParsedSource
import mutate4kotlin.source.TokenHash

class Analysis(
    val source: ParsedSource,
    val forms: List<Form>,
    val sites: List<MutationSite>,
    val moduleHash: String,
) {
    val formHashes: Map<String, String> = forms.associate { it.id to it.hash }

    companion object {
        fun of(fileName: String, text: String): Analysis {
            val source = KotlinParser.parse(fileName, text)
            val forms = FormLocator.locate(source)
            return Analysis(source, forms.forms, SiteScanner.scan(source, forms), TokenHash.of(source.file))
        }
    }
}
