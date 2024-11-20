plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("composeLibrary") {
            id = "wahlkampf.compose.library"
            implementationClass = "ComposeLibraryPlugin"
        }
        register("feature") {
            id = "wahlkampf.feature"
            implementationClass = "FeaturePlugin"
        }
    }
}
