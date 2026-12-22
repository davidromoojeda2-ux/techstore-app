package com.techstore.core.security

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException

class DatabaseKeyStoreTest {
    @TempDir
    lateinit var folder: File

    private val key = FakeKey()
    private val file get() = File(folder, "clave")
    private var created = 0

    private fun read(key: SessionKey = this.key) = DatabaseKeyStore(file, key).read { created++ }

    @Test
    fun `la primera vez crea una clave y después entrega la misma`() {
        val first = read()
        assertEquals(32, first.size)
        assertArrayEquals(first, read())
        assertEquals(1, created)
    }

    @Test
    fun `la clave no queda a la vista en el archivo`() {
        val secret = read().toHexString()
        assertFalse(secret in file.readBytes().toHexString())
    }

    @Test
    fun `si no se puede leer, crea otra y avisa para borrar la base anterior`() {
        val lost = read()
        val another = read(FakeKey())
        assertFalse(lost.contentEquals(another))
        assertEquals(2, created)
    }

    @Test
    fun `si el equipo no puede guardarla, lo dice`() {
        val dead = FakeKey(repairable = false).apply { broken = true }
        assertThrows(IOException::class.java) { read(dead) }
    }

    @Test
    fun `H1_E14 borrarla no deja el archivo y la siguiente es otra`() {
        val first = read()
        DatabaseKeyStore(file, key).delete()
        assertFalse(file.exists())
        assertFalse(first.contentEquals(read()))
    }

    @Test
    fun `H1_E14 si el archivo sobrevive al borrado, ya no se puede leer`() {
        val first = read()
        val copy = file.readBytes()
        DatabaseKeyStore(file, key).delete()
        file.writeBytes(copy)
        assertFalse(first.contentEquals(read()))
    }

    @Test
    fun `si Android no puede borrar su clave, el archivo se borra igual`() {
        read()
        key.stuck = true
        DatabaseKeyStore(file, key).delete()
        assertFalse(file.exists())
    }
}
