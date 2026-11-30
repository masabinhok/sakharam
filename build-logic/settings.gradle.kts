// build-logic is a tiny "included build" that holds our convention plugins.
// Convention plugins let every module share the same Android/Kotlin setup
// instead of copy-pasting it into each build.gradle.kts.
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}
rootProject.name = "build-logic"
include(":convention")
