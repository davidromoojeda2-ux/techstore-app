package com.techstore.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.theme.PillShape
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme

private val MinHeight = 56.dp
private const val DISABLED_ALPHA = 0.45f

enum class ButtonVariant {
    Primary,

    /** El principal cuando cobra, paga o entrega dinero. */
    Pay,
    Secondary,
}

/** Botón en forma de píldora. Solo uno principal por pantalla (docs/04). */
@Composable
fun TechstoreButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scheme = MaterialTheme.colorScheme
    val (container, content) =
        when {
            variant == ButtonVariant.Secondary -> scheme.secondaryContainer to scheme.onSecondaryContainer
            variant == ButtonVariant.Pay -> TechstoreColors.Settled.run { container to content }
            pressed -> TechstoreColors.PrimaryPressed to scheme.onPrimary
            else -> scheme.primary to scheme.onPrimary
        }
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = MinHeight).alpha(if (enabled) 1f else DISABLED_ALPHA),
        enabled = enabled,
        shape = PillShape,
        colors = ButtonDefaults.buttonColors(container, content, container, content),
        contentPadding = PaddingValues(horizontal = Spacing.Xl, vertical = Spacing.Lg),
        interactionSource = interaction,
    ) {
        Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun TechstoreButtonPreview() {
    TechstoreTheme {
        Column {
            TechstoreButton("Iniciar sesión", onClick = {})
            TechstoreButton("Cobrar S/ 120.00", onClick = {}, variant = ButtonVariant.Pay)
            TechstoreButton("Cerrar sesión", onClick = {}, variant = ButtonVariant.Secondary)
            TechstoreButton("Guardar", onClick = {}, enabled = false)
        }
    }
}
