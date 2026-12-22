package com.techstore.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class LocalDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val opened = mutableListOf<TechstoreDatabase>()
    private val database =
        LocalDatabase(
            open = {
                Room.databaseBuilder(context, TechstoreDatabase::class.java, NAME).build().also(opened::add)
            },
            delete = { context.deleteDatabase(NAME) },
        )

    @After
    fun clean() {
        opened.forEach { it.close() }
        context.deleteDatabase(NAME)
    }

    private suspend fun save() = database.use { it().replace(ANA, emptyList()) }

    private suspend fun names() =
        database
            .use { it().observe("ana") }
            .first()
            .keys
            .map { it.displayName }

    @Test
    fun `H1_E14 borrarla no deja el archivo y después se puede volver a usar`() =
        runTest {
            save()
            assertEquals(listOf("Ana Torres"), names())
            assertEquals("Se abre una sola vez", 1, opened.size)

            database.erase()
            assertFalse(context.getDatabasePath(NAME).exists())
            assertFalse(opened.single().isOpen)

            assertEquals(emptyList<String>(), names())
            save()
            assertEquals(listOf("Ana Torres"), names())
        }

    @Test
    fun `borra también la que quedó de antes sin haberla abierto`() =
        runTest {
            save()
            opened.single().close()
            LocalDatabase({ error("no hace falta abrirla") }, { context.deleteDatabase(NAME) }).erase()
            assertFalse(context.getDatabasePath(NAME).exists())
        }

    @Test
    fun `no la crea si al final no hacía falta`() =
        runTest {
            database.use { }
            assertTrue(opened.isEmpty())
        }

    @Test
    fun `si nunca se pudo abrir, la borra igual`() =
        runTest {
            var deleted = false
            val broken = LocalDatabase({ throw IOException("sin espacio") }, { deleted = true })
            assertTrue(runCatching { broken.use { it() } }.isFailure)
            broken.erase()
            assertTrue(deleted)
        }

    @Test
    fun `espera a que termine lo que se estaba guardando`() =
        runTest {
            val saving = CompletableDeferred<Unit>()
            launch {
                database.use {
                    saving.await()
                    it().replace(ANA, emptyList())
                }
            }
            runCurrent()
            val erasing = launch { database.erase() }
            runCurrent()
            assertTrue(erasing.isActive)
            saving.complete(Unit)
            erasing.join()
            assertEquals(emptyList<String>(), names())
        }

    private companion object {
        const val NAME = "prueba.db"
        val ANA = ProfileEntity("ana", "1", "Ana Torres", 1_000)
    }
}
