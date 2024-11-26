plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "de.roterfuchs.wahlkampf.data"
    compileSdk = 35

    defaultConfig {
        minSdk = 33
        // Emulator: adb reverse tcp:8080 tcp:8080 und tcp:8180 tcp:8180, dann passt localhost
        buildConfigField("String", "API_URL", "\"http://localhost:8080\"")
        buildConfigField("String", "ISSUER", "\"http://localhost:8180/realms/wahlkampf\"")
        buildConfigField("String", "CLIENT_ID", "\"wahlkampf-app\"")
    }
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    api(libs.kotlinx.coroutines.android)
    api(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.client.logging)
    api(libs.appauth)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
