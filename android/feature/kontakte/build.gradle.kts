plugins {
    id("wahlkampf.feature")
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "de.roterfuchs.wahlkampf.kontakte"
}

dependencies {
    implementation(libs.zxing.core)
}
