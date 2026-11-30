// Room database: tables (entities), queries (DAOs) and migrations.
plugins {
    alias(libs.plugins.gati.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
}
android {
    namespace = "com.masabinhok.gati.core.database"
}
room {
    // Every schema version is saved as JSON so we can write and test migrations.
    schemaDirectory("$projectDir/schemas")
}
dependencies {
    api(projects.core.model)
    api(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}
