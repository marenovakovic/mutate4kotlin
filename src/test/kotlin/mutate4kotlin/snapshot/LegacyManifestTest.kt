package mutate4kotlin.snapshot

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LegacyManifestTest {
    @Test
    fun `strips a trailing embedded manifest block`() {
        val text = "fun f() = 1\n\n/* mutate4kotlin-manifest\nversion=1\nscope.0=abc\n*/\n"
        assertEquals("fun f() = 1\n", LegacyManifest.strip(text))
    }

    @Test
    fun `leaves sources without a block alone`() {
        assertNull(LegacyManifest.strip("fun f() = 1\n/* other */\n"))
    }
}
