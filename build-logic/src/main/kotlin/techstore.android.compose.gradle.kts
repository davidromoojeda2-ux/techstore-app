import com.android.build.api.dsl.CommonExtension
import techstore.catalog

// Compose para un módulo que ya aplicó un plugin de Android
plugins { id("org.jetbrains.kotlin.plugin.compose") }

extensions.getByType<CommonExtension>().buildFeatures.compose = true

dependencies {
    "implementation"(platform(catalog.findLibrary("compose-bom").get()))
    "implementation"(catalog.findLibrary("compose-ui").get())
    "implementation"(catalog.findLibrary("compose-material3").get())
    "implementation"(catalog.findLibrary("androidx-lifecycle-compose").get())
}
