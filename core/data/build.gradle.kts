plugins {
    id("techstore.android.library")
    id("techstore.android.hilt")
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:security"))
    implementation(libs.serialization.json)

    testImplementation(libs.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
