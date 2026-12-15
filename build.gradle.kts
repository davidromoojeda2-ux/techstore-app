plugins {
    id("techstore.duplication")
    id("techstore.boundaries") apply false
}

subprojects {
    if (!path.startsWith(":tools")) apply(plugin = "techstore.boundaries")
}

// Las pruebas de los límites corren con el resto
tasks.check { dependsOn(gradle.includedBuild("build-logic").task(":test")) }
