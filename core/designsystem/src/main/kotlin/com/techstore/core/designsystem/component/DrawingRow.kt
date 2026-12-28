package com.techstore.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme

/** Lado del dibujo de una fila. La carga usa el mismo para que nada salte al llegar los datos. */
internal val RowDrawingSize = 52.dp
private val IconSize = 30.dp

private val SelectedRow =
    Modifier.background(TechstoreColors.Selected.container).semantics { selected = true }

/**
 * Fila de una lista: un dibujo y un nombre.
 *
 * @param selected la fila elegida, la única con amarillo.
 */
@Composable
fun DrawingRow(
    icon: TechstoreIcon,
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val drawing = if (selected) TechstoreColors.SelectedDrawing else TechstoreColors.RowDrawing
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (selected) SelectedRow else Modifier,
                ).padding(horizontal = Spacing.Xl, vertical = Spacing.Lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(RowDrawingSize).background(drawing.container, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon.drawable), null, Modifier.size(IconSize), tint = drawing.content)
        }
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Preview(showBackground = true)
@Composable
private fun DrawingRowPreview() {
    TechstoreTheme {
        Column {
            DrawingRow(TechstoreIcon.Store, "Miraflores")
            DrawingRow(TechstoreIcon.Store, "San Isidro", selected = true)
        }
    }
}
