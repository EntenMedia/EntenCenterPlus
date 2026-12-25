plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kapt)
}

android {
    namespace = "de.entencenter.core"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        targetSdk = 35
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    buildFeatures {
        compose = false
    }
}

dependencies {
    implementation(libs.bundles.core)
    implementation(libs.material)

    implementation(libs.room.runtime)
    kapt(libs.room.compiler)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.common)
    implementation(libs.media3.datasource)

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.serialization.kotlinx.serialization)

    implementation(libs.smbj)
}
