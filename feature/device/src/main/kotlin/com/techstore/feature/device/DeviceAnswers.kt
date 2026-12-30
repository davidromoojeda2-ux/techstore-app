package com.techstore.feature.device

import com.techstore.core.domain.device.DeviceAnswer
import com.techstore.core.domain.device.DeviceRegistration
import java.time.Instant

/** La pantalla que sigue a la respuesta, o null si hay que quedarse en la misma y decir por qué. */
internal fun DeviceAnswer.nextScreen(now: Instant): DeviceUiState? =
    when (this) {
        is DeviceAnswer.Registered -> screenOf(registration)
        DeviceAnswer.InvalidCode -> DeviceUiState.InvalidCode
        is DeviceAnswer.Wait -> screenOf(this, now)
        DeviceAnswer.Removed -> DeviceUiState.NoAccess
        DeviceAnswer.Unknown -> DeviceUiState.Enter()
        else -> null
    }

private fun screenOf(device: DeviceRegistration) =
    if (device.canSignIn) DeviceUiState.Approved(device) else DeviceUiState.Pending(device)

/** Al terminar la espera se puede escribir otro código. */
internal fun screenOf(
    wait: DeviceAnswer.Wait,
    now: Instant,
): DeviceUiState {
    val left = wait.minutesLeft(now)
    return if (left == 0) DeviceUiState.Enter() else DeviceUiState.Waiting(wait.until, left)
}

internal fun DeviceAnswer.notice(online: Boolean): DeviceNotice =
    when (this) {
        is DeviceAnswer.Registered -> DeviceNotice.StillPending
        DeviceAnswer.WrongClock -> DeviceNotice.WrongClock
        DeviceAnswer.Unreachable -> if (online) DeviceNotice.Unreachable else DeviceNotice.Offline
        else -> DeviceNotice.Failed((this as? DeviceAnswer.Failed)?.code)
    }
