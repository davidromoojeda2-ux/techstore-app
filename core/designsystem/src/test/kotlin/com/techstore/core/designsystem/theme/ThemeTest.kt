package com.techstore.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable

private const val MIN_TEXT_CONTRAST = 4.5f
private const val MIN_DRAWING_CONTRAST = 3f
private const val MIN_SP = 15f

class ThemeTest {
    @Test
    fun `todo texto se lee sobre su fondo`() {
        val pairs =
            with(LightColors) {
                mapOf(
                    "acción" to (onPrimary to primary),
                    "acción presionada" to (onPrimary to TechstoreColors.PrimaryPressed),
                    "acción secundaria" to (onSecondaryContainer to secondaryContainer),
                    "texto" to (onSurface to surface),
                    "texto secundario" to (onSurfaceVariant to surface),
                    "texto sobre el fondo" to (onBackground to background),
                    "texto secundario sobre el fondo" to (onSurfaceVariant to background),
                    "error" to (error to surface),
                    "texto sobre el error suave" to (onErrorContainer to errorContainer),
                    "urgente" to (TechstoreColors.OnUrgent to TechstoreColors.Urgent),
                )
            }
        assertAll(pairs.map { (name, pair) -> Executable { assertContrast(name, pair, MIN_TEXT_CONTRAST) } })
    }

    @Test
    fun `contornos y dibujos se distinguen de su fondo`() {
        with(LightColors) {
            assertContrast("contorno", outline to surface, MIN_DRAWING_CONTRAST)
            assertContrast("dibujo de error", error to errorContainer, MIN_DRAWING_CONTRAST)
        }
    }

    @Test
    fun `los colores son los de la marca`() {
        assertEquals(Color(0xFF4A4A4C), LightColors.primary)
        assertEquals(Color(0xFFECECED), LightColors.background)
        assertEquals(Color(0xFFF4C711), TechstoreColors.Urgent)
    }

    @Test
    fun `toda la letra es Barlow, de 15 sp o más y sin negrita`() {
        assertAll(
            TechstoreTypography.all().map { style ->
                Executable {
                    assertEquals(Barlow, style.fontFamily)
                    assertTrue(style.fontSize.value >= MIN_SP) { "Letra de ${style.fontSize}" }
                    assertTrue(requireNotNull(style.fontWeight) <= FontWeight.SemiBold)
                }
            },
        )
    }

    private fun Typography.all(): List<TextStyle> =
        listOf(
            displayLarge,
            displayMedium,
            displaySmall,
            headlineLarge,
            headlineMedium,
            headlineSmall,
            titleLarge,
            titleMedium,
            titleSmall,
            bodyLarge,
            bodyMedium,
            bodySmall,
            labelLarge,
            labelMedium,
            labelSmall,
        )

    private fun assertContrast(
        name: String,
        pair: Pair<Color, Color>,
        minimum: Float,
    ) {
        val (dark, light) = pair.toList().map { it.luminance() + 0.05f }.sorted()
        assertTrue(light / dark >= minimum) { "$name: ${light / dark} a 1" }
    }
}
