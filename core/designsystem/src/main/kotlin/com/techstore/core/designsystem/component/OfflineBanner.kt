package com.techstore.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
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
import com.techstore.core.designsystem.theme.Tone

private val IconSize = 28.dp

// Rayas de `.sin-red` en prototipos-v2/compartido/base.css: 12 dp de cada color, inclinadas 35 grados
private val StripesHeight = 8.dp
private val StripeWidth = 14.65.dp
private val StripeSlant = 5.6.dp

/**
 * Cinta de advertencia sobre los datos guardados. Va pegada al encabezado, de lado a lado.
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
    val (container, content) = TechstoreColors.Offline
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .background(container)
                .drawBehind { drawStripes(TechstoreColors.Offline) }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(start = Spacing.Xl, top = Spacing.Md, end = Spacing.Xl, bottom = Spacing.Md + StripesHeight),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(TechstoreIcon.Offline.drawable), null, Modifier.size(IconSize), tint = content)
        Column {
            Text(heading, color = content, style = MaterialTheme.typography.titleSmall)
            if (detail != null) Text(detail, color = content, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun DrawScope.drawStripes(tone: Tone) {
    val width = StripeWidth.toPx()
    val slant = StripeSlant.toPx()
    val top = size.height - StripesHeight.toPx()
    val stripes = Path()
    var x = -slant
    while (x < size.width) {
        stripes.moveTo(x, size.height)
        stripes.lineTo(x + slant, top)
        stripes.lineTo(x + slant + width, top)
        stripes.lineTo(x + width, size.height)
        stripes.close()
        x += width * 2
    }
    clipRect { drawPath(stripes, tone.content) }
}

@Preview(showBackground = true)
@Composable
private fun OfflineBannerPreview() {
    TechstoreTheme { OfflineBanner(detail = "Datos de las 10:16") }
}
