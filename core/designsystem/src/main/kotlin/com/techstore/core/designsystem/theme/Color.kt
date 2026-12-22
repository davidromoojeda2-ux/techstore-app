package com.techstore.core.designsystem.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Tokens de docs/04 («Tokens»), con los mismos nombres y valores que la web
private val Grafito = Color(color = 0xFF4A4A4C)
private val GrafitoProfundo = Color(color = 0xFF2E2E30)
private val GrafitoSuave = Color(color = 0xFFE6E6E7)
private val Etiqueta = Color(color = 0xFFF4C711)
private val Antiestatica = Color(color = 0xFFECECED)
private val Papel = Color(color = 0xFFFFFFFF)
private val Borde = Color(color = 0xFFCFCFD2)
private val Contorno = Color(color = 0xFF7A7A7E)
private val Tinta = Color(color = 0xFF1F1F21)
private val TintaSuave = Color(color = 0xFF5B5B5F)
private val Falla = Color(color = 0xFFB83A2B)
private val FallaSuave = Color(color = 0xFFF5DEDA)
private val Cobalto = Color(color = 0xFF2D5BA6)
private val CobaltoSuave = Color(color = 0xFFDFE7F4)

/** Los colores v2 en los papeles de Material. La app siempre va con fondo claro. */
internal val LightColors =
    lightColorScheme(
        primary = Grafito,
        onPrimary = Papel,
        primaryContainer = GrafitoSuave,
        onPrimaryContainer = Grafito,
        inversePrimary = GrafitoSuave,
        secondary = Grafito,
        onSecondary = Papel,
        secondaryContainer = GrafitoSuave,
        onSecondaryContainer = Grafito,
        tertiary = Cobalto,
        onTertiary = Papel,
        tertiaryContainer = CobaltoSuave,
        onTertiaryContainer = Cobalto,
        background = Antiestatica,
        onBackground = Tinta,
        surface = Papel,
        onSurface = Tinta,
        surfaceVariant = Antiestatica,
        onSurfaceVariant = TintaSuave,
        surfaceTint = Papel,
        inverseSurface = GrafitoProfundo,
        inverseOnSurface = Papel,
        error = Falla,
        onError = Papel,
        errorContainer = FallaSuave,
        // Falla sobre su fondo suave da 4,4 a 1: alcanza para un dibujo, no para texto
        onErrorContainer = Tinta,
        outline = Contorno,
        outlineVariant = Borde,
        scrim = Tinta,
        surfaceBright = Papel,
        surfaceDim = Antiestatica,
        surfaceContainerLowest = Papel,
        surfaceContainerLow = Papel,
        surfaceContainer = Papel,
        surfaceContainerHigh = Papel,
        surfaceContainerHighest = GrafitoSuave,
    )

/** Colores v2 que no tienen un papel en Material. */
object TechstoreColors {
    /** El amarillo de la marca: solo para lo urgente (docs/04, «Formas suaves», regla 2). */
    val Urgent = Etiqueta
    val OnUrgent = GrafitoProfundo
    val PrimaryPressed = GrafitoProfundo
}
