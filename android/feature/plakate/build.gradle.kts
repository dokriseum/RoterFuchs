plugins {
    id("wahlkampf.feature")
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "de.roterfuchs.wahlkampf.plakate"
}

dependencies {
    implementation(libs.maplibre.android)
}
