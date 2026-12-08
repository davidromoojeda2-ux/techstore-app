plugins { id("techstore.android.application") }

android {
    namespace = "com.techstore.app"

    defaultConfig {
        applicationId = "com.techstore.app"
        versionCode = 1
        versionName = "0.1.0"
    }

    flavorDimensions += "environment"
    productFlavors {
        create("local") { dimension = "environment" }
        create("staging") { dimension = "environment" }
    }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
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
