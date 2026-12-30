package com.techstore.feature.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.techstore.core.designsystem.component.ButtonVariant
import com.techstore.core.designsystem.component.CodeField
import com.techstore.core.designsystem.component.StepScreen
import com.techstore.core.designsystem.component.TechstoreButton
import com.techstore.core.designsystem.component.TimeRuler
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.core.domain.device.DeviceCode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val WAIT_MINUTES = 15

// Hora de la tienda, aunque el equipo esté en otra zona
private val limaTime = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("America/Lima"))

/** Escribir o escanear el código de registro (E3). */
@Composable
internal fun RegisterDeviceScreen(
    state: DeviceUiState.Enter,
    model: String,
    actions: DeviceActions,
    modifier: Modifier = Modifier,
) {
    val register = stringResource(R.string.register_action)
    StepScreen(
        heading = stringResource(R.string.register_heading),
        message = stringResource(R.string.register_message),
        modifier = modifier,
        device = model,
        footer = {
            TechstoreButton(
                text = if (state.sending) stringResource(R.string.register_sending) else register,
                onClick = actions.onRegister,
                modifier = Modifier.fillMaxWidth(),
                enabled = DeviceCode.isComplete(state.code) && !state.sending,
            )
            TechstoreButton(
                text = stringResource(R.string.scan_action),
                onClick = actions.onScan,
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Secondary,
                enabled = !state.sending,
            )
        },
    ) {
        Column(Modifier.padding(top = Spacing.Lg), Arrangement.spacedBy(Spacing.Lg)) {
            CodeField(
                code = state.code,
                onCodeChange = actions.onWrite,
                length = DeviceCode.LENGTH,
                label = stringResource(R.string.register_code),
                rule = stringResource(R.string.register_code_rule),
                enabled = !state.sending,
            )
            if (state.notice != null) DeviceWarning(state.notice, register)
        }
    }
}

/** El código no sirve; el servidor no dice por qué (E6). */
@Composable
internal fun InvalidCodeScreen(
    model: String,
    onStartAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StepScreen(
        heading = stringResource(R.string.invalid_code_heading),
        message = stringResource(R.string.invalid_code_message),
        modifier = modifier,
        device = model,
        footer = { TechstoreButton(stringResource(R.string.other_code_action), onStartAgain, Modifier.fillMaxWidth()) },
    )
}

/** Demasiados códigos que no sirven (E7). Al terminar, la pantalla de registro vuelve sola. */
@Composable
internal fun WaitScreen(
    state: DeviceUiState.Waiting,
    model: String,
    modifier: Modifier = Modifier,
) {
    StepScreen(
        heading = stringResource(R.string.wait_heading, limaTime.format(state.until)),
        message = stringResource(R.string.wait_message),
        modifier = modifier,
        device = model,
        footer = {
            TechstoreButton(stringResource(R.string.other_code_action), {}, Modifier.fillMaxWidth(), enabled = false)
        },
    ) {
        Column(Modifier.padding(top = Spacing.Lg), Arrangement.spacedBy(Spacing.Sm)) {
            TimeRuler(total = WAIT_MINUTES, spent = WAIT_MINUTES - state.minutesLeft)
            // Con la letra muy grande, el total baja a otra línea
            FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(
                    text = pluralStringResource(R.plurals.wait_left, state.minutesLeft, state.minutesLeft),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.wait_total, WAIT_MINUTES),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterDeviceScreenPreview() {
    TechstoreTheme {
        RegisterDeviceScreen(
            state = DeviceUiState.Enter("K7M4", notice = DeviceNotice.Offline),
            model = "Motorola moto g84",
            actions = DeviceActions({}, {}, {}, {}, {}, {}),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WaitScreenPreview() {
    TechstoreTheme { WaitScreen(DeviceUiState.Waiting(Instant.EPOCH, minutesLeft = 11), "Motorola moto g84") }
}
