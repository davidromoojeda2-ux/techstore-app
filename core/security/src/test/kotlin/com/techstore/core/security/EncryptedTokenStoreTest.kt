package com.techstore.core.security

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.security.ProviderException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class EncryptedTokenStoreTest {
    @TempDir
    lateinit var folder: File

    private val file get() = File(folder, "session")
    private val key = FakeKey()

    private fun store(key: SessionKey = this.key) = EncryptedTokenStore(file, key)

    @Test
    fun `H1_E9 al volver a abrir la app la sesión sigue ahí`() =
        runTest {
            store().save(TOKENS)
            assertEquals(TOKENS, store().read())
            assertTrue(store().signedIn.first())
        }

    @Test
    fun `sin haber ingresado no hay sesión`() =
        runTest {
            assertNull(store().read())
            assertFalse(store().signedIn.first())
        }

    @Test
    fun `nada queda legible en el archivo`() {
        store().save(TOKENS)
        val text = file.readBytes().toString(Charsets.ISO_8859_1)
        listOf(TOKENS.accessToken, TOKENS.refreshToken, TOKENS.tokenEndpoint).forEach { assertFalse(it in text) }
    }

    @Test
    fun `cada guardado cifra distinto`() {
        store().save(TOKENS)
        val first = file.readBytes()
        store().save(TOKENS)
        assertFalse(first.contentEquals(file.readBytes()))
    }

    @Test
    fun `borrar no deja el archivo`() =
        runTest {
            val store = store()
            store.save(TOKENS)
            store.clear()
            assertNull(store.read())
            assertFalse(store.signedIn.first())
            assertEquals(emptyList<File>(), folder.listFiles()!!.toList())
        }

    @Test
    fun `si la clave cambió o el archivo se dañó, pide ingresar otra vez`() {
        store().save(TOKENS)
        assertNull(store(FakeKey()).read())
        assertFalse(file.exists())

        file.writeBytes(byteArrayOf(1, 2, 3))
        assertNull(store().read())
    }

    @Test
    fun `si la clave se dañó, crea otra y guarda la sesión`() {
        store(key.apply { broken = true }).save(TOKENS)
        assertEquals(TOKENS, store().read())
    }

    @Test
    fun `si ni la clave nueva sirve, avisa sin cerrar la app`() {
        val dead = FakeKey(repairable = false).apply { broken = true }
        assertThrows(IOException::class.java) { store(dead).save(TOKENS) }
        file.writeBytes(ByteArray(40))
        assertNull(store(dead).read())
    }

    @Test
    fun `una renovación tardía no revive una sesión borrada`() {
        val store = store()
        store.save(TOKENS)
        assertTrue(store.replace(TOKENS, RENEWED))
        assertFalse(store.replace(TOKENS, null))
        assertEquals(RENEWED, store.read())

        store.clear()
        assertFalse(store.replace(RENEWED, TOKENS))
        assertNull(store().read())
    }

    @Test
    fun `borrar quita también lo que dejó un guardado a medias`() {
        val draft = File(folder, "session.nuevo").apply { writeText("a medias") }
        store().clear()
        assertFalse(draft.exists())
    }

    private class FakeKey(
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

    private companion object {
        val RENEWED = SessionTokens("acceso-2", "renovacion-2", 2_000, "http://localhost:18080/token")
        val TOKENS = SessionTokens("acceso-1", "renovacion-1", 1_000, "http://localhost:18080/token")
    }
}
