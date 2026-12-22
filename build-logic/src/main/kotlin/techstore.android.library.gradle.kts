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

// Sin pruebas de equipo no se compila su APK: al correrlo, Android anota una falla que Gradle da por buena
androidComponents.beforeVariants { it.androidTest.enable = file("src/androidTest").exists() }
