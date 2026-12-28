package com.techstore.core.designsystem.component

import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.unit.Dp

/** Lo que se dibujó de verdad. Las medidas son desde arriba a la izquierda de la pieza. */
internal class Drawing(
    private val pixels: PixelMap,
    private val density: Float,
) {
    fun at(
        x: Dp,
        y: Dp,
    ) = pixels[(x.value * density).toInt(), (y.value * density).toInt()]

    /** Los colores de una línea horizontal a [fromBottom] del borde de abajo. */
    fun lineFromBottom(fromBottom: Dp) =
        (0 until pixels.width).map { pixels[it, pixels.height - 1 - (fromBottom.value * density).toInt()] }.toSet()
}

internal fun SemanticsNodeInteraction.drawing(): Drawing {
    val density = fetchSemanticsNode().layoutInfo.density.density
    return Drawing(captureToImage().toPixelMap(), density)
}
