package mutate4kotlin.project

data class Command(val argv: List<String>, val display: String) {
    companion object {
        fun shell(text: String): Command = Command(listOf("/bin/sh", "-c", text), text)

        fun of(argv: List<String>, display: String = argv.joinToString(" ")): Command = Command(argv, display)
    }
}
