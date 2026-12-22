package com.techstore.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** Tema v2. Siempre con fondo claro, aunque el equipo esté en modo oscuro. */
@Composable
fun TechstoreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        shapes = TechstoreShapes,
        typography = TechstoreTypography,
        content = content,
    )
}
