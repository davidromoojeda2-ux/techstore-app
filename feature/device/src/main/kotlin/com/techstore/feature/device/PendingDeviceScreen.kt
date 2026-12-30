package com.techstore.feature.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.techstore.core.designsystem.component.ButtonVariant
import com.techstore.core.designsystem.component.StepScreen
import com.techstore.core.designsystem.component.TechstoreButton
import com.techstore.core.designsystem.component.ThreeWords
import com.techstore.core.designsystem.theme.Spacing

/** Las tres palabras que se dictan al administrador (E3). */
@Composable
internal fun PendingDeviceScreen(
    state: DeviceUiState.Pending,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val check = stringResource(R.string.check_action)
    StepScreen(
        heading = stringResource(R.string.pending_heading),
        message = stringResource(R.string.pending_message),
        modifier = modifier,
        device = nameOf(state.device),
        footer = {
            TechstoreButton(
                text = if (state.checking) stringResource(R.string.check_running) else check,
                onClick = onCheck,
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Secondary,
                enabled = !state.checking,
            )
        },
    ) {
        Column(Modifier.padding(top = Spacing.Lg), Arrangement.spacedBy(Spacing.Lg)) {
            ThreeWords(state.device.words)
            if (state.notice != null) DeviceWarning(state.notice, check)
        }
    }
}
