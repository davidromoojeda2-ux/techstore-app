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
}
