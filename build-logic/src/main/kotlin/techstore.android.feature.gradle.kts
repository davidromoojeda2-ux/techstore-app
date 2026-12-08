// Una feature usa solo el dominio y los componentes compartidos (docs/02 §8)
plugins {
    id("techstore.android.library")
    id("techstore.android.compose")
    id("techstore.android.hilt")
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
}
