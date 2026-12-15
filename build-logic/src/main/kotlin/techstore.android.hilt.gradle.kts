import techstore.catalog

plugins {
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

dependencies {
    "implementation"(catalog.findLibrary("hilt-android").get())
    "ksp"(catalog.findLibrary("hilt-compiler").get())
    // Hilt 2.61 trae un lector de metadatos que solo llega a Kotlin 2.4. Quitar cuando Hilt lo actualice
    "ksp"(catalog.findLibrary("kotlin-metadata").get())
    "annotationProcessor"(catalog.findLibrary("kotlin-metadata").get())
}
