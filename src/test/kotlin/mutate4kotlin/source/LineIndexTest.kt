package mutate4kotlin.source

import kotlin.test.Test
import kotlin.test.assertEquals

class LineIndexTest {
    private val index = LineIndex("ab\ncd\n\nef")

    @Test
    fun `maps offsets to lines and columns`() {
        assertEquals(1 to 1, index.lineOf(0) to index.columnOf(0))
        assertEquals(1 to 3, index.lineOf(2) to index.columnOf(2))
        assertEquals(2 to 1, index.lineOf(3) to index.columnOf(3))
        assertEquals(3 to 1, index.lineOf(6) to index.columnOf(6))
        assertEquals(4 to 2, index.lineOf(8) to index.columnOf(8))
    }
}
