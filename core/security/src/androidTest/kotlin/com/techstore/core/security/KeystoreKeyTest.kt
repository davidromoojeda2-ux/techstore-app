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

    private val key = KeystoreKey("prueba")

    private fun store() = EncryptedTokenStore(file, key)

    @After
    fun clean() {
        store().clear()
        key.reset()
    }

    @Test
    fun cifraYLeeConLaMismaClave() {
        val tokens = SessionTokens("acceso", "renovacion", 1_000, "https://ejemplo/token")
        store().save(tokens)
        assertEquals(tokens, store().read())
    }

    @Test
    fun laClaveNoSaleDelEquipo() = assertNull(key.get().encoded)

    @Test
    fun conOtraClaveSePuedeSeguirGuardando() {
        val tokens = SessionTokens("acceso", "renovacion", 1_000, "https://ejemplo/token")
        store().save(tokens)
        key.reset()
        assertNull(store().read())
        store().save(tokens)
        assertEquals(tokens, store().read())
    }
}
