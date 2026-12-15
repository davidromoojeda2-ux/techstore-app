// Puertas de calidad de cada módulo (RNF-24, docs/02 §11.1)
plugins {
    id("dev.detekt")
    id("org.jlleitschuh.gradle.ktlint")
}

val libs = the<VersionCatalogsExtension>().named("libs")

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom("src")
}

ktlint {
    version = libs.findVersion("ktlint").get().requiredVersion
    filter { exclude { "generated" in it.file.invariantSeparatorsPath.split("/") } }
}

if (path != ":tools:detekt-rules") {
    dependencies { "detektPlugins"(project(":tools:detekt-rules")) }
}
