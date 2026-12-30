package com.techstore.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme

private val BorderWidth = 2.dp
private val MarkSize = 32.dp
private val MarkStroke = 3.dp
private val MarkTop = 8.dp
private val MarkLine = 9.dp
private val MarkDot = 22.dp

/** Algo impide seguir y la persona puede arreglarlo: dice qué pasó y qué tocar. Al aparecer, se desliza hasta verse. */
@Composable
fun WarningNotice(
    text: String,
    modifier: Modifier = Modifier,
) {
    val place = remember { BringIntoViewRequester() }
    LaunchedEffect(text) {
        // Recién en el siguiente cuadro tiene su lugar en la pantalla
        withFrameNanos {}
        place.bringIntoView()
    }
    Row(
        modifier =
            modifier
                .bringIntoViewRequester(place)
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .border(BorderWidth, TechstoreColors.Upcoming.container, MaterialTheme.shapes.large)
                .padding(horizontal = Spacing.Lg, vertical = Spacing.Md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Mark()
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** El signo de admiración va dibujado: es un adorno, y TalkBack no debe leerlo. */
@Composable
private fun Mark() {
    val (container, content) = TechstoreColors.Upcoming
    Box(
        Modifier.size(MarkSize).background(container, CircleShape).drawBehind {
            val stroke = MarkStroke.toPx()
            val left = (size.width - stroke) / 2
            val round = CornerRadius(stroke / 2)
            drawRoundRect(content, Offset(left, MarkTop.toPx()), Size(stroke, MarkLine.toPx()), round)
            drawRoundRect(content, Offset(left, MarkDot.toPx() - stroke), Size(stroke, stroke), round)
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun WarningNoticePreview() {
    TechstoreTheme { WarningNotice("No hay internet. Conéctate y toca otra vez Registrar equipo.") }
}
