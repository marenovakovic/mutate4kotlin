package mutate4kotlin.integration

import org.junit.jupiter.api.Assumptions.assumeTrue
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

class AndroidMultiModuleTest {
    private val sdk: String? = System.getenv("ANDROID_HOME")?.takeIf { Files.isDirectory(Path.of(it)) }
    private var fixture: Fixture? = null

    @AfterTest
    fun cleanUp() {
        fixture?.let(Fixture::delete)
    }

    @Test
    fun `android library and application modules use variant tasks and reports`() {
        assumeTrue(sdk != null, "ANDROID_HOME is not set to an Android SDK")
        val project = Fixture.create("android-multi", gradleVersion = "9.8.2", androidSdk = sdk)
        fixture = project
        val feature = project.expect(3, "feature/src/main/kotlin/com/example/feature/Scoring.kt", "--max-workers", "2")
        assertTrue(feature.contains(":feature:testDebugUnitTest :feature:koverXmlReportDebug"))
        assertTrue(feature.contains("M008  SURVIVED"))
        assertTrue(feature.contains("11/12 mutants killed"))
        assertTrue(project.exists("feature/build/reports/kover/reportDebug.xml"))

        val app = project.expect(3, "app/src/main/kotlin/com/example/app/Greeting.kt", "--max-workers", "2")
        assertTrue(app.contains(":app:testDebugUnitTest"))
        assertTrue(app.contains("4/5 mutants killed"))

        val retry = project.expect(3, "feature/src/main/kotlin/com/example/feature/Scoring.kt", "--max-workers", "1", "--reuse-coverage")
        assertTrue(retry.contains("Running 1 mutants"))
    }
}
