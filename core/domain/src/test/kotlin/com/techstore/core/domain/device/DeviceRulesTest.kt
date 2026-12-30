package com.techstore.core.domain.device

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.Instant

class DeviceRulesTest {
    @ParameterizedTest
    @CsvSource("900, 15", "841, 15", "840, 14", "61, 2", "60, 1", "1, 1", "0, 0", "-600, 0")
    fun `CU08_E7 los minutos que faltan se cuentan hacia arriba`(
        seconds: Long,
        minutes: Int,
    ) {
        val now = Instant.parse("2027-02-22T15:12:00Z")
        assertEquals(minutes, DeviceAnswer.Wait(now.plusSeconds(seconds)).minutesLeft(now))
    }

    @Test
    fun `CU08_E4 solo un equipo aprobado deja ingresar`() {
        val pending =
            DeviceRegistration(
                id = "901",
                name = "Caja 3",
                branchName = "Centro",
                use = DeviceUse.Till,
                status = DeviceStatus.Pending,
                words = listOf("mate", "esbelto", "quinoa"),
            )
        assertFalse(pending.canSignIn)
        assertTrue(pending.copy(status = DeviceStatus.Approved, words = emptyList()).canSignIn)
    }
}
