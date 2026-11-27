import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import java.time.Duration

plugins {
    kotlin("jvm") version "2.3.20"
    kotlin("plugin.serialization") version "2.3.20"
    application
}

group = "tech.mapps"
version = "0.2.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.3.20")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    testImplementation(kotlin("test"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        allWarningsAsErrors.set(true)
        optIn.addAll("org.jetbrains.kotlin.K1Deprecation", "kotlin.RequiresOptIn")
    }
}

application {
    mainClass.set("mutate4kotlin.cli.MainKt")
}

sourceSets {
    create("integrationTest") {
        compileClasspath += sourceSets.main.get().output + sourceSets.test.get().output
        runtimeClasspath += sourceSets.main.get().output + sourceSets.test.get().output
    }
}

configurations.named("integrationTestImplementation") {
    extendsFrom(configurations.testImplementation.get())
}
configurations.named("integrationTestRuntimeOnly") {
    extendsFrom(configurations.testRuntimeOnly.get())
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    archiveFileName.set("mutate4kotlin.jar")
    manifest {
        attributes["Main-Class"] = "mutate4kotlin.cli.MainKt"
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
}

tasks.register<Test>("integrationTest") {
    description = "Runs mutate4kotlin end to end against real Gradle fixture projects."
    group = "verification"
    testClassesDirs = sourceSets["integrationTest"].output.classesDirs
    classpath = sourceSets["integrationTest"].runtimeClasspath
    useJUnitPlatform()
    dependsOn(tasks.jar)
    systemProperty("mutate4kotlin.jar", tasks.jar.get().archiveFile.get().asFile.absolutePath)
    systemProperty("mutate4kotlin.fixtures", layout.projectDirectory.dir("src/integrationTest/fixtures").asFile.absolutePath)
    systemProperty("mutate4kotlin.wrapper", layout.projectDirectory.asFile.absolutePath)
    systemProperty("mutate4kotlin.fixtureRoot", providers.gradleProperty("mutate4kotlin.fixtureRoot").getOrElse(""))
    maxParallelForks = 1
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = false
        exceptionFormat = TestExceptionFormat.FULL
    }
    timeout.set(Duration.ofMinutes(40))
}
