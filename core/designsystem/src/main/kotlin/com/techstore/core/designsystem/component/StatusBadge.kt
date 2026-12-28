package com.techstore.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.techstore.core.designsystem.theme.PillShape
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.core.designsystem.theme.Tone

/** Estado de una fila o una ficha. Siempre con su palabra: el color solo no basta. */
@Composable
fun StatusBadge(
    text: String,
    status: Status,
    modifier: Modifier = Modifier,
) {
    val (container, content) = status.tone
    Text(
        text = text,
        modifier = modifier.background(container, PillShape).padding(horizontal = Spacing.Md, vertical = Spacing.Sm),
        color = content,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** Cómo está un dato (docs/04, «Jerarquía del color»). El amarillo no es un estado. */
enum class Status(
    internal val tone: Tone,
) {
    /** No pide nada: «Vigente», «Activo». */
    Normal(TechstoreColors.Normal),

    /** Vence hoy, por vencer, por aprobar. */
    Upcoming(TechstoreColors.Upcoming),

    /** Venció, llegó tarde, no hay. */
    Past(TechstoreColors.Past),

    /** Pagado o terminado. */
    Done(TechstoreColors.Settled),
}

@Preview(showBackground = true)
@Composable
private fun StatusBadgePreview() {
    TechstoreTheme {
        Column(Modifier.padding(Spacing.Lg), verticalArrangement = Arrangement.spacedBy(Spacing.Sm)) {
            StatusBadge("Vigente", Status.Normal)
            StatusBadge("Vence hoy", Status.Upcoming)
            StatusBadge("Vencida", Status.Past)
            StatusBadge("Pagado", Status.Done)
        }
    }
}
