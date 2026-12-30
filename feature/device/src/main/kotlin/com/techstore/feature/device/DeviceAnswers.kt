package com.techstore.feature.device

import com.techstore.core.domain.device.DeviceAnswer
import com.techstore.core.domain.device.DeviceRegistration
import com.techstore.core.domain.device.DeviceStatus
import java.time.Duration
import java.time.Instant

/** La pantalla que sigue a la respuesta, o null si hay que quedarse en la misma y decir por qué. */
internal fun DeviceAnswer.nextScreen(now: Instant): DeviceUiState? =
    when (this) {
        is DeviceAnswer.Registered -> screenOf(registration)
        DeviceAnswer.InvalidCode -> DeviceUiState.InvalidCode
        is DeviceAnswer.Wait -> waiting(until, now)
        DeviceAnswer.Removed -> DeviceUiState.NoAccess
        DeviceAnswer.Unknown -> DeviceUiState.Enter()
        else -> null
    }

private fun screenOf(device: DeviceRegistration) =
    when (device.status) {
        DeviceStatus.Pending -> DeviceUiState.Pending(device)
        DeviceStatus.Approved -> DeviceUiState.Approved(device)
    }

internal fun DeviceAnswer.notice(online: Boolean): DeviceNotice =
    when (this) {
        is DeviceAnswer.Registered -> DeviceNotice.StillPending
        DeviceAnswer.WrongClock -> DeviceNotice.WrongClock
        DeviceAnswer.Unreachable -> if (online) DeviceNotice.Unreachable else DeviceNotice.Offline
        else -> DeviceNotice.Failed((this as? DeviceAnswer.Failed)?.code)
    }

/** Al terminar la espera se puede escribir otro código. */
internal fun waiting(
    until: Instant,
    now: Instant,
): DeviceUiState {
    val left = Duration.between(now, until)
    if (left.isNegative || left.isZero) return DeviceUiState.Enter()
    // Hacia arriba: con 30 segundos todavía falta un minuto
    return DeviceUiState.Waiting(
        until,
        left
            .plusMinutes(1)
            .minusNanos(1)
            .toMinutes()
            .toInt(),
    )
}
