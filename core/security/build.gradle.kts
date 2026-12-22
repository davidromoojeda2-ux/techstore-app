plugins {
    id("techstore.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    implementation(project(":core:domain"))
    api(libs.coroutines.core)
    implementation(libs.serialization.json)

    testImplementation(libs.coroutines.test)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
