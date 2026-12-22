package com.techstore.core.domain.session

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

/** Un equipo con sus dos relojes: el de la pared, que cualquiera cambia, y el contador desde que se encendió. */
class SessionLimitTest {
    private var wall = Instant.parse("2027-01-20T13:00:00Z")
    private var sinceBoot = Duration.ofHours(30)
    private var boot = 7
    private var marks: SessionMarks? = SessionLimit.start(now())

    private fun now() = DeviceTime(wall, sinceBoot, boot)

    private fun pass(time: Duration) {
        wall += time
        sinceBoot += time
    }

    private fun restart(off: Duration = Duration.ZERO) {
        wall += off
        sinceBoot = Duration.ofMinutes(1)
        boot++
    }

    /** Lo que hace la app al abrirse o mientras está en pantalla. */
    private fun look(): SessionMarks? = marks?.let { SessionLimit.check(it, now()) }.also { marks = it }

    @Test
    fun `H1_E17 la sesión dura 12 horas desde el ingreso`() {
        pass(LIMIT - SECOND)
        assertNotNull(look())
        pass(SECOND)
        assertNull(look())
    }

    @Test
    fun `H1_E17 usar la app no alarga las 12 horas`() {
        repeat(11) {
            pass(HOUR)
            assertNotNull(look())
        }
        pass(HOUR)
        assertNull(look())
    }

    @Test
    fun `H1_E17 atrasar el reloj no alarga la sesión`() {
        pass(HOUR)
        look()
        wall -= Duration.ofHours(2)
        assertNull(look())
    }

    @Test
    fun `H1_E17 atrasarlo sin que la app lo vea tampoco`() {
        pass(LIMIT)
        wall -= LIMIT
        assertNull(look())
    }

    @Test
    fun `H1_E17 un ajuste de hasta 5 minutos no cierra la sesión`() {
        pass(HOUR)
        look()
        wall -= FIVE_MINUTES
        assertNotNull(look())
        wall -= SECOND
        assertNull(look())
    }

    @Test
    fun `H1_E17 atrasarlo de a pocos no suma tiempo, aunque se reinicie`() {
        restart()
        repeat(12 * 12 - 1) {
            pass(FIVE_MINUTES)
            assertNotNull(look())
            wall -= FIVE_MINUTES
        }
        restart()
        pass(FIVE_MINUTES * 2)
        assertNull(look())
    }

    @Test
    fun `H1_E17 adelantar el reloj 12 horas cierra la sesión`() {
        wall += LIMIT
        assertNull(look())
    }

    @Test
    fun `H1_E17 al reiniciar cuenta también el tiempo apagado`() {
        pass(HOUR)
        look()
        restart(off = Duration.ofHours(10))
        assertNotNull(look())
        pass(HOUR)
        assertNull(look())
    }

    @Test
    fun `H1_E17 límite aceptado, reiniciar y volver justo a la última hora vista oculta el tiempo apagado`() {
        pass(HOUR)
        val seen = look()!!.lastSeenAt
        restart(off = Duration.ofHours(20))
        wall = seen
        assertNotNull(look())
        pass(LIMIT - HOUR)
        assertNull(look())
    }

    @Test
    fun `las marcas del ingreso guardan los dos relojes`() {
        assertEquals(SessionMarks(wall, sinceBoot, boot, wall), marks)
    }

    private companion object {
        val SECOND: Duration = Duration.ofSeconds(1)
        val HOUR: Duration = Duration.ofHours(1)
        val LIMIT: Duration = Duration.ofHours(12)
        val FIVE_MINUTES: Duration = Duration.ofMinutes(5)

        operator fun Duration.times(count: Long): Duration = multipliedBy(count)
    }
}
