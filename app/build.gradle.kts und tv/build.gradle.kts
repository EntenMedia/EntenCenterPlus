// ============================================
// mobile/build.gradle.kts
// ============================================
val agpVersion = "8.5.0"
val kotlinVersion = "2.0.20"
val hiltVersion = "2.51.1"

plugins {
    id("com.android.application") version agpVersion
    id("org.jetbrains.kotlin.android") version kotlinVersion
    id("org.jetbrains.kotlin.kapt") version kotlinVersion
    id("com.google.dagger.hilt.android") version hiltVersion
}

android {
    namespace = "de.entencenter.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.entencenter.mobile"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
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
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/AL2.0"
            excludes += "/META-INF/LGPL2.1"
        }
    }
}

dependencies {
    implementation(project(":core"))

    val coreKtx = "1.13.1"
    val lifecycle = "2.8.2"
    val activity = "1.9.0"
    val fragment = "1.8.2"
    val composeUi = "1.7.1"
    val material3 = "1.3.0"
    val navigation = "2.8.0"
    val media3 = "1.3.1"
    val room = "2.6.1"
    val work = "2.10.0"
    val okhttp = "4.12.0"
    val gson = "2.10.1"
    val coil = "2.6.0"

    implementation("androidx.core:core-ktx:$coreKtx")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycle")
    implementation("androidx.activity:activity-compose:$activity")
    implementation("androidx.fragment:fragment-ktx:$fragment")
    implementation("androidx.compose.ui:ui:$composeUi")
    implementation("androidx.compose.ui:ui-tooling-preview:$composeUi")
    implementation("androidx.compose.material3:material3:$material3")
    implementation("androidx.navigation:navigation-compose:$navigation")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    implementation("com.google.dagger:hilt-android:$hiltVersion")
    kapt("com.google.dagger:hilt-compiler:$hiltVersion")

    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-common:$media3")
    implementation("androidx.media3:media3-datasource:$media3")
    implementation("androidx.media3:media3-ui:$media3")
    implementation("androidx.media3:media3-session:$media3")

    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    kapt("androidx.room:room-compiler:$room")

    implementation("androidx.work:work-runtime-ktx:$work")

    implementation("com.squareup.okhttp3:okhttp:$okhttp")
    implementation("com.google.code.gson:gson:$gson")

    implementation("io.coil-kt:coil-compose:$coil")
}

// ============================================
// tv/build.gradle.kts
// ============================================
val agpVersion = "8.5.0"
val kotlinVersion = "2.0.20"
val hiltVersion = "2.51.1"

plugins {
    id("com.android.application") version agpVersion
    id("org.jetbrains.kotlin.android") version kotlinVersion
    id("org.jetbrains.kotlin.kapt") version kotlinVersion
    id("com.google.dagger.hilt.android") version hiltVersion
}

android {
    namespace = "de.entencenter.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.entencenter.tv"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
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
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/AL2.0"
            excludes += "/META-INF/LGPL2.1"
        }
    }
}

dependencies {
    implementation(project(":core"))

    val coreKtx = "1.13.1"
    val lifecycle = "2.8.2"
    val activity = "1.9.0"
    val fragment = "1.8.2"
    val composeUi = "1.7.1"
    val material3 = "1.3.0"
    val navigation = "2.8.0"
    val media3 = "1.3.1"
    val room = "2.6.1"
    val work = "2.10.0"
    val okhttp = "4.12.0"
    val gson = "2.10.1"
    val coil = "2.6.0"
    val leanback = "1.1.0"

    implementation("androidx.core:core-ktx:$coreKtx")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycle")
    implementation("androidx.activity:activity-compose:$activity")
    implementation("androidx.fragment:fragment-ktx:$fragment")
    implementation("androidx.compose.ui:ui:$composeUi")
    implementation("androidx.compose.ui:ui-tooling-preview:$composeUi")
    implementation("androidx.compose.material3:material3:$material3")
    implementation("androidx.navigation:navigation-compose:$navigation")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    implementation("com.google.dagger:hilt-android:$hiltVersion")
    kapt("com.google.dagger:hilt-compiler:$hiltVersion")

    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-common:$media3")
    implementation("androidx.media3:media3-datasource:$media3")
    implementation("androidx.media3:media3-ui:$media3")
    implementation("androidx.media3:media3-session:$media3")

    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    kapt("androidx.room:room-compiler:$room")

    implementation("androidx.work:work-runtime-ktx:$work")

    implementation("com.squareup.okhttp3:okhttp:$okhttp")
    implementation("com.google.code.gson:gson:$gson")

    implementation("io.coil-kt:coil-compose:$coil")

    implementation("androidx.leanback:leanback:$leanback")
    implementation("androidx.leanback:leanback-preference:$leanback")
    implementation("androidx.leanback:leanback-paging:$leanback")
}
