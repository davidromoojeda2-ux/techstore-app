package com.techstore.core.security

import java.security.ProviderException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

internal class FakeKey(
    private val repairable: Boolean = true,
) : SessionKey {
    var broken = false
    private var key = newKey()

    // Así falla Android Keystore cuando pierde la clave
    override fun get(): SecretKey = if (broken) throw ProviderException("clave dañada") else key

    override fun reset() {
        key = newKey()
        if (repairable) broken = false
    }

    private fun newKey() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
}
