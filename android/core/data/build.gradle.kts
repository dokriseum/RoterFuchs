plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "de.roterfuchs.wahlkampf.data"
    // Compose 1.13 will mindestens 37.1
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 33
        buildConfigField("String", "CLIENT_ID", "\"wahlkampf-app\"")
    }
    buildTypes {
        debug {
            // Emulator: adb reverse tcp:8080 tcp:8080 und tcp:8180 tcp:8180, dann passt localhost
            buildConfigField("String", "API_URL", "\"http://localhost:8080\"")
            buildConfigField("String", "ISSUER", "\"http://localhost:8180/realms/wahlkampf\"")
        }
        release {
            // ./gradlew assembleProdRelease -PapiUrl=https://... -Pissuer=https://.../realms/wahlkampf
            val api = providers.gradleProperty("apiUrl").getOrElse("https://api.wahlkampf.invalid")
            val issuer = providers.gradleProperty("issuer").getOrElse("https://login.wahlkampf.invalid/realms/wahlkampf")
            require(api.startsWith("https://") && issuer.startsWith("https://")) { "Release nur mit https" }
            buildConfigField("String", "API_URL", "\"$api\"")
            buildConfigField("String", "ISSUER", "\"$issuer\"")
        }
    }
    buildFeatures {
        buildConfig = true
    }
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    api(libs.kotlinx.coroutines.android)
    api(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx)
    implementation(libs.ktor.client.core)
    api(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.client.logging)
    api(libs.appauth)
    api(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    api(libs.androidx.work.runtime.ktx)
    implementation(libs.sqlcipher.android)
    implementation(libs.androidx.sqlite)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
