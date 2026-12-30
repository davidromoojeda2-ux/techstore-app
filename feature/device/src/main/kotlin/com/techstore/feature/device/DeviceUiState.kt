package com.techstore.feature.device

import com.techstore.core.domain.device.DeviceRegistration
import java.time.Instant

sealed interface DeviceUiState {
    /** Todavía no se sabe si el equipo está registrado. */
    data object Checking : DeviceUiState

    /** @param sending se está enviando el código. */
    data class Enter(
        val code: String = "",
        val sending: Boolean = false,
        val notice: DeviceNotice? = null,
    ) : DeviceUiState

    data object InvalidCode : DeviceUiState

    /** Escribió demasiados códigos que no sirven (E7). */
    data class Waiting(
        val until: Instant,
        val minutesLeft: Int,
    ) : DeviceUiState

    data class Pending(
        val device: DeviceRegistration,
        val checking: Boolean = false,
        val notice: DeviceNotice? = null,
    ) : DeviceUiState

    /** Lo acaban de aprobar. */
    data class Approved(
        val device: DeviceRegistration,
    ) : DeviceUiState

    data object NoAccess : DeviceUiState

    /** El equipo ya puede entrar: sigue el ingreso. [open] lo abre sin otro toque. */
    data class Ready(
        val open: Boolean,
    ) : DeviceUiState
}

/** Por qué no se pudo seguir. Lo escrito y lo guardado se conservan. */
sealed interface DeviceNotice {
    data object Offline : DeviceNotice

    /** Hay conexión, pero el servidor no responde. */
    data object Unreachable : DeviceNotice

    data object WrongClock : DeviceNotice

    data object StillPending : DeviceNotice

    data object NoReader : DeviceNotice

    /** @param code el que la persona da al equipo técnico. */
    data class Failed(
        val code: String?,
    ) : DeviceNotice
}
