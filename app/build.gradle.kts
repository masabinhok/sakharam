import java.util.Properties

plugins {
    alias(libs.plugins.gati.android.application)
    alias(libs.plugins.gati.android.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Release signing: put your keystore details in keystore.properties (never committed).
// Without it, release builds are signed with the debug key so you can still install them.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use(::load)
}

android {
    namespace = "com.masabinhok.gati"

    defaultConfig {
        applicationId = "com.masabinhok.gati"
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Only ship the languages we actually translate (keeps the APK small).
    androidResources {
        localeFilters += listOf("en", "ne")
        generateLocaleConfig = true
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            // The A17 (and every recent phone) is 64-bit ARM: ship only that
            // native code so the APK stays small. Debug builds keep x86_64 for the emulator.
            ndk { abiFilters += listOf("arm64-v8a") }
            // R8 shrinks and optimises the code: smaller APK, faster start.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

// ── Default scooter photos ──────────────────────────────────────────────────
// Photos in /scooty-photos are copied into the APK's assets at build time
// (folder `default_scooty/`). They are git-ignored, so a build without them
// simply shows a drawn placeholder instead.
abstract class CopyScootyPhotos : DefaultTask() {
    @get:InputFiles
    abstract val photos: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val dest = outputDir.get().asFile.resolve("default_scooty")
        dest.deleteRecursively()
        dest.mkdirs()
        photos.files.sortedBy { it.name }.forEach { it.copyTo(dest.resolve(it.name), overwrite = true) }
    }
}

val copyScootyPhotos = tasks.register<CopyScootyPhotos>("copyScootyPhotos") {
    photos.from(
        rootProject.fileTree("scooty-photos") { include("*.jpg", "*.jpeg", "*.png", "*.webp") },
    )
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyScootyPhotos, CopyScootyPhotos::outputDir)
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.designsystem)
    implementation(projects.core.data)
    implementation(projects.map)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
}
