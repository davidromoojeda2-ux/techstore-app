import techstore.catalog
import techstore.int
import techstore.techstoreDefaults

plugins {
    id("com.android.application")
    id("techstore.quality")
    id("techstore.android.compose")
    id("techstore.android.hilt")
}

android {
    techstoreDefaults(project)
    defaultConfig.targetSdk = catalog.int("targetSdk")
}
