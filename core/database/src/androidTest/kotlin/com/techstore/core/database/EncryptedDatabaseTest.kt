package com.techstore.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.security.DatabaseKeyStore
import com.techstore.core.security.KeystoreKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Solo corre en un equipo: SQLCipher es código nativo de Android. */
@RunWith(AndroidJUnit4::class)
class EncryptedDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val keyFile = File(context.noBackupFilesDir, "clave-prueba")
    private val alias = KeystoreKey("prueba-base")
    private val file get() = context.getDatabasePath(TechstoreDatabase.NAME)

    @Before
    @After
    fun clean() {
        context.deleteDatabase(TechstoreDatabase.NAME)
        keyFile.delete()
        alias.reset()
    }

    private fun <T> withDatabase(block: suspend (ProfileDao) -> T): T {
        val database = TechstoreDatabase.open(context, DatabaseKeyStore(keyFile, alias))
        return try {
            runBlocking { block(database.profiles()) }
        } finally {
            database.close()
        }
    }

    private fun save() = withDatabase { it.replace(ANA, listOf(BranchEntity("1", "Miraflores"))) }

    private fun names() =
        withDatabase { dao ->
            dao
                .observe("ana")
                .first()
                .keys
                .map { it.displayName }
        }

    @Test
    fun losDatosSiguenAlVolverAAbrirla() {
        save()
        assertEquals(listOf("Ana Torres"), names())
    }

    @Test
    fun sinSuClaveNoSePuedeLeer() {
        save()
        val content =
            file.parentFile!!
                .listFiles()!!
                .filter { it.name.startsWith(file.name) }
                .map { it.readBytes() }
        assertTrue(content.sumOf { it.size } > 0)
        content.map { it.decodeToString() }.forEach {
            assertFalse("SQLite format 3" in it)
            assertFalse("Ana Torres" in it)
            assertFalse("Miraflores" in it)
        }
        val copy = file.copyTo(File(context.cacheDir, "copia"), overwrite = true)
        assertThrows(SQLiteException::class.java) {
            SQLiteDatabase
                .openDatabase(copy.path, null, SQLiteDatabase.OPEN_READONLY) { }
                .use { it.rawQuery("SELECT * FROM profile", null).use { rows -> rows.count } }
        }
    }

    @Test
    fun siSePierdeLaClaveEmpiezaDeNuevo() {
        save()
        alias.reset()
        assertEquals(emptyList<String>(), names())
        save()
        assertEquals(listOf("Ana Torres"), names())
    }

    @Test
    fun siElArchivoSeDanaEmpiezaDeNuevo() {
        save()
        file.writeBytes(ByteArray(8_192) { 7 })
        assertEquals(emptyList<String>(), names())
        save()
        assertEquals(listOf("Ana Torres"), names())
    }

    private companion object {
        val ANA = ProfileEntity("ana", "1", "Ana Torres", 1_000)
    }
}
