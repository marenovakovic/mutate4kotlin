plugins {
    id("com.android.library")
    id("org.jetbrains.kotlinx.kover")
}

android {
    namespace = "com.example.feature"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
