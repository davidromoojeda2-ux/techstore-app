package com.techstore.core.security

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class EncryptedTokenStoreTest {
    @TempDir
    lateinit var folder: File

    private val file get() = File(folder, "session")
    private val key = newKey()

    private fun store(key: SecretKey = this.key) = EncryptedTokenStore(file) { key }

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
        assertNull(store(newKey()).read())
        assertFalse(file.exists())

        file.writeBytes(byteArrayOf(1, 2, 3))
        assertNull(store().read())
    }

    private fun newKey() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private companion object {
        val TOKENS = SessionTokens("acceso-1", "renovacion-1", 1_000, "http://localhost:18080/token")
    }
}
