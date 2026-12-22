package com.techstore.core.data.session

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.data.FakeTokens
import com.techstore.core.database.LocalDatabase
import com.techstore.core.database.ProfileEntity
import com.techstore.core.database.TechstoreDatabase
import com.techstore.core.domain.session.DeviceTime
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.security.SessionClock
import com.techstore.core.security.SessionClockStore
import com.techstore.core.security.SessionKey
import com.techstore.core.security.SessionTokens
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Duration
import java.time.Instant
import javax.crypto.spec.SecretKeySpec

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DeviceSessionRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val marks = File(context.cacheDir, "marcas")
    private var now = DeviceTime(Instant.parse("2027-01-20T13:00:00Z"), Duration.ofHours(3), 7)
    private val tokens = FakeTokens("ana")
    private val clock = newClock().apply { start() }
    private var open: TechstoreDatabase? = null
    private val database =
        LocalDatabase(
            open = { Room.databaseBuilder(context, TechstoreDatabase::class.java, NAME).build().also { open = it } },
            delete = { context.deleteDatabase(NAME) },
        )
    private val closed = mutableListOf<SessionTokens>()
    private var keycloak = CompletableDeferred(Unit)

    private fun newClock() = SessionClock(SessionClockStore(marks, PlainKey)) { now }

    private fun TestScope.repository() =
        DeviceSessionRepository(tokens, clock, database, { SignInResult.SignedIn }, {
            closed += it
            keycloak.await()
        }, backgroundScope)

    @After
    fun clean() {
        open?.close()
        context.deleteDatabase(NAME)
        marks.delete()
    }

    private fun pass(hours: Long) {
        now = now.copy(wall = now.wall + Duration.ofHours(hours))
    }

    private suspend fun save() = database.use { it().replace(ProfileEntity("ana", "1", "Ana Torres", 1), emptyList()) }

    private suspend fun rows() = database.use { it().observe("ana") }.first().size

    @Test
    fun `H1_E14 al cerrar sesión no queda nada en el equipo y se cierra en Keycloak`() =
        runTest {
            save()
            val session = tokens.read()
            repository().signOut()
            assertNull(tokens.read())
            assertFalse(marks.exists())
            assertFalse(context.getDatabasePath(NAME).exists())
            runCurrent()
            assertEquals(listOf(session), closed)
        }

    @Test
    fun `H1_E15 no espera a Keycloak para borrar`() =
        runTest {
            save()
            keycloak = CompletableDeferred()
            repository().signOut()
            assertNull(tokens.read())
            assertFalse(context.getDatabasePath(NAME).exists())
            keycloak.complete(Unit)
        }

    @Test
    fun `cerrar sin sesión no llama a Keycloak`() =
        runTest {
            tokens.clear()
            repository().signOut()
            runCurrent()
            assertEquals(emptyList<SessionTokens>(), closed)
        }

    @Test
    fun `H1_E17 a las 12 horas lo dice, termina la sesión y conserva los datos ocultos`() =
        runTest {
            save()
            assertEquals(SessionState.SignedIn, repository().state.first())
            pass(12)
            assertEquals(listOf(SessionState.Expired, SessionState.SignedOut), repository().state.take(2).toList())
            assertNull(tokens.read())
            assertFalse(marks.exists())
            assertEquals(1, rows())
            assertTrue(closed.isEmpty())
        }

    @Test
    fun `H1_E17 mientras se usa guarda la última hora vista`() =
        runTest {
            pass(2)
            assertFalse(repository().isOver())
            runCurrent()
            pass(-1)
            assertTrue(newClock().isOver())
        }

    @Test
    fun `H1_E17 al abrir la app también guarda la última hora vista`() =
        runTest {
            pass(2)
            repository().state.first()
            runCurrent()
            pass(-1)
            assertTrue(newClock().isOver())
        }

    @Test
    fun `una sesión sin marcas, como la de una versión anterior, pide ingresar`() =
        runTest {
            clock.end()
            assertNotNull(tokens.read())
            assertEquals(SessionState.Expired, repository().state.first())
        }

    private object PlainKey : SessionKey {
        private val key = SecretKeySpec(ByteArray(32), "AES")

        override fun get() = key

        override fun reset() = Unit
    }

    private companion object {
        const val NAME = "prueba.db"
    }
}
