package com.techstore.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.R
import com.techstore.core.designsystem.theme.PillShape
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme

private val MinHeight = 60.dp
private val CheckSize = 26.dp

/** Lo que la persona pidió ya quedó hecho. Va al pie, sobre los botones, y quien lo muestra lo quita solo. */
@Composable
fun DoneNotice(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .background(TechstoreColors.Done.container, PillShape)
                .heightIn(min = MinHeight)
                .padding(horizontal = Spacing.Xl, vertical = Spacing.Sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_check), null, Modifier.size(CheckSize), tint = TechstoreColors.DoneMark)
        Text(text, color = TechstoreColors.Done.content, style = MaterialTheme.typography.titleSmall)
    }
}

@Preview(showBackground = true)
@Composable
private fun DoneNoticePreview() {
    TechstoreTheme { DoneNotice("Contraseña guardada.") }
}
