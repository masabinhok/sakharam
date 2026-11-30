import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

/** Gives convention plugins access to gradle/libs.versions.toml. */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.version(name: String): String =
    findVersion(name).get().requiredVersion

internal fun VersionCatalog.lib(name: String) = findLibrary(name).get()

/** The JDK used to compile everything. Gradle downloads it if missing. */
internal const val JDK_VERSION = 21

internal fun Project.useJdkToolchain() {
    val version = org.gradle.jvm.toolchain.JavaLanguageVersion.of(JDK_VERSION)
    extensions.configure(org.gradle.api.plugins.JavaPluginExtension::class.java) {
        toolchain.languageVersion.set(version)
    }
    // Some plugins (e.g. Hilt) create their own Java compile tasks; point them
    // at the same JDK so nothing falls back to a JRE without a compiler.
    val toolchains = extensions.getByType(org.gradle.jvm.toolchain.JavaToolchainService::class.java)
    tasks.withType(org.gradle.api.tasks.compile.JavaCompile::class.java).configureEach {
        javaCompiler.set(toolchains.compilerFor { languageVersion.set(version) })
    }
}
