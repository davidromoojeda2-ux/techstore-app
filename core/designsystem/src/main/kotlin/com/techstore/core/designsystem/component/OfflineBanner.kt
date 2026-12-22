package com.techstore.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.R
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme

private val IconSize = 28.dp

/**
 * Aviso «Sin conexión» sobre los datos guardados. Es amarillo porque es urgente (docs/04).
 *
 * @param detail de cuándo son los datos que se ven.
 * @param heading otro motivo por el que no se pudieron actualizar.
 */
@Composable
fun OfflineBanner(
    modifier: Modifier = Modifier,
    detail: String? = null,
    heading: String = stringResource(R.string.offline),
) {
    Surface(
        modifier =
            modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.small,
        color = TechstoreColors.Urgent,
        contentColor = TechstoreColors.OnUrgent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.Lg, vertical = Spacing.Md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(TechstoreIcon.Offline.drawable), null, Modifier.size(IconSize))
            Column {
                Text(heading, style = MaterialTheme.typography.titleSmall)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineBannerPreview() {
    TechstoreTheme { OfflineBanner(detail = "Datos de las 10:16") }
}
