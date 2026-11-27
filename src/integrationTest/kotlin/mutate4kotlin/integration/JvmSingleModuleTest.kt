package mutate4kotlin.integration

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JvmSingleModuleTest {
    private val fixture = Fixture.create("jvm-single")
    private val source = "src/main/kotlin/fixture/Pricing.kt"
    private val snapshot = ".metrics/mutate/src/main/kotlin/fixture/Pricing.json"

    @AfterTest
    fun cleanUp() = Fixture.delete(fixture)

    @Test
    fun `survivors and uncovered fail, improved tests pass differentially, then nothing is left`() {
        val first = fixture.expect(3, source, "--max-workers", "2")
        assertTrue(first.contains("Coverage Gaps (2 mutations on uncovered lines)"))
        assertTrue(first.contains("M010  SURVIVED"))
        assertTrue(first.contains("M016  TIMEOUT"))
        assertTrue(first.contains("M020  NOT-VIABLE"))
        assertTrue(first.contains("18/19 mutants killed"))
        assertTrue(fixture.read(snapshot).contains("\"survived\""))
        assertFalse(fixture.exists("build/mutate4kotlin"))

        fixture.overlay("improved/PricingTest.kt", "src/test/kotlin/fixture/PricingTest.kt")
        val second = fixture.expect(0, source, "--max-workers", "2")
        assertTrue(second.contains("Running 3 mutants"))
        assertTrue(second.contains("3/3 mutants killed"))

        assertTrue(fixture.expect(0, source, "--max-workers", "2").contains("No mutations to test."))
        assertTrue(fixture.expect(0, source, "--scan").contains("Changed mutation sites: 0"))
    }

    @Test
    fun `failing baseline and missing wrapper fail without touching the snapshot`() {
        fixture.write("src/test/kotlin/fixture/Broken.kt", "package com.example.pricing\nclass Broken { @kotlin.test.Test fun fails() { kotlin.test.fail(\"no\") } }\n")
        assertTrue(fixture.expect(2, source, "--max-workers", "1").contains("Baseline FAIL"))
        java.nio.file.Files.delete(fixture.root.resolve("gradlew"))
        assertTrue(fixture.expect(1, source).contains("No executable Gradle wrapper"))
        assertFalse(fixture.exists(snapshot))
    }
}
