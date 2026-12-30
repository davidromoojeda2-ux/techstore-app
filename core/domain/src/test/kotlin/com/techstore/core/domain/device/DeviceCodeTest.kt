package com.techstore.core.domain.device

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class DeviceCodeTest {
    @ParameterizedTest
    @ValueSource(strings = ["K7M492QX", "k7m492qx", " k7m4 92qx ", "K7M4-92QX", "K7M492QXA"])
    fun `FR_003 da igual con mayúsculas, minúsculas, espacios o guiones`(typed: String) =
        assertEquals("K7M492QX", DeviceCode.clean(typed))

    @Test
    fun `solo quedan letras sin tilde y números`() = assertEquals("K7", DeviceCode.clean("Kñ7á·"))

    @Test
    fun `está completo con 8`() {
        assertFalse(DeviceCode.isComplete("K7M492Q"))
        assertTrue(DeviceCode.isComplete("K7M492QX"))
    }

    @Test
    fun `FR_003 el cuadro QR trae el código`() =
        assertEquals("K7M492QX", DeviceCode.fromQr("TECHSTORE:EQUIPO:K7M492QX"))

    @ParameterizedTest
    @ValueSource(
        strings = [
            "K7M492QX",
            "https://ejemplo.pe/TECHSTORE:EQUIPO:K7M492QX",
            "TECHSTORE:EQUIPO:K7M492Q",
            "TECHSTORE:EQUIPO:K7M492QXA",
            "TECHSTORE:EQUIPO:",
            "",
        ],
    )
    fun `otro cuadro QR no es un código`(text: String) = assertNull(DeviceCode.fromQr(text))
}
