gradle/libs.versions.toml
[versions]
agp = "8.2.0"
kotlin = "1.9.22"
hilt = "2.51.1"
room = "2.6.1"
kotlinx-coroutines = "1.7.3"
kotlinx-serialization = "1.6.3"
security-crypto = "1.1.0-alpha06"
media3 = "1.2.0"
ktor = "2.3.7"
smbj = "0.11.0"
material = "1.11.0"

[plugins]
android-library = "com.android.library:8.2.0"
kotlin-android = "org.jetbrains.kotlin.android:1.9.22"
kotlin-serialization = "org.jetbrains.kotlin.plugin.serialization:1.9.22"
kapt = "org.jetbrains.kotlin.kapt:1.9.22"
hilt-android = "com.google.dagger.hilt.android:2.51.1"

[libraries]
androidx-core = { group = "androidx.core", name = "core-ktx", version = "1.12.0" }
androidx-lifecycle = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version = "2.7.0" }
androidx-work = { group = "androidx.work", name = "work-runtime-ktx", version = "2.9.0" }
material = { group = "com.google.android.material", name = "material", version = "1.11.0" }

hilt-android = { group = "com.google.dagger", name = "hilt-android", version = "2.51.1" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version = "2.51.1" }

room-runtime = { group = "androidx.room", name = "room-runtime", version = "2.6.1" }
room-compiler = { group = "androidx.room", name = "room-compiler", version = "2.6.1" }
room-ktx = { group = "androidx.room", name = "room-ktx", version = "2.6.1" }

kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version = "1.7.3" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version = "1.6.3" }

security-crypto = { group = "androidx.security", name = "security-crypto", version = "1.1.0-alpha06" }

media3-exoplayer = { group = "androidx.media3", name = "media3-exoplayer", version = "1.2.0" }
media3-common = { group = "androidx.media3", name = "media3-common", version = "1.2.0" }
media3-datasource = { group = "androidx.media3", name = "media3-datasource", version = "1.2.0" }

[libraries.ktor]
client-core = { group = "io.ktor", name = "ktor-client-core", version = "2.3.7" }
client-okhttp = { group = "io.ktor", name = "ktor-client-okhttp", version = "2.3.7" }

[libraries.ktor.serialization]
kotlinx-serialization = { group = "io.ktor", name = "ktor-serialization-kotlinx-serialization", version = "2.3.7" }

smbj = { group = "com.hierynomus", name = "smbj", version = "0.11.0" }

[bundles]
core = ["androidx-core", "androidx-lifecycle", "androidx-work", "material", "hilt-android", "room-runtime", "room-ktx", "kotlinx-coroutines-android", "kotlinx-serialization-json", "security-crypto", "media3-exoplayer", "media3-common", "media3-datasource", "ktor.client.core", "ktor.client.okhttp", "ktor.serialization.kotlinx-serialization", "smbj"]

core/build.gradle.kts
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kapt)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "de.entencenter.core"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
        targetSdk = 34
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

    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)

    implementation(libs.room.runtime)
    kapt(libs.room.compiler)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.security.crypto)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.common)
    implementation(libs.media3.datasource)

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.serialization.kotlinx.serialization)

    implementation(libs.smbj)
}
