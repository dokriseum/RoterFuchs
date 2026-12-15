plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "de.roterfuchs.wahlkampf"
    // Compose 1.13 will mindestens 37.1
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "de.roterfuchs.wahlkampf"
        minSdk = 33
        targetSdk = 37
        // im Release-Workflow kommen beide aus dem Tag bzw. der Run-Nummer
        versionCode = providers.gradleProperty("versionCode").map { it.toInt() }.getOrElse(1)
        versionName = providers.gradleProperty("versionName").getOrElse("0.1.0")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["appAuthRedirectScheme"] = "de.roterfuchs.wahlkampf"
    }

    // Keystore nur in der CI, siehe .github/workflows/release.yml
    val keystore = System.getenv("KEYSTORE_DATEI")
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = System.getenv("KEYSTORE_PASSWORT")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORT")
            }
        }
    }

    // dev hat die Offline-Demo mit Testkonten, prod nicht. Der Code dafür liegt
    // nur in src/dev und wird für prod gar nicht erst kompiliert.
    flavorDimensions += "umgebung"
    productFlavors {
        create("dev") {
            dimension = "umgebung"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        create("prod") {
            dimension = "umgebung"
        }
    }

    buildTypes {
        release {
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:design"))
    implementation(project(":core:data"))
    implementation(project(":feature:aktionen"))
    implementation(project(":feature:plakate"))
    implementation(project(":feature:haustuer"))
    implementation(project(":feature:anliegen"))
    implementation(project(":feature:kontakte"))
    implementation(project(":feature:mehr"))
    implementation(project(":feature:orte"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    // prüft die Demo-Antworten einmal durch Ktor, so wie die App sie bekommt
    "testDevImplementation"(libs.ktor.client.content.negotiation)
    "testDevImplementation"(libs.ktor.serialization.kotlinx.json)
    debugImplementation(libs.androidx.ui.tooling)
}
