plugins {
    kotlin("jvm") version "2.3.20"
    id("org.jetbrains.kotlinx.kover") version "0.9.11"
}

dependencies {
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

tasks.test {
    useJUnitPlatform()
}
