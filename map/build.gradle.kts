// Everything about maps and riding: the offline map (MapLibre), on-device
// routing (Valhalla), GPS, the ride recorder and turn-by-turn navigation.
// Kept in its own module because these libraries are large and native.
plugins {
    alias(libs.plugins.gati.android.library)
    alias(libs.plugins.gati.android.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}
android {
    namespace = "com.masabinhok.gati.map"
}
dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.database)
    implementation(projects.core.designsystem)

    api(libs.maplibre.android)
    implementation(libs.valhalla.mobile)
    // Valhalla's config classes are "runtime" in its POM, but we call them directly.
    implementation(libs.valhalla.models.config)
    implementation(libs.play.services.location)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}
