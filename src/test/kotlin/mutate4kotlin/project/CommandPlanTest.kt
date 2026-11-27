package mutate4kotlin.project

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommandPlanTest {
    private val root = Path.of("/work")
    private val jvm = BuildLayout(root, root.resolve("core"), ":core", android = false, wrapper = root.resolve("gradlew"), gradle = true)
    private val android = jvm.copy(moduleDir = root.resolve("feature"), projectPath = ":feature", android = true)

    @Test
    fun `jvm modules run their own test and kover tasks`() {
        val plan = CommandPlan.resolve(jvm, null, null, null, noCoverage = false, variant = null)
        assertEquals(listOf("/work/gradlew", "--console=plain", "--build-cache", ":core:test"), plan.test.argv)
        assertEquals("./gradlew --console=plain --build-cache :core:test :core:koverXmlReport", plan.coverage!!.display)
        assertEquals(root.resolve("core/build/reports/kover/report.xml"), plan.coverageReport)
    }

    @Test
    fun `android modules use variant unit tests and variant reports`() {
        val debug = CommandPlan.resolve(android, null, null, null, noCoverage = false, variant = null)
        assertEquals(":feature:testDebugUnitTest", debug.test.argv.last())
        assertEquals(listOf(":feature:testDebugUnitTest", ":feature:koverXmlReportDebug"), debug.coverage!!.argv.takeLast(2))
        assertEquals(root.resolve("feature/build/reports/kover/reportDebug.xml"), debug.coverageReport)
        val release = CommandPlan.resolve(android, null, null, null, noCoverage = false, variant = "release")
        assertEquals(":feature:testReleaseUnitTest", release.test.argv.last())
        assertEquals(root.resolve("feature/build/reports/kover/reportRelease.xml"), release.coverageReport)
    }

    @Test
    fun `custom commands run through the shell`() {
        val plan = CommandPlan.resolve(jvm, "make test", "make cov", root.resolve("cov.xml"), noCoverage = false, variant = null)
        assertEquals(listOf("/bin/sh", "-c", "make test"), plan.test.argv)
        assertEquals("make cov", plan.coverage!!.display)
        assertEquals(root.resolve("cov.xml"), plan.coverageReport)
        val disabled = CommandPlan.resolve(jvm, "make test", null, null, noCoverage = true, variant = null)
        assertNull(disabled.coverage)
    }

    @Test
    fun `missing wrapper is a configuration error and never falls back to a global gradle`() {
        val error = assertFailsWith<ConfigurationException> {
            CommandPlan.resolve(jvm.copy(wrapper = null), null, null, null, noCoverage = false, variant = null)
        }
        assertTrue(error.message!!.contains("No executable Gradle wrapper"))
        CommandPlan.resolve(jvm.copy(wrapper = null), "make test", null, null, noCoverage = true, variant = null)
    }
}
