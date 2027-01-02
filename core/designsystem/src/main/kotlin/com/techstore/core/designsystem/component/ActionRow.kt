package com.techstore.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreTheme

private val MinHeight = 76.dp

/**
 * Fila que se toca para hacer algo, como «Cambiar contraseña» en Mi cuenta.
 *
 * @param detail una frase debajo. Si la fila está apagada, por qué.
 */
@Composable
fun ActionRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = MinHeight)
                .padding(vertical = Spacing.Sm),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = text,
            color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleMedium,
        )
        if (detail != null) {
            Text(detail, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ActionRowPreview() {
    TechstoreTheme {
        Column(Modifier.padding(Spacing.Xl)) {
            ActionRow("Cambiar contraseña", onClick = {})
            ActionRow("Cambiar contraseña", onClick = {}, detail = "Necesitas internet", enabled = false)
        }
    }
}
