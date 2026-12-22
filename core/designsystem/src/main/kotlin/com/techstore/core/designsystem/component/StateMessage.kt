package com.techstore.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreTheme

private val DrawingSize = 112.dp
private val IconSize = 58.dp
private val TextWidth = 460.dp

/** No hay nada que mostrar: dice por qué y deja dentro la acción siguiente. */
@Composable
fun EmptyState(
    icon: TechstoreIcon,
    heading: String,
    message: String,
    modifier: Modifier = Modifier,
    action: @Composable ColumnScope.() -> Unit = {},
) {
    StateMessage(icon, heading, message, modifier, content = action)
}

/** Dibujo, título, explicación y acción. Pieza interna de los estados vacío y de error. */
@Composable
internal fun StateMessage(
    icon: TechstoreIcon,
    heading: String,
    message: String,
    modifier: Modifier = Modifier,
    failure: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.Xl, vertical = Spacing.Xxxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.Md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier =
                Modifier
                    .size(DrawingSize)
                    .background(if (failure) scheme.errorContainer else scheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon.drawable),
                contentDescription = null,
                modifier = Modifier.size(IconSize),
                tint = if (failure) scheme.error else scheme.primary,
            )
        }
        Text(
            text = heading,
            modifier = Modifier.padding(top = Spacing.Md).semantics { heading() },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = message,
            modifier = Modifier.widthIn(max = TextWidth).padding(bottom = Spacing.Sm),
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
        content()
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyStatePreview() {
    TechstoreTheme {
        EmptyState(
            icon = TechstoreIcon.Store,
            heading = "Aún no tienes una sucursal",
            message = "Avisa al administrador para que te asigne una.",
        )
    }
}
