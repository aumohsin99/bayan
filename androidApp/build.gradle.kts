plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.aumohsin99.bayan"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.aumohsin99.bayan"
        minSdk = 26
        targetSdk = 37
        // CI passes these for releases; local builds use the defaults.
        versionCode = providers.gradleProperty("BAYAN_VERSION_CODE").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("BAYAN_VERSION_NAME").orNull ?: "0.1.0"
    }

    // Release signing: values come from the user's ~/.gradle/gradle.properties, never from the repo.
    val keystorePath = providers.gradleProperty("BAYAN_KEYSTORE").orNull
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.gradleProperty("BAYAN_KEYSTORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("BAYAN_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("BAYAN_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            // R8 off until keep rules for Koin, Tink and kotlinx.serialization are written and tested.
            optimization {
                enable = false
            }
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.koin.androidx.workmanager)
    implementation(libs.tink.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
