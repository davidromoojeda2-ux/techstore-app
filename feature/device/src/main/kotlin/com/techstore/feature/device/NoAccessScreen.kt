package com.techstore.feature.device

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.techstore.core.designsystem.component.StepScreen
import com.techstore.core.designsystem.component.TechstoreButton

/** Lo rechazaron (E5). El registro y la clave ya no están en el equipo. */
@Composable
internal fun NoAccessScreen(
    model: String,
    onStartAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StepScreen(
        heading = stringResource(R.string.no_access_heading),
        message = stringResource(R.string.no_access_message),
        modifier = modifier,
        device = model,
        footer = { TechstoreButton(stringResource(R.string.no_access_action), onStartAgain, Modifier.fillMaxWidth()) },
    )
}
