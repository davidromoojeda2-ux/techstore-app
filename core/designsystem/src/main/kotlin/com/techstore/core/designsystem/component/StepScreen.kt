package com.techstore.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.R
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreTheme

private val MinHeight = 320.dp

/**
 * Un paso antes de entrar (`app-acceso.html`): qué hacer o qué pasó arriba, y los botones siempre a la vista al pie.
 * Con poco alto, como un teléfono echado con el teclado abierto, los botones bajan con el resto para no taparlo.
 *
 * @param device el equipo del que se habla, si la persona necesita saberlo.
 */
@Composable
fun StepScreen(
    heading: String,
    message: String,
    footer: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    device: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    BoxWithConstraints(modifier) {
        val short = maxHeight < MinHeight
        Column(Modifier.padding(Spacing.Xl)) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Md),
            ) {
                Heading(heading, message, device)
                content()
                if (short) Footer(footer)
            }
            if (!short) Footer(footer)
        }
    }
}

@Composable
private fun Heading(
    heading: String,
    message: String,
    device: String?,
) {
    Column(Modifier.padding(bottom = Spacing.Xxl), Arrangement.spacedBy(Spacing.Sm)) {
        Text(stringResource(R.string.brand), style = MaterialTheme.typography.titleMedium)
        if (device != null) {
            Text(
                text = device,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    Text(
        text = heading,
        modifier =
            Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        style = MaterialTheme.typography.displayMedium,
    )
    Text(
        text = message,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun Footer(content: @Composable ColumnScope.() -> Unit) =
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.Lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.Md),
        content = content,
    )

@Preview(showBackground = true)
@Composable
private fun StepScreenPreview() {
    TechstoreTheme {
        StepScreen(
            heading = "Falta que lo aprueben",
            message = "Dile estas palabras al administrador.",
            device = "Caja 3, Centro",
            footer = {
                TechstoreButton("Comprobar ahora", {}, Modifier.fillMaxWidth(), ButtonVariant.Secondary)
            },
        ) { ThreeWords(listOf("lluvia", "mesa", "faro")) }
    }
}
