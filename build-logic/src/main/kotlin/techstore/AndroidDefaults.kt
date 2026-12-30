package techstore

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.catalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.int(name: String): Int = findVersion(name).get().requiredVersion.toInt()

/** Lo común a la app y a las librerías de Android. */
internal fun CommonExtension.techstoreDefaults(project: Project) {
    compileSdk = project.catalog.int("compileSdk")
    defaultConfig.minSdk = project.catalog.int("minSdk")
    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    compileOptions.sourceCompatibility = JavaVersion.VERSION_17
    compileOptions.targetCompatibility = JavaVersion.VERSION_17
    testOptions.unitTests.all { it.useJUnitPlatform() }
    lint.warningsAsErrors = true
    // Las versiones se suben a propósito, no porque salga una nueva
    lint.disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
    // Lint corre con sus propias dependencias, aparte de las de build-logic
    val bouncyCastle = project.catalog.findLibrary("bouncycastle-bom").get()
    project.dependencies.add("androidLintTool", project.dependencies.platform(bouncyCastle))
    project.fixToolsGuava()
}

/** Sube la de Android Lint, KSP y Hilt, que solo corren al compilar. La app no la incluye. */
private fun Project.fixToolsGuava() {
    val guava = dependencies.constraints.create(catalog.findLibrary("guava").get().get().toString())
    configurations
        .matching { it.name == "androidLintTool" || it.name == "ksp" || it.name.startsWith("hiltAnnotationProcessor") }
        .configureEach { dependencyConstraints.add(guava) }
}
