package com.techstore.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreTheme

private val CellHeight = 62.dp
private val CellGap = 6.dp
private val HalfGap = 8.dp
private val ThinBorder = 1.5.dp
private val ThickBorder = 2.5.dp

// En dp: una letra más grande no entra en la casilla, y esta ya es de las mayores de la app
private val LetterSize = 28.dp
private const val DISABLED_ALPHA = 0.45f

/**
 * Código en casillas. Es un solo campo: se puede pegar entero y TalkBack lo lee de una vez.
 *
 * @param onCodeChange recibe lo escrito tal cual; quien lo usa lo limpia y lo recorta.
 * @param label el nombre del campo para TalkBack.
 * @param rule qué falta. Sale en rojo cuando la persona lo deja incompleto, y se quita al completarlo.
 */
@Composable
fun CodeField(
    code: String,
    onCodeChange: (String) -> Unit,
    length: Int,
    label: String,
    rule: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val focus = LocalFocusManager.current
    var focused by rememberSaveable { mutableStateOf(false) }
    var edited by rememberSaveable { mutableStateOf(false) }
    var left by rememberSaveable { mutableStateOf(false) }
    val failed = left && code.length < length
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(Spacing.Sm)) {
        BasicTextField(
            // El cursor siempre al final: en casillas no se ve dónde está
            value = TextFieldValue(code, TextRange(code.length)),
            onValueChange = {
                if (it.text != code) {
                    edited = true
                    onCodeChange(it.text)
                }
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .onFocusChanged {
                        if (focused && !it.isFocused && edited) left = true
                        focused = it.isFocused
                    }.semantics {
                        contentDescription = label
                        if (failed) error(rule)
                    },
            enabled = enabled,
            singleLine = true,
            // Teclado de contraseña: sin sugerencias ni corrector, que cambiarían el código, y con los números a mano
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            decorationBox = { text ->
                Box(Modifier.alpha(if (enabled) 1f else DISABLED_ALPHA)) {
                    Cells(code, length, current = if (focused) code.length else null, failed)
                    // El texto real no se ve, pero sigue ahí para mantener presionado y pegar
                    Box(Modifier.matchParentSize().alpha(0f)) { text() }
                }
            },
        )
        if (failed) {
            Text(
                text = rule,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
private fun Cells(
    code: String,
    length: Int,
    current: Int?,
    failed: Boolean,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(CellGap)) {
        repeat(length) { cell ->
            // Dos grupos: así se dicta y se copia mejor
            if (cell > 0 && cell * 2 == length) Spacer(Modifier.width(HalfGap - CellGap))
            Cell(code.getOrNull(cell), cell, cell == current, failed)
        }
    }
}

@Composable
private fun RowScope.Cell(
    letter: Char?,
    position: Int,
    current: Boolean,
    failed: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val color =
        when {
            failed -> scheme.error
            current -> scheme.primary
            else -> scheme.outline
        }
    Box(
        modifier =
            Modifier
                .testTag("casilla-$position")
                .weight(1f)
                .height(CellHeight)
                .border(if (current || failed) ThickBorder else ThinBorder, color, MaterialTheme.shapes.extraSmall),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter?.toString().orEmpty(),
            modifier = Modifier.semantics { hideFromAccessibility() },
            style =
                MaterialTheme.typography.headlineMedium.copy(
                    fontSize = with(LocalDensity.current) { LetterSize.toSp() },
                ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CodeFieldPreview() {
    TechstoreTheme {
        CodeField(
            code = "K7M4",
            onCodeChange = {},
            length = 8,
            label = "Código de registro, 8 letras y números",
            rule = "Escribe las 8 letras y números del código.",
        )
    }
}
