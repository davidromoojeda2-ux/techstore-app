package com.techstore.feature.device

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.techstore.core.designsystem.component.StepScreen
import com.techstore.core.designsystem.component.TechstoreButton
import com.techstore.core.domain.device.DeviceRegistration

/** Lo acaban de aprobar (E4). */
@Composable
internal fun ApprovedDeviceScreen(
    device: DeviceRegistration,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StepScreen(
        heading = stringResource(R.string.approved_heading),
        message = stringResource(R.string.approved_message),
        modifier = modifier,
        device = nameOf(device),
        footer = { TechstoreButton(stringResource(R.string.approved_action), onSignIn, Modifier.fillMaxWidth()) },
    )
}
