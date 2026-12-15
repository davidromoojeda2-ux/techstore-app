// Módulo en Kotlin puro, con cobertura mínima de 80 % (RNF-24)
plugins {
    `java-library`
    jacoco
    id("org.jetbrains.kotlin.jvm")
    id("techstore.quality")
}

val libs = the<VersionCatalogsExtension>().named("libs")

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }

dependencies {
    testImplementation(libs.findLibrary("junit").get())
    testRuntimeOnly(libs.findLibrary("junit-launcher").get())
}

tasks.test { useJUnitPlatform() }

// Mismo comando que en los módulos de Android
tasks.register("testDebugUnitTest") {
    group = "verification"
    description = "Ejecuta las pruebas del módulo"
    dependsOn(tasks.test)
}

jacoco { toolVersion = libs.findVersion("jacoco").get().requiredVersion }

// Sin pruebas no hay datos de cobertura y JaCoCo se salta la verificación
val requireTests = tasks.register("requireTests") {
    val module = project.path
    val main = files(sourceSets.main.map { it.allSource })
    val test = files(sourceSets.test.map { it.allSource })
    doLast { check(main.isEmpty || !test.isEmpty) { "$module: hay código sin ninguna prueba" } }
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test, requireTests)
    violationRules { rule { limit { minimum = "0.80".toBigDecimal() } } }
}
tasks.check { dependsOn(tasks.jacocoTestCoverageVerification) }
