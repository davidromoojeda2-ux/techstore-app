package com.techstore.core.security

import com.techstore.core.domain.session.DeviceTime
import com.techstore.core.domain.session.SessionLimit
import java.io.IOException
import java.util.concurrent.atomic.AtomicReference

/** Lleva la cuenta de las 12 h de la sesión (R10). Sin marcas legibles, la sesión se da por terminada. */
class SessionClock(
    private val store: SessionClockStore,
    private val now: () -> DeviceTime,
) {
    private val marks by lazy { AtomicReference(store.read()) }

    /** Al ingresar. Usa el disco. Lanza [IOException] si el equipo no puede guardar las marcas. */
    @Synchronized
    fun start() {
        val first = SessionLimit.start(now())
        store.write(first)
        marks.set(first)
    }

    /** Solo la primera vez lee el disco; después se puede llamar en el hilo principal. */
    fun isOver(): Boolean = marks.updateAndGet { it?.let { last -> SessionLimit.check(last, now()) } } == null

    /** Guarda la última hora vista, o borra las marcas si la sesión terminó. Usa el disco. */
    @Synchronized
    fun save() {
        val last = marks.get() ?: return store.delete()
        try {
            store.write(last)
        } catch (_: IOException) {
            // Sin espacio en el equipo: quedan las anteriores y se intenta en la siguiente
        }
    }

    /** Usa el disco. */
    @Synchronized
    fun end() {
        marks.set(null)
        store.delete()
    }
}
