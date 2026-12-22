package com.techstore.core.designsystem.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.theme.PillShape
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreTheme

private const val ROWS = 3
private const val PULSE_MILLIS = 1_400
private const val PULSE_ALPHA = 0.5f
private const val LINE_WIDTH = 0.5f
private val DrawingSize = 52.dp
private val LineHeight = 20.dp

/** Filas vacías mientras llegan los datos. TalkBack lee [label]. */
@Composable
fun LoadingState(
    label: String,
    modifier: Modifier = Modifier,
) {
    val pulse by rememberInfiniteTransition(label = "carga").animateFloat(
        initialValue = 1f,
        targetValue = PULSE_ALPHA,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Reverse),
        label = "opacidad",
    )
    Column(
        modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = label
                liveRegion = LiveRegionMode.Polite
            }.padding(horizontal = Spacing.Xl)
            .graphicsLayer { alpha = pulse },
    ) {
        repeat(ROWS) { row ->
            if (row > 0) HorizontalDivider()
            LoadingRow()
        }
    }
}

@Composable
private fun LoadingRow() {
    val color = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier.padding(vertical = Spacing.Lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(DrawingSize).background(color, MaterialTheme.shapes.small))
        Box(Modifier.fillMaxWidth(LINE_WIDTH).height(LineHeight).background(color, PillShape))
    }
}

@Preview(showBackground = true)
@Composable
private fun LoadingStatePreview() {
    TechstoreTheme { LoadingState("Cargando tus sucursales") }
}
