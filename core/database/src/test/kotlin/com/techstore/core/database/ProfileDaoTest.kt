package com.techstore.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileDaoTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                TechstoreDatabase::class.java,
            ).build()
    private val profiles = database.profiles()

    @After
    fun close() = database.close()

    private suspend fun saved(sub: String) =
        profiles.observe(sub).first().entries.firstOrNull()?.let { (profile, branches) ->
            profile.displayName to branches.map { it.name }
        }

    @Test
    fun `guarda el perfil con sus sucursales en el orden del servidor`() =
        runTest {
            profiles.replace(ANA, listOf(BranchEntity("2", "Ñaña"), BranchEntity("1", "San Isidro")))
            assertEquals("Ana Torres" to listOf("Ñaña", "San Isidro"), saved("ana"))
        }

    @Test
    fun `cada actualización reemplaza todo lo anterior`() =
        runTest {
            profiles.replace(ANA, listOf(BranchEntity("1", "Miraflores"), BranchEntity("2", "San Isidro")))
            profiles.replace(ANA.copy(displayName = "Ana T."), listOf(BranchEntity("2", "San Isidro")))
            assertEquals("Ana T." to listOf("San Isidro"), saved("ana"))
        }

    @Test
    fun `sin sucursales el perfil también se guarda`() =
        runTest {
            profiles.replace(ANA, emptyList())
            assertEquals("Ana Torres" to emptyList<String>(), saved("ana"))
        }

    @Test
    fun `nadie ve los datos de otra persona`() =
        runTest {
            profiles.replace(ANA, listOf(BranchEntity("1", "Miraflores")))
            assertNull(saved("luis"))
            profiles.replace(ANA.copy(sub = "luis", displayName = "Luis Rojas"), emptyList())
            assertNull(saved("ana"))
        }

    @Test
    fun `borrar no deja nada`() =
        runTest {
            profiles.replace(ANA, listOf(BranchEntity("1", "Miraflores")))
            profiles.clear()
            profiles.replace(ANA, emptyList())
            assertEquals("Ana Torres" to emptyList<String>(), saved("ana"))
            profiles.clear()
            assertNull(saved("ana"))
        }

    @Test
    fun `al entrar otra persona no queda nada de la anterior`() =
        runTest {
            profiles.replace(ANA, listOf(BranchEntity("1", "Miraflores")))
            profiles.keepOnly("ana")
            assertEquals("Ana Torres" to listOf("Miraflores"), saved("ana"))
            profiles.keepOnly("luis")
            assertNull(saved("ana"))
            profiles.replace(ANA, emptyList())
            assertEquals("Ana Torres" to emptyList<String>(), saved("ana"))
        }

    private companion object {
        val ANA = ProfileEntity("ana", "1", "Ana Torres", 1_000)
    }
}
