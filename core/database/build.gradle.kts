plugins {
    id("techstore.android.library")
    id("com.google.devtools.ksp")
}

// Robolectric da una base SQLite sin emulador
android.testOptions.unitTests.isIncludeAndroidResources = true

// Cada versión de la base queda escrita, para probar sus migraciones
ksp {
    arg(
        "room.schemaLocation",
        layout.projectDirectory
            .dir("schemas")
            .asFile.path,
    )
}

dependencies {
    api(libs.room.runtime)
    implementation(project(":core:security"))
    implementation(libs.sqlcipher)
    ksp(libs.room.compiler)

    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.robolectric)
    // El ejecutor de Robolectric es de JUnit 4
    testRuntimeOnly(libs.junit.vintage)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.coroutines.core)
}
