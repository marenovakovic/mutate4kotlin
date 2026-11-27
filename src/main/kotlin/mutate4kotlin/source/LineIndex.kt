package mutate4kotlin.source

class LineIndex(text: String) {
    private val lineStarts: IntArray = buildList {
        add(0)
        text.forEachIndexed { index, char -> if (char == '\n') add(index + 1) }
    }.toIntArray()

    fun lineOf(offset: Int): Int {
        val found = lineStarts.binarySearch(offset)
        return if (found >= 0) found + 1 else -found - 1
    }

    fun columnOf(offset: Int): Int = offset - lineStarts[lineOf(offset) - 1] + 1
}
