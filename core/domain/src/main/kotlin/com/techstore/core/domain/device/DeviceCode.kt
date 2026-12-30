package com.techstore.core.domain.device

import java.util.Locale

/** Código de registro: 8 letras y números (CU-08, FR-002 y FR-003). El servidor decide si sirve. */
object DeviceCode {
    const val LENGTH = 8
    private val OTHERS = Regex("[^0-9A-Za-z]")
    private val QR = Regex("TECHSTORE:EQUIPO:([0-9A-Z]{$LENGTH})")

    /** Lo que se escribió o se pegó, sin espacios ni guiones y en mayúsculas. */
    fun clean(typed: String): String = typed.replace(OTHERS, "").uppercase(Locale.ROOT).take(LENGTH)

    fun isComplete(code: String) = code.length == LENGTH

    /** El código que trae el cuadro QR de la web, o null si es otro cuadro. */
    fun fromQr(text: String): String? = QR.matchEntire(text)?.groupValues?.get(1)
}
