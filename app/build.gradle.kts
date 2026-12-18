plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "fr.antoinehory.greenbeedarts"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "fr.antoinehory.greenbeedarts"
        minSdk = 29
        targetSdk = 37
        versionCode = 6
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // ADR-010 : optimisation R8 globale sans packageScope partiel
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.services.games.v2)
    implementation(libs.play.services.nearby)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// Générateur automatisé d'assets Play Store & Play Console (ADR-013)
val isGeneratingPlayStoreAssets =
    gradle.startParameter.taskNames.any { it.contains("generatePlayStoreAssets") }
val isOnlyGeneratingPlayStoreAssets =
    isGeneratingPlayStoreAssets && gradle.startParameter.taskNames.all { it.contains("generatePlayStoreAssets") }

tasks.withType<Test>().configureEach {
    systemProperty("greenbee.projectRoot", rootProject.projectDir.absolutePath)
    systemProperty("greenbee.forceRegenIcons", (project.findProperty("forceRegenIcons") as? String) ?: "false")
    systemProperty("greenbee.writeAssets", isGeneratingPlayStoreAssets.toString())
    if (isGeneratingPlayStoreAssets) {
        outputs.upToDateWhen { false }
    }
    if (isOnlyGeneratingPlayStoreAssets) {
        filter {
            includeTestsMatching("fr.antoinehory.greenbeedarts.tools.PlayStoreAssetGeneratorTest")
        }
    }
}

tasks.register("generatePlayStoreAssets") {
    group = "playstore"
    description = "Génère à la volée tous les assets Play Store & Play Console (icônes, screenshots 5 langues, PLAY_STORE.md, Release Notes XML, CSV & ZIP)."
    dependsOn("testDebugUnitTest")
}
