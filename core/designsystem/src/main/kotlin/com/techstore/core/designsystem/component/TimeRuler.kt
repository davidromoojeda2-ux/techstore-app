package com.techstore.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme

private val RulerHeight = 22.dp
private val TrackHeight = 8.dp
private val TrackBottom = 2.dp
private val LongMark = 16.dp
private val MarkWidth = 1.dp
private val NeedleWidth = 4.dp
private const val LONG_EVERY = 5

/** Cuánto pasó de una espera, en minutos. Es un dibujo: quien la usa escribe al lado cuánto falta. */
@Composable
fun TimeRuler(
    total: Int,
    spent: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.fillMaxWidth().height(RulerHeight)) {
        val bottom = size.height - TrackBottom.toPx()
        val needle = size.width * spent.coerceIn(0, total) / total
        drawTrack(bottom, needle)
        drawMarks(bottom, total)
        val width = NeedleWidth.toPx()
        drawRoundRect(
            color = TechstoreColors.Upcoming.content,
            topLeft = Offset((needle - width / 2).coerceIn(0f, size.width - width), 0f),
            size = Size(width, size.height),
            cornerRadius = CornerRadius(width / 2),
        )
    }
}

private fun DrawScope.drawTrack(
    bottom: Float,
    needle: Float,
) {
    val height = TrackHeight.toPx()
    val start = Offset(0f, bottom - height)
    val round = CornerRadius(height / 2)
    drawRoundRect(TechstoreColors.TimeTrack, start, Size(size.width, height), round)
    drawRoundRect(TechstoreColors.Header.container, start, Size(needle, height), round)
}

private fun DrawScope.drawMarks(
    bottom: Float,
    total: Int,
) {
    val width = MarkWidth.toPx()
    for (mark in 0..total) {
        val x = (size.width * mark / total).coerceIn(width / 2, size.width - width / 2)
        val height = (if (mark % LONG_EVERY == 0) LongMark else TrackHeight).toPx()
        drawLine(TechstoreColors.TimeMark, Offset(x, bottom - height), Offset(x, bottom), width)
    }
}

@Preview(showBackground = true)
@Composable
private fun TimeRulerPreview() {
    TechstoreTheme { TimeRuler(total = 15, spent = 4) }
}
