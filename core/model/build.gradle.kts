// Plain Kotlin data classes that describe the app's world (Vehicle, Document, Photo...).
// No Android code here, so every other module can depend on it.
plugins {
    alias(libs.plugins.gati.jvm.library)
}
