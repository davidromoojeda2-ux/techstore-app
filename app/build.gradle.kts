plugins { id("techstore.android.application") }

android {
    namespace = "com.techstore.app"

    defaultConfig {
        applicationId = "com.techstore.app"
        versionCode = 1
        versionName = "0.1.0"
        // Regreso del ingreso, el mismo que está registrado en Keycloak
        manifestPlaceholders["appAuthRedirectScheme"] = "com.techstore.app"
    }

    flavorDimensions += "environment"
    productFlavors {
        create("local") {
            dimension = "environment"
            // El servidor y Keycloak de tu equipo, con adb reverse (README)
            buildConfigField("String", "API_URL", "\"http://localhost:8080\"")
            buildConfigField("String", "IDENTITY_URL", "\"http://localhost:18080/realms/techstore\"")
        }
        create("staging") {
            dimension = "environment"
            // El dominio llega con H1-20. Hasta entonces, `.invalid` nunca existe en internet
            buildConfigField("String", "API_URL", "\"https://erp-staging.techstore.invalid\"")
            buildConfigField("String", "IDENTITY_URL", "\"https://login-staging.techstore.invalid/realms/techstore\"")
        }
    }

    buildFeatures.buildConfig = true
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":feature:account"))
    implementation(project(":feature:device"))
    implementation(project(":feature:session"))
    implementation(libs.androidx.activity.compose)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

// Mismo comando que en los demás módulos
tasks.register("testDebugUnitTest") {
    group = "verification"
    description = "Ejecuta las pruebas unitarias de ambas variantes"
    dependsOn("testLocalDebugUnitTest", "testStagingDebugUnitTest")
}
