package mutate4kotlin.snapshot

object LegacyManifest {
    private val block = Regex("""\n*/\* mutate4kotlin-manifest\n[\s\S]*?\*/\s*$""")

    fun strip(text: String): String? {
        val match = block.find(text) ?: return null
        return text.substring(0, match.range.first).trimEnd() + "\n"
    }
}
