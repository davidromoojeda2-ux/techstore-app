package com.techstore.feature.account

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techstore.core.domain.connection.Connection
import com.techstore.core.domain.device.DeviceRepository
import com.techstore.core.domain.session.ChangeMyPassword
import com.techstore.core.domain.session.PasswordChange
import com.techstore.core.domain.session.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Mi cuenta (CU-08, historia 5). Todo sale de lo guardado en el equipo; solo cambiar la contraseña usa internet. */
@HiltViewModel
class AccountViewModel
    @Inject
    constructor(
        profiles: ProfileRepository,
        devices: DeviceRepository,
        connection: Connection,
        private val changeMyPassword: ChangeMyPassword,
        private val kept: SavedStateHandle,
    ) : ViewModel() {
        private val current = MutableStateFlow(AccountUiState())
        val state: StateFlow<AccountUiState> = current.asStateFlow()

        init {
            viewModelScope.launch {
                profiles.saved.collect { saved ->
                    // Sin sesión no queda ningún aviso para la próxima persona
                    current.update { it.copy(profile = saved?.profile, notice = it.notice.takeIf { saved != null }) }
                }
            }
            viewModelScope.launch {
                val device = devices.saved()
                current.update { it.copy(device = device) }
            }
            viewModelScope.launch {
                connection.online.collect { online -> current.update { it.copy(online = online) } }
            }
            // Android cerró la app mientras estaba en el navegador: el servidor dice si alcanzó a cambiarla
            if (kept.get<Boolean>(CHANGING) == true) confirm()
        }

        fun changePassword() = settle { changeMyPassword() }

        fun confirm() = settle { changeMyPassword.confirm() }

        fun dismiss() = current.update { it.copy(notice = null) }

        private fun settle(change: suspend () -> PasswordChange) {
            if (current.value.changing) return
            current.update { it.copy(changing = true, notice = null) }
            kept[CHANGING] = true
            viewModelScope.launch {
                val notice = noticeOf(change())
                kept[CHANGING] = false
                current.update { it.copy(changing = false, notice = notice) }
                if (notice == Notice.Saved) {
                    delay(SAVED_MILLIS)
                    current.update { if (it.notice == Notice.Saved) it.copy(notice = null) else it }
                }
            }
        }

        private fun noticeOf(change: PasswordChange): Notice? =
            when (change) {
                PasswordChange.Saved -> Notice.Saved

                PasswordChange.OtherPerson -> Notice.OtherPerson

                PasswordChange.NoConnection -> Notice.NoConnection

                PasswordChange.Unavailable -> Notice.Unavailable

                PasswordChange.Failed -> Notice.Failed

                PasswordChange.Unconfirmed -> Notice.Unconfirmed

                // Sin sesión, la app ya está mostrando el ingreso
                PasswordChange.Cancelled, PasswordChange.SignedOut -> null
            }

        private companion object {
            const val CHANGING = "changing"
            const val SAVED_MILLIS = 6_000L
        }
    }
