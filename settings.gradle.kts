pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "techstore-app"

include(
    ":app",
    ":core:data",
    ":core:database",
    ":core:designsystem",
    ":core:domain",
    ":core:network",
    ":core:security",
    ":feature:account",
    ":feature:device",
    ":feature:session",
    ":tools:detekt-rules",
)
