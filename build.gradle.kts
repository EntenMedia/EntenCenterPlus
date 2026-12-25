[versions]
agp = "8.2.0"
kotlin = "1.9.23"
hilt = "2.51.1"
media3 = "1.3.1"
room = "2.6.1"
work = "2.9.0"
core-ktx = "1.13.1"
lifecycle = "2.8.2"
activity = "1.9.0"
fragment = "1.7.2"
navigation = "2.8.2"
material = "1.11.0"
appcompat = "1.6.1"
browser = "1.8.0"
coil = "2.7.0"
okhttp = "4.12.0"
retrofit = "2.11.0"
serialization = "1.6.3"
jsoup = "1.19.2"
coroutines = "1.8.1"
json = "20240303"
security-crypto = "1.1.0-alpha06"
hilt-work = "1.1.0"

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
hilt-plugin = { id = "com.google.dagger.hilt.android.plugins", version.ref = "hilt" }
kapt = { id = "org.jetbrains.kotlin.kapt", version.ref = "kotlin" }

[bundles]
media3 = [
    { group = "androidx.media3", name = "media3-common", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-exoplayer", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-datasource", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-ui", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-session", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-exoplayer-drm", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-exoplayer-ffmpeg", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-exoplayer-hls", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-exoplayer-smoothstreaming", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-exoplayer-rtsp", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-extractor", version.ref = "media3" },
    { group = "androidx.media3", name = "media3-container", version.ref = "media3" },
]
room = [
    { group = "androidx.room", name = "room-runtime", version.ref = "room" },
    { group = "androidx.room", name = "room-ktx", version.ref = "room" },
    { group = "androidx.room", name = "room-compiler", version.ref = "room" },
]
work = [
    { group = "androidx.work", name = "work-runtime-ktx", version.ref = "work" },
    { group = "androidx.work", name = "work-rxjava3", version.ref = "work" },
]
hilt = [
    { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" },
    { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" },
    { group = "androidx.hilt", name = "hilt-work", version.ref = "hilt-work" },
]
compose = [
    { group = "androidx.activity", name = "activity-compose", version.ref = "activity" },
    { group = "androidx.fragment", name = "fragment-compose", version.ref = "fragment" },
    { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigation" },
    { group = "androidx.compose.ui", name = "ui", version = "1.6.8" },
    { group = "androidx.compose.ui", name = "ui-graphics", version = "1.6.8" },
    { group = "androidx.compose.ui", name = "ui-tooling-preview", version = "1.6.8" },
    { group = "androidx.compose.material3", name = "material3", version = "1.2.1" },
    { group = "androidx.compose.material", name = "material-icons-extended", version = "1.6.8" },
    { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" },
]
network = [
    { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" },
    { group = "com.squareup.okhttp3", name = "logging-interceptor", version.ref = "okhttp" },
    { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" },
    { group = "com.squareup.retrofit2", name = "converter-gson", version.ref = "retrofit" },
    { group = "com.squareup.retrofit2", name = "converter-scalars", version.ref = "retrofit" },
]
image = [
    { group = "io.coil-kt", name = "coil", version.ref = "coil" },
    { group = "io.coil-kt", name = "coil-compose", version.ref = "coil" },
]
security = [
    { group = "androidx.security", name = "security-crypto", version.ref = "security-crypto" },
]

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "core-ktx" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-ktx = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-ktx", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-appcompat = { group = "androidx.appcompat", name = "appcompat", version.ref = "appcompat" }
androidx-material = { group = "com.google.android.material", name = "material", version.ref = "material" }
androidx-browser = { group = "androidx.browser", name = "browser", version.ref = "browser" }
androidx-media3-common = { group = "androidx.media3", name = "media3-common", version.ref = "media3" }
androidx-media3-exoplayer = { group = "androidx.media3", name = "media3-exoplayer", version.ref = "media3" }
androidx-media3-datasource = { group = "androidx.media3", name = "media3-datasource", version.ref = "media3" }
androidx-media3-ui = { group = "androidx.media3", name = "media3-ui", version.ref = "media3" }
androidx-media3-session = { group = "androidx.media3", name = "media3-session", version.ref = "media3" }
androidx-media3-exoplayer-drm = { group = "androidx.media3", name = "media3-exoplayer-drm", version.ref = "media3" }
androidx-media3-exoplayer-ffmpeg = { group = "androidx.media3", name = "media3-exoplayer-ffmpeg", version.ref = "media3" }
androidx-media3-exoplayer-hls = { group = "androidx.media3", name = "media3-exoplayer-hls", version.ref = "media3" }
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "work" }
androidx-work-rxjava3 = { group = "androidx.work", name = "work-rxjava3", version.ref = "work" }
com-google-dagger-hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
com-google-dagger-hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" }
androidx-hilt-work = { group = "androidx.hilt", name = "hilt-work", version.ref = "hilt-work" }
org-json = { group = "org.json", name = "json", version.ref = "json" }
org-jsoup = { group = "org.jsoup", name = "jsoup", version.ref = "jsoup" }
kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "serialization" }
com-squareup-okhttp3-okhttp = { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" }
com-squareup-okhttp3-logging = { group = "com.squareup.okhttp3", name = "logging-interceptor", version.ref = "okhttp" }
com-squareup-retrofit2-retrofit = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
com-squareup-retrofit2-converter-gson = { group = "com.squareup.retrofit2", name = "converter-gson", version.ref = "retrofit" }
com-squareup-retrofit2-converter-scalars = { group = "com.squareup.retrofit2", name = "converter-scalars", version.ref = "retrofit" }
io-coil-kt-coil = { group = "io.coil-kt", name = "coil", version.ref = "coil" }
io-coil-kt-coil-compose = { group = "io.coil-kt", name = "coil-compose", version.ref = "coil" }
androidx-security-crypto = { group = "androidx.security", name = "security-crypto", version.ref = "security-crypto" }
