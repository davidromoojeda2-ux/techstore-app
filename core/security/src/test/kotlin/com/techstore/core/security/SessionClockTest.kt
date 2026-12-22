package com.techstore.core.security

import com.techstore.core.domain.session.DeviceTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant

class SessionClockTest {
    @TempDir
    lateinit var folder: File

    private val key = FakeKey()
    private val file get() = File(folder, "marcas")
    private var now = DeviceTime(Instant.parse("2027-01-20T13:00:00Z"), Duration.ofHours(3), 7)

    /** Otra instancia, como al volver a abrir la app. */
    private fun clock(key: SessionKey = this.key) = SessionClock(SessionClockStore(file, key)) { now }

    private fun moveWall(hours: Long) {
        now = now.copy(wall = now.wall + Duration.ofHours(hours))
    }

    @Test
    fun `H1_E17 al volver a abrir la app siguen contando las 12 horas del ingreso`() {
        clock().start()
        moveWall(11)
        assertFalse(clock().isOver())
        moveWall(1)
        assertTrue(clock().isOver())
    }

    @Test
    fun `H1_E17 recuerda la última hora vista al volver a abrirla`() {
        clock().apply {
            start()
            moveWall(2)
            isOver()
            save()
        }
        moveWall(-1)
        assertTrue(clock().isOver())
    }

    @Test
    fun `una sesión terminada no revive aunque se corrija el reloj`() {
        val clock = clock().apply { start() }
        moveWall(12)
        assertTrue(clock.isOver())
        moveWall(-12)
        assertTrue(clock.isOver())
        clock.save()
        assertTrue(clock().isOver())
    }

    @Test
    fun `sin marcas, o si no se pueden leer, hay que ingresar otra vez`() {
        assertTrue(clock().isOver())
        clock().start()
        assertTrue(clock(FakeKey()).isOver())
        assertFalse(file.exists())
    }

    @Test
    fun `al terminar borra las marcas y guardar tarde no las revive`() {
        val clock = clock().apply { start() }
        clock.end()
        clock.save()
        assertFalse(file.exists())
        assertTrue(clock.isOver())
    }

    @Test
    fun `las marcas no quedan a la vista`() {
        clock().start()
        val login =
            now.wall
                .toEpochMilli()
                .toHexString()
        assertFalse(login in file.readBytes().toHexString())
    }

    @Test
    fun `si el equipo no puede guardarlas, no empieza la sesión`() {
        val dead = FakeKey(repairable = false).apply { broken = true }
        assertThrows(IOException::class.java) { clock(dead).start() }
        assertEquals(true, clock(dead).isOver())
    }
}
