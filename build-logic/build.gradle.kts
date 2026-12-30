plugins { `kotlin-dsl` }

dependencies {
    implementation(platform(libs.bouncycastle.bom))
    constraints { implementation(libs.guava) }
    implementation(libs.gradle.android)
    implementation(libs.gradle.kotlin)
    implementation(libs.gradle.compose)
    implementation(libs.gradle.serialization)
    implementation(libs.gradle.ksp)
    implementation(libs.gradle.hilt)
    implementation(libs.gradle.detekt)
    implementation(libs.gradle.ktlint)
    implementation(libs.gradle.openapi)

    testImplementation(libs.junit)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.test { useJUnitPlatform() }
