package com.techstore.feature.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techstore.core.domain.connection.Connection
import com.techstore.core.domain.device.DeviceCode
import com.techstore.core.domain.device.DeviceRegistration
import com.techstore.core.domain.device.DeviceRepository
import com.techstore.core.domain.device.DeviceStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/** Registro de este equipo, antes del ingreso (CU-08). */
@HiltViewModel
class DeviceViewModel
    @Inject
    constructor(
        private val devices: DeviceRepository,
        private val connection: Connection,
        private val qr: QrReader,
        private val clock: Clock,
    ) : ViewModel() {
        private val current = MutableStateFlow<DeviceUiState>(DeviceUiState.Checking)
        val state: StateFlow<DeviceUiState> = current.asStateFlow()

        val model: String get() = devices.model

        /** Con el lector abierto, otro toque no abre un segundo. */
        private var scanning = false

        init {
            viewModelScope.launch {
                val saved = devices.saved()
                current.value =
                    when (saved?.status) {
                        null -> DeviceUiState.Enter()
                        DeviceStatus.Pending -> DeviceUiState.Pending(saved)
                        DeviceStatus.Approved -> DeviceUiState.Ready(open = false)
                    }
                // Pudieron aprobarlo con la app cerrada. Nadie tocó nada: si no se puede preguntar, no hay aviso
                if (saved?.status == DeviceStatus.Pending) ask(saved, quiet = true)
            }
        }

        fun write(typed: String) {
            val entering = idleEntry() ?: return
            val code = DeviceCode.clean(typed)
            if (code != entering.code) current.value = DeviceUiState.Enter(code)
        }

        fun register() {
            val code = idleEntry()?.code ?: return
            if (DeviceCode.isComplete(code)) viewModelScope.launch { send(code) }
        }

        fun scan() {
            val entering = idleEntry()
            if (entering == null || scanning) return
            scanning = true
            current.value = entering.copy(notice = null)
            viewModelScope.launch {
                val result = qr.read()
                scanning = false
                // Mientras se abría pudo escribir el código, y hasta enviarlo
                val latest = idleEntry() ?: return@launch
                when (result) {
                    QrResult.Cancelled -> {
                        // Cerró el lector: sigue con lo que tenía escrito
                    }

                    QrResult.Unavailable -> {
                        current.value = latest.copy(notice = DeviceNotice.NoReader)
                    }

                    is QrResult.Read -> {
                        val code = DeviceCode.fromQr(result.text)
                        if (code == null) current.value = DeviceUiState.InvalidCode else send(code)
                    }
                }
            }
        }

        fun check() {
            val pending = current.value as? DeviceUiState.Pending
            if (pending == null || pending.checking) return
            current.value = DeviceUiState.Pending(pending.device, checking = true)
            viewModelScope.launch { ask(pending.device, quiet = false) }
        }

        fun signIn() {
            if (current.value is DeviceUiState.Approved) current.value = DeviceUiState.Ready(open = true)
        }

        /** Deja escribir un código nuevo. */
        fun startAgain() {
            val state = current.value
            if (state == DeviceUiState.InvalidCode || state == DeviceUiState.NoAccess) {
                current.value = DeviceUiState.Enter()
            }
        }

        /** Mientras la app está en pantalla: lleva la cuenta de la espera. */
        suspend fun whileVisible() {
            state.map { (it as? DeviceUiState.Waiting)?.until }.distinctUntilChanged().collectLatest { until ->
                while (until != null) {
                    current.value = waiting(until, clock.instant())
                    delay(TICK_MILLIS)
                }
            }
        }

        private fun idleEntry() = (current.value as? DeviceUiState.Enter)?.takeUnless { it.sending }

        private suspend fun send(code: String) {
            current.value = DeviceUiState.Enter(code, sending = true)
            val answer = devices.register(code)
            current.value =
                answer.nextScreen(clock.instant())
                    ?: DeviceUiState.Enter(code, notice = answer.notice(connection.online.first()))
        }

        private suspend fun ask(
            device: DeviceRegistration,
            quiet: Boolean,
        ) {
            val answer = devices.check()
            // Otra consulta ya cambió la pantalla
            if (current.value !is DeviceUiState.Pending) return
            val next = answer.nextScreen(clock.instant())
            if (next != null && next !is DeviceUiState.Pending) {
                current.value = next
            } else if (!quiet) {
                current.value = DeviceUiState.Pending(device, notice = answer.notice(connection.online.first()))
            }
        }

        private companion object {
            const val TICK_MILLIS = 1_000L
        }
    }
