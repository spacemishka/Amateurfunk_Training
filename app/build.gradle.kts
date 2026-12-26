plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.ksp)
    alias(libs.plugins.kotlin.serialization)
}

// ---------------------------------------------------------------------------
// Versionsableitung aus dem Git-Tag
// ---------------------------------------------------------------------------
// Lokale/Debug-Builds sollen die reale Version melden statt eines veralteten
// Hartwerts: Das neueste erreichbare Git-Tag (z.B. "v1.0.7") liefert den
// versionName, die Commit-Anzahl (wie im CI) den versionCode.
// Die CI ueberschreibt beides per -PversionName / -PversionCode. Faellt git
// fehl (Build ohne .git-Historie), greifen die Fallbacks 20 / "1.0".
val repoDir = rootDir
// providers.exec() wird vom Configuration Cache getrackt - im Gegensatz zu
// rohem ProcessBuilder/Runtime.exec, was das Abspeichern des Configuration
// Cache bricht ("external process started").
val gitOutputLine: (List<String>) -> String? = { args ->
    runCatching {
        providers.exec {
            commandLine(listOf("git") + args)
            workingDir(repoDir)
        }.standardOutput.asText.get().trim()
    }.getOrNull()?.takeIf { it.isNotEmpty() }
}
val gitVersionName = gitOutputLine(listOf("describe", "--tags", "--abbrev=0"))
    ?.removePrefix("v")
    ?.takeIf { it.isNotBlank() }
val gitVersionCode = gitOutputLine(listOf("rev-list", "--count", "HEAD"))?.toIntOrNull()

android {
    namespace = "com.spacemishka.app.amateurfunktraining"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.spacemishka.app.amateurfunktraining"
        minSdk = 31
        targetSdk = 37
        manifestPlaceholders["app_name_flavor"] = "Amateurfunk Training"
        // versionCode und versionName werden im CI durch `-PversionCode` / `-PversionName` überschrieben.
        // Lokal wird die Version aus dem neuesten Git-Tag abgeleitet (Fallback: 20 / "1.0").
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull()
            ?: gitVersionCode ?: 20
        versionName = (project.findProperty("versionName") as String?)
            ?: gitVersionName ?: "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "edition"
    productFlavors {
        create("standard") {
            dimension = "edition"
            buildConfigField("boolean", "FEATURE_MORSE", "false")
        }
        create("full") {
            dimension = "edition"
            applicationIdSuffix = ".full"
            manifestPlaceholders["app_name_flavor"] = "Amateurfunk (CW)"
            buildConfigField("boolean", "FEATURE_MORSE", "true")
            versionNameSuffix = "-full"
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)

    // Room Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Navigation Compose
    implementation(libs.androidx.navigation.compose)

    // WorkManager (taegliche Lern-Erinnerung)
    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.uiautomator)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}