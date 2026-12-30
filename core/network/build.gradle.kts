import org.openapitools.generator.gradle.plugin.tasks.GenerateTask

plugins {
    id("techstore.android.library")
    id("techstore.android.hilt")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.openapi.generator")
}

android {
    // El manifiesto de AppAuth la pide. Es la del regreso registrado en Keycloak
    defaultConfig.manifestPlaceholders["appAuthRedirectScheme"] = "com.techstore.app"
    // Robolectric da Uri e Intent sin emulador
    testOptions.unitTests.isIncludeAndroidResources = true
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
        // Las cabeceras de la firma las pone DeviceSigner. Con las dos en el cliente, el generador repite un import y no compila
        openapiNormalizer = mapOf("SECURITY_SCHEMES_FILTER" to "key:mobileToken")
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
    implementation(project(":core:domain"))
    implementation(project(":core:security"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.compose)
    implementation(libs.appauth)
    api(libs.retrofit)
    api(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.retrofit.scalars)
    implementation(libs.retrofit.serialization)
    implementation(libs.serialization.json)

    testImplementation(libs.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.robolectric)
    // El ejecutor de Robolectric es de JUnit 4
    testRuntimeOnly(libs.junit.vintage)
}

// Las pruebas leen el ejemplo de la firma, copiado de la base sin editar
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.layout.projectDirectory.file("contrato/device-signature.json"))
}
