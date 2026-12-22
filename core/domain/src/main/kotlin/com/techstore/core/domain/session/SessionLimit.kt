package com.techstore.core.domain.session

import java.time.Duration
import java.time.Instant

/**
 * La hora del equipo, vista de dos formas.
 *
 * @param wall la que muestra el equipo. Cualquiera puede cambiarla.
 * @param sinceBoot tiempo encendido, también dormido. Nadie puede cambiarlo, pero empieza de cero al reiniciar.
 * @param bootCount cuántas veces se encendió el equipo.
 */
data class DeviceTime(
    val wall: Instant,
    val sinceBoot: Duration,
    val bootCount: Int,
)

/**
 * Cuándo empezó la sesión según cada reloj y la última hora vista.
 *
 * [elapsedAtLogin] es negativo si el equipo se reinició después del ingreso.
 */
data class SessionMarks(
    val loginAt: Instant,
    val elapsedAtLogin: Duration,
    val bootCount: Int,
    val lastSeenAt: Instant,
)

/** La sesión de la app dura 12 h desde el ingreso, también sin conexión y aunque cambien el reloj (FR-007, R10). */
object SessionLimit {
    private val LIMIT = Duration.ofHours(12)

    // La red corrige la hora del equipo de vez en cuando: eso no es atrasar el reloj
    private val TOLERANCE = Duration.ofMinutes(5)

    fun start(now: DeviceTime) = SessionMarks(now.wall, now.sinceBoot, now.bootCount, now.wall)

    /** Las marcas al día, que hay que guardar, o null si la sesión terminó. */
    fun check(
        marks: SessionMarks,
        now: DeviceTime,
    ): SessionMarks? {
        if (now.wall < marks.lastSeenAt - TOLERANCE) return null
        val lastSeenAt = maxOf(marks.lastSeenAt, now.wall)
        val byClock = Duration.between(marks.loginAt, lastSeenAt)
        val byCounter = if (now.bootCount == marks.bootCount) now.sinceBoot - marks.elapsedAtLogin else Duration.ZERO
        val spent = maxOf(byClock, byCounter)
        // Los dos relojes quedan con el mayor de los dos tiempos: así no se pierde al reiniciar
        return SessionMarks(lastSeenAt - spent, now.sinceBoot - spent, now.bootCount, lastSeenAt)
            .takeIf { spent < LIMIT }
    }
}
