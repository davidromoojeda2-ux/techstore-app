plugins { id("techstore.kotlin.library") }

dependencies {
    api(libs.coroutines.core)

    testImplementation(libs.coroutines.test)
}
