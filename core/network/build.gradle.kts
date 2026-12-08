import org.openapitools.generator.gradle.plugin.tasks.GenerateTask

plugins {
    id("techstore.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.openapi.generator")
}

// Cliente generado desde contrato/, que es una copia de la base y no se edita a mano (ADR-019)
val generateMobileApi =
    tasks.register<GenerateTask>("generateMobileApi") {
        generatorName = "kotlin"
        library = "jvm-retrofit2"
        inputSpec = rootProject.layout.projectDirectory.file("contrato/mobile-api.yaml")
        packageName = "com.techstore.core.network.generated"
        generateApiTests = false
        generateModelTests = false
        generateApiDocumentation = false
        generateModelDocumentation = false
        cleanupOutput = true
        configOptions =
            mapOf(
                "sourceFolder" to "src",
                "serializationLibrary" to "kotlinx_serialization",
                "useCoroutines" to "true",
                "omitGradleWrapper" to "true",
                "omitGradlePluginVersions" to "true",
            )
    }

androidComponents.onVariants { variant ->
    variant.sources.kotlin?.addGeneratedSourceDirectory(generateMobileApi, GenerateTask::outputDir)
}

dependencies {
    api(libs.retrofit)
    api(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.retrofit.scalars)
    implementation(libs.retrofit.serialization)
    implementation(libs.serialization.json)

    testImplementation(libs.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
