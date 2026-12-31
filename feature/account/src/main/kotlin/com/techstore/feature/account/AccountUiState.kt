package com.techstore.feature.account

import com.techstore.core.domain.device.DeviceRegistration
import com.techstore.core.domain.session.MyProfile

data class AccountUiState(
    /** Null mientras se lee del equipo. */
    val profile: MyProfile? = null,
    val device: DeviceRegistration? = null,
    val online: Boolean = true,
    /** Está en el navegador o el servidor todavía no dice si cambió. */
    val changing: Boolean = false,
    val notice: Notice? = null,
)

/** Cómo terminó el cambio de contraseña. */
enum class Notice {
    Saved,
    OtherPerson,
    NoConnection,
    Unavailable,
    Failed,

    /** Volvió del navegador y falta que el servidor confirme el cambio. */
    Unconfirmed,
}

/** Lo que la persona puede hacer en Mi cuenta. */
internal class AccountActions(
    val onChangePassword: () -> Unit,
    val onConfirm: () -> Unit,
    val onSignOut: () -> Unit,
)
