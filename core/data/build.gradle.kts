plugins {
    id("techstore.android.library")
    id("techstore.android.hilt")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    // Robolectric da una base SQLite sin emulador
    testOptions.unitTests.isIncludeAndroidResources = true
    // El manifiesto de las pruebas incluye el de AppAuth, que la pide
    defaultConfig.manifestPlaceholders["appAuthRedirectScheme"] = "com.techstore.app"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:security"))
    implementation(libs.serialization.json)

    testImplementation(libs.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.robolectric)
    // El ejecutor de Robolectric es de JUnit 4
    testRuntimeOnly(libs.junit.vintage)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
