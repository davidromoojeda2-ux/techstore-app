package com.techstore.core.designsystem.component

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.techstore.core.designsystem.R
import com.techstore.core.designsystem.theme.TechstoreTheme

/**
 * Algo falló: qué pasó, «Reintentar» y el código que la persona da al equipo.
 *
 * @param code `traceId` de la respuesta; sin conexión no hay.
 */
@Composable
fun ErrorState(
    heading: String,
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    icon: TechstoreIcon = TechstoreIcon.Offline,
    code: String? = null,
) {
    StateMessage(
        icon = icon,
        heading = heading,
        message = message,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Assertive },
        failure = true,
    ) {
        TechstoreButton(stringResource(R.string.retry), onClick = onRetry)
        if (code != null) {
            SelectionContainer {
                Text(
                    text = stringResource(R.string.error_code, code),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ErrorStatePreview() {
    TechstoreTheme {
        ErrorState(
            heading = "No se pudieron cargar tus datos",
            message = "Vuelve a intentarlo. Si sigue igual, da este código al equipo.",
            onRetry = {},
            code = "4bf92f3577b34da6a3ce929d0e0e4736",
        )
    }
}
