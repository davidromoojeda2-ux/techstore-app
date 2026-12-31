plugins { id("techstore.android.feature") }

// Robolectric dibuja las pantallas sin emulador
android.testOptions.unitTests.isIncludeAndroidResources = true

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.robolectric)
    // La regla de Compose es de JUnit 4
    testRuntimeOnly(libs.junit.vintage)
}
