package com.techstore.core.designsystem.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Tokens de docs/04 («Tokens»), con los mismos nombres y valores que la web
private val Grafito = Color(color = 0xFF4A4A4C)
private val GrafitoProfundo = Color(color = 0xFF2E2E30)
private val GrafitoSuave = Color(color = 0xFFE6E6E7)
private val Etiqueta = Color(color = 0xFFF4C711)
private val EtiquetaSuave = Color(color = 0xFFFDF3C4)
private val Antiestatica = Color(color = 0xFFECECED)
private val Papel = Color(color = 0xFFFFFFFF)
private val Anulada = Color(color = 0xFFDFDFE1)
private val Borde = Color(color = 0xFFCFCFD2)
private val Contorno = Color(color = 0xFF7A7A7E)
private val Tinta = Color(color = 0xFF1F1F21)
private val TintaSuave = Color(color = 0xFF5B5B5F)
private val Rojo = Color(color = 0xFFD92D20)
private val Ambar = Color(color = 0xFFF57C00)
private val Verde = Color(color = 0xFF00805A)
private val Falla = Color(color = 0xFFB42318)
private val FallaSuave = Color(color = 0xFFFBE4E1)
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
        onErrorContainer = Falla,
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

/** Un fondo con la letra o el dibujo que se lee encima. */
@Immutable
data class Tone(
    val container: Color,
    val content: Color,
)

// Nunca al revés: letras amarillas sobre blanco no se leen
private val Amarillo = Tone(container = Etiqueta, content = GrafitoProfundo)

/** Papeles v2 que no existen en Material. Cada color tiene un solo trabajo (docs/04, «Jerarquía del color»). */
object TechstoreColors {
    /** Ya pasó o falta: venció, no hay stock, error. */
    val Past = Tone(container = Rojo, content = Papel)

    /** Está por pasar: vence hoy, por vencer, por aprobar. No va en superficies grandes: compite con el amarillo. */
    val Upcoming = Tone(container = Ambar, content = Tinta)

    /** Cobrar, pagar, entregar dinero o un paso terminado. */
    val Settled = Tone(container = Verde, content = Papel)

    /** Un estado que no pide nada, como «Vigente». */
    val Normal = Tone(container = GrafitoSuave, content = Grafito)

    /** La fila o la tarjeta elegida. */
    val Selected = Tone(container = EtiquetaSuave, content = Tinta)
    val SelectedDrawing = Amarillo

    /** El dibujo de una fila sin elegir, igual en todas las listas. */
    val RowDrawing = Tone(container = Antiestatica, content = Grafito)

    /** El monto que manda: uno por pantalla. */
    val MainAmount = Amarillo

    /** El módulo abierto en el menú inferior. */
    val OpenModule = Amarillo
    val Offline = Amarillo
    val Header = Tone(container = Grafito, content = Papel)
    val PrimaryPressed = GrafitoProfundo

    /** El aviso de algo ya hecho y su marca. */
    val Done = Tone(container = GrafitoProfundo, content = Papel)
    internal val DoneMark = Etiqueta

    /** Lo que falta de una espera, y las marcas de sus minutos. */
    internal val TimeTrack = Anulada
    internal val TimeMark = TintaSuave
}
