// Repositories: the only way screens read or change data.
plugins {
    alias(libs.plugins.gati.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}
android {
    namespace = "com.masabinhok.gati.core.data"
}
dependencies {
    api(projects.core.model)
    api(projects.core.common)
    implementation(projects.core.database)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.exifinterface)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.hilt.android)
    api(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.androidx.core.ktx)
    implementation(libs.tink.android)
    implementation(libs.play.services.auth)
    ksp(libs.hilt.compiler)
    testImplementation(libs.kotlinx.coroutines.test)
    // Real org.json for unit tests (Android's built-in copy only exists on a device).
    testImplementation(libs.org.json)
}
