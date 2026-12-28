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
    private val tones =
        with(TechstoreColors) {
            mapOf(
                "ya pasó" to Past,
                "por pasar" to Upcoming,
                "cobrar o terminar" to Settled,
                "estado normal" to Normal,
                "elegido" to Selected,
                "dibujo de la fila elegida" to SelectedDrawing,
                "dibujo de una fila" to RowDrawing,
                "monto principal" to MainAmount,
                "módulo abierto" to OpenModule,
                "sin internet" to Offline,
                "encabezado" to Header,
            )
        }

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
                    "texto secundario en lo elegido" to (onSurfaceVariant to TechstoreColors.Selected.container),
                    "en servicio" to (onTertiaryContainer to tertiaryContainer),
                    "error" to (error to surface),
                    "error sobre el fondo" to (error to background),
                    "error sobre su fondo suave" to (onErrorContainer to errorContainer),
                )
            } + tones.mapValues { (_, tone) -> tone.content to tone.container }
        assertAll(pairs.map { (name, pair) -> Executable { assertContrast(name, pair, MIN_TEXT_CONTRAST) } })
    }

    @Test
    fun `contornos y dibujos se distinguen de su fondo`() {
        val pairs =
            with(LightColors) {
                mapOf(
                    "contorno" to (outline to surface),
                    "contorno en rojo" to (error to surface),
                    "dibujo del menú" to (onSurfaceVariant to surface),
                )
            }
        assertAll(pairs.map { (name, pair) -> Executable { assertContrast(name, pair, MIN_DRAWING_CONTRAST) } })
    }

    @Test
    fun `los colores son los de la marca`() {
        assertEquals(Color(0xFF4A4A4C), LightColors.primary)
        assertEquals(Color(0xFFECECED), LightColors.background)
        assertEquals(Color(0xFFB42318), LightColors.error)
        assertEquals(Color(0xFFB42318), LightColors.onErrorContainer)
        assertEquals(Color(0xFFFBE4E1), LightColors.errorContainer)
    }

    @Test
    fun `cada papel lleva el color de docs 04`() {
        val white = Color(0xFFFFFFFF)
        val ink = Color(0xFF1F1F21)
        val graphite = Color(0xFF4A4A4C)
        val yellow = Tone(container = Color(0xFFF4C711), content = Color(0xFF2E2E30))
        val expected =
            mapOf(
                "ya pasó" to Tone(Color(0xFFD92D20), white),
                "por pasar" to Tone(Color(0xFFF57C00), ink),
                "cobrar o terminar" to Tone(Color(0xFF00805A), white),
                "estado normal" to Tone(Color(0xFFE6E6E7), graphite),
                "elegido" to Tone(Color(0xFFFDF3C4), ink),
                "dibujo de la fila elegida" to yellow,
                "dibujo de una fila" to Tone(Color(0xFFECECED), graphite),
                "monto principal" to yellow,
                "módulo abierto" to yellow,
                "sin internet" to yellow,
                "encabezado" to Tone(graphite, white),
            )
        assertEquals(expected, tones)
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
