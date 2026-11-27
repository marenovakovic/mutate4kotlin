package mutate4kotlin.integration

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

class JvmMultiModuleTest {
    private val fixture = Fixture.create("jvm-multi")
    private val core = "libs/core/src/main/kotlin/com/example/core"

    @AfterTest
    fun cleanUp() = Fixture.delete(fixture)

    @Test
    fun `dependent modules run their own tasks from the root wrapper`() {
        val app = fixture.expect(3, "app/src/main/kotlin/com/example/app/Checkout.kt", "--max-workers", "2")
        assertTrue(app.contains(":app:test :app:koverXmlReport"))
        assertTrue(app.contains("M005  SURVIVED"))
        assertTrue(app.contains("NOT-VIABLE"))
        assertTrue(fixture.exists(".metrics/mutate/app/src/main/kotlin/com/example/app/Checkout.json"))

        val money = fixture.expect(0, "$core/Money.kt", "--max-workers", "2")
        assertTrue(money.contains(":libs:core:test"))
        assertTrue(money.contains("8/8 mutants killed"))
    }

    @Test
    fun `modules without kover fail loudly unless coverage is disabled`() {
        val plain = "nokover/src/main/kotlin/com/example/plain/Plain.kt"
        assertTrue(fixture.expect(1, plain, "--max-workers", "1").contains("Coverage command failed"))
        assertTrue(fixture.expect(1, plain, "--reuse-coverage").contains("does not exist"))
        assertTrue(fixture.expect(0, plain, "--no-coverage", "--max-workers", "1").contains("2/2 mutants killed"))
    }

    @Test
    fun `splitting a file keeps the recorded outcomes`() {
        fixture.expect(0, "$core/Money.kt", "--max-workers", "2")
        fixture.overlay("split/Money.kt", "$core/Money.kt")
        fixture.overlay("split/MoneyFormat.kt", "$core/MoneyFormat.kt")
        assertTrue(fixture.expect(0, "$core/MoneyFormat.kt", "--scan").contains("Changed mutation sites: 0"))
        assertTrue(fixture.expect(0, "$core/Money.kt").contains("No mutations to test."))
        assertTrue(fixture.expect(0, "$core/MoneyFormat.kt").contains("No mutations to test."))
        assertTrue(fixture.read(".metrics/mutate/$core/Money.json").contains("\"departed\""))
    }
}
