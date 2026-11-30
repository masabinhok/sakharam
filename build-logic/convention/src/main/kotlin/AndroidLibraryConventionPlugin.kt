import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Shared setup for every Android library module (core:database, core:data, ...). */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        extensions.configure<LibraryExtension> {
            // "37.1" = API 37, minor release 1.
            val (major, minor) = libs.version("compileSdk").split(".").map(String::toInt)
            compileSdk {
                version = release(major) { minorApiLevel = minor }
            }
            defaultConfig {
                minSdk = libs.version("minSdk").toInt()
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
        }
        useJdkToolchain()
        dependencies {
            add("testImplementation", libs.lib("junit"))
        }
    }
}
