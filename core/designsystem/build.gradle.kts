plugins {
    id("techstore.android.library")
    id("techstore.android.compose")
}

// Robolectric dibuja los componentes con los recursos del módulo, sin emulador
android.testOptions.unitTests.isIncludeAndroidResources = true

dependencies {
    implementation(libs.androidx.core)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    // La regla de Compose es de JUnit 4
    testRuntimeOnly(libs.junit.vintage)
}
