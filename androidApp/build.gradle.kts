plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.warchess.reborn"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.warchess.reborn"
        minSdk = 28
        targetSdk = 36
        versionCode = 3
        versionName = "1.2.0"
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug { applicationIdSuffix = ".debug" }
    }

    sourceSets {
        getByName("main") {
            manifest.srcFile("src/main/AndroidManifest.xml")
            java.srcDirs("../app/src/main/java")
            java.exclude("com/warchess/reborn/engine/**")
            java.exclude("com/warchess/reborn/ai/**")
            java.exclude("com/warchess/reborn/puzzles/**")
            java.exclude("com/warchess/reborn/campaign/**")
            java.exclude("com/warchess/reborn/network/NetworkProtocol.kt")
            res.srcDirs("../app/src/main/res")
            assets.srcDirs("../app/src/main/assets")
        }
        getByName("test") {
            java.srcDirs("../app/src/test/java")
            java.exclude("com/warchess/reborn/engine/**")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.filament.android)
    implementation(libs.filament.utils)
    implementation(libs.filament.gltfio)
    testImplementation(libs.junit)
    debugImplementation("androidx.compose.ui:ui-tooling")
}
