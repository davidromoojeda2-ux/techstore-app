package com.techstore.core.domain.device

import java.time.Duration
import java.time.Instant

/** El registro de este equipo. No depende de quién ingresa: cerrar la sesión no lo quita (FR-011). */
interface DeviceRepository {
    /** Marca y modelo, como «Motorola moto g84». */
    val model: String

    /** El registro guardado en el equipo, o null si no tiene. No necesita conexión. */
    suspend fun saved(): DeviceRegistration?

    /** Usa el código. Enviarlo otra vez desde este equipo no lo registra dos veces (E8). */
    suspend fun register(code: String): DeviceAnswer

    /** Pregunta al servidor cómo está este equipo. */
    suspend fun check(): DeviceAnswer
}

sealed interface DeviceAnswer {
    data class Registered(
        val registration: DeviceRegistration,
    ) : DeviceAnswer

    /** El código venció, ya se usó, se anuló o nunca existió. El servidor no dice cuál (E6). */
    data object InvalidCode : DeviceAnswer

    /** Demasiados códigos incorrectos (E7). */
    data class Wait(
        val until: Instant,
    ) : DeviceAnswer {
        /** Hacia arriba: con 30 segundos todavía falta 1. Al terminar, 0. */
        fun minutesLeft(now: Instant): Int =
            Duration
                .between(now, until)
                .plusMinutes(1)
                .minusNanos(1)
                .toMinutes()
                .toInt()
                .coerceAtLeast(0)
    }

    /** Lo rechazaron o lo quitaron. La clave y el registro ya se borraron (E5). */
    data object Removed : DeviceAnswer

    /** El servidor no conoce este equipo: hay que registrarlo. */
    data object Unknown : DeviceAnswer

    /** La hora del equipo no es la del servidor. */
    data object WrongClock : DeviceAnswer

    data object Unreachable : DeviceAnswer

    /** @param code el que la persona da al equipo técnico. */
    data class Failed(
        val code: String?,
    ) : DeviceAnswer
}
