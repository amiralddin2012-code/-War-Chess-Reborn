plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
}

kotlin {
    androidTarget()
    sourceSets {
        commonMain.dependencies {
            // Pure Kotlin chess rules and search engine: shared by Android and future iOS.
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

android {
    namespace = "com.warchess.core"
    compileSdk = 36
    defaultConfig { minSdk = 28 }
}
