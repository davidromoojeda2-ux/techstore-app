package com.techstore.feature.device

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techstore.core.designsystem.component.LoadingState
import com.techstore.core.designsystem.component.WarningNotice
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.domain.device.DeviceRegistration

/**
 * Entrada de la feature: registra el equipo y, cuando ya puede entrar, muestra [signIn].
 *
 * @param signIn el ingreso. Recibe si hay que abrirlo en el acto, porque ya tocaron «Iniciar sesión».
 */
@Composable
fun DeviceRoute(
    viewModel: DeviceViewModel = viewModel(),
    signIn: @Composable (open: Boolean) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, viewModel) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.whileVisible() }
    }
    val actions =
        DeviceActions(
            onWrite = viewModel::write,
            onRegister = viewModel::register,
            onScan = viewModel::scan,
            onCheck = viewModel::check,
            onSignIn = viewModel::signIn,
            onStartAgain = viewModel::startAgain,
        )
    val shown = state
    if (shown is DeviceUiState.Ready) signIn(shown.open) else DeviceScreen(shown, viewModel.model, actions)
}

/** Lo que la persona puede hacer en estas pantallas. */
internal class DeviceActions(
    val onWrite: (String) -> Unit,
    val onRegister: () -> Unit,
    val onScan: () -> Unit,
    val onCheck: () -> Unit,
    val onSignIn: () -> Unit,
    val onStartAgain: () -> Unit,
)

/** @param model cómo se llama el equipo mientras no tiene nombre. */
@Composable
internal fun DeviceScreen(
    state: DeviceUiState,
    model: String,
    actions: DeviceActions,
) {
    val modifier = Modifier.fillMaxSize().safeDrawingPadding()
    when (state) {
        DeviceUiState.Checking -> {
            LoadingState(stringResource(R.string.device_checking), modifier.padding(top = Spacing.Xxxl))
        }

        is DeviceUiState.Enter -> {
            RegisterDeviceScreen(state, model, actions, modifier)
        }

        DeviceUiState.InvalidCode -> {
            InvalidCodeScreen(model, actions.onStartAgain, modifier)
        }

        is DeviceUiState.Waiting -> {
            WaitScreen(state, model, modifier)
        }

        is DeviceUiState.Pending -> {
            PendingDeviceScreen(state, actions.onCheck, modifier)
        }

        is DeviceUiState.Approved -> {
            ApprovedDeviceScreen(state.device, actions.onSignIn, modifier)
        }

        DeviceUiState.NoAccess -> {
            NoAccessScreen(model, actions.onStartAgain, modifier)
        }

        is DeviceUiState.Ready -> {
            // La ruta muestra el ingreso
        }
    }
}

/** @param action el botón que hay que tocar otra vez. */
@Composable
internal fun DeviceWarning(
    notice: DeviceNotice,
    action: String,
) = WarningNotice(
    when (notice) {
        DeviceNotice.Offline -> stringResource(R.string.notice_offline, action)
        DeviceNotice.Unreachable -> stringResource(R.string.notice_unreachable, action)
        DeviceNotice.WrongClock -> stringResource(R.string.notice_clock, action)
        DeviceNotice.StillPending -> stringResource(R.string.notice_still_pending)
        DeviceNotice.NoReader -> stringResource(R.string.notice_no_reader)
        is DeviceNotice.Failed -> failedText(notice, action)
    },
)

@Composable
private fun failedText(
    notice: DeviceNotice.Failed,
    action: String,
) = when (notice.code) {
    null -> stringResource(R.string.notice_failed, action)
    else -> stringResource(R.string.notice_failed_code, action, notice.code)
}

/** «Caja 3, Centro». */
@Composable
internal fun nameOf(device: DeviceRegistration) = stringResource(R.string.device_name, device.name, device.branchName)
