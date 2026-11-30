// The Midnight Marigold theme and reusable One UI–style components.
plugins {
    alias(libs.plugins.gati.android.library)
    alias(libs.plugins.gati.android.compose)
}
android {
    namespace = "com.masabinhok.gati.core.designsystem"
}
dependencies {
    api(projects.core.model)
    api(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.core.ktx)
}
