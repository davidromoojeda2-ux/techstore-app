import techstore.catalog
import techstore.techstoreDefaults

plugins {
    id("com.android.library")
    id("techstore.quality")
}

android {
    namespace = "com.techstore" + path.replace(":", ".")
    techstoreDefaults(project)
}

dependencies {
    testImplementation(catalog.findLibrary("junit").get())
    testRuntimeOnly(catalog.findLibrary("junit-launcher").get())
}
