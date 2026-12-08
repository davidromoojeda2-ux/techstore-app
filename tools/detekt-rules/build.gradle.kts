plugins { id("techstore.kotlin.library") }

dependencies {
    compileOnly(libs.detekt.api)
    testImplementation(libs.detekt.test)
}
