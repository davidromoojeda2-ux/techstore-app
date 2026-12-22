package com.techstore.core.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** La clave real de Android Keystore, que no existe fuera de un equipo. */
@RunWith(AndroidJUnit4::class)
class KeystoreKeyTest {
    private val file = File(InstrumentationRegistry.getInstrumentation().targetContext.noBackupFilesDir, "prueba")

    private fun store() = EncryptedTokenStore(file) { keystoreKey("prueba") }

    @After
    fun clean() = store().clear()

    @Test
    fun cifraYLeeConLaMismaClave() {
        val tokens = SessionTokens("acceso", "renovacion", 1_000, "https://ejemplo/token")
        store().save(tokens)
        assertEquals(tokens, store().read())
    }

    @Test
    fun laClaveNoSaleDelEquipo() = assertNull(keystoreKey("prueba").encoded)
}
