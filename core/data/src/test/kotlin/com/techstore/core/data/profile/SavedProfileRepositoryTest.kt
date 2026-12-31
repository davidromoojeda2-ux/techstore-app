package com.techstore.core.data.profile

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.data.FakeTokens
import com.techstore.core.database.LocalDatabase
import com.techstore.core.database.TechstoreDatabase
import com.techstore.core.domain.session.AssignedProfile
import com.techstore.core.domain.session.Branch
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SavedProfile
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.apis.MyAccountApi
import com.techstore.core.network.generated.infrastructure.ApiClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class SavedProfileRepositoryTest {
    private val server = MockWebServer()
    private val tokens = FakeTokens("ana")
    private val database =
        Room
            .inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                TechstoreDatabase::class.java,
            ).build()
    private var now = MORNING
    private var response = MockResponse(503)
    private var account = MockResponse(503)
    private var beforeAnswer: () -> Unit = {}

    @Before
    fun start() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest) =
                    if (request.url.encodedPath == "/mobile/me/account") account else response.also { beforeAnswer() }
            }
        server.start()
    }

    @After
    fun stop() {
        server.close()
        database.close()
    }

    private fun repository(open: () -> TechstoreDatabase = { database }): SavedProfileRepository {
        val api = ApiClient(server.url("/").toString(), OkHttpClient.Builder())
        val profiles = ProfileServer(api.createService(MeApi::class.java), api.createService(MyAccountApi::class.java))
        return SavedProfileRepository(profiles, tokens, LocalDatabase({ open() }, {})) { now }
    }

    private fun answer(
        name: String,
        vararg branches: String,
    ) {
        val list = branches.withIndex().joinToString { (i, branch) -> """{"id":"$ID${i + 1}","name":"$branch"}""" }
        val body = """{"userId":"${ID}9","displayName":"$name","branches":[$list]}"""
        response = MockResponse(200, headersOf("Content-Type", "application/json"), body)
    }

    @Test
    fun `H1_E10 sin conexión siguen los últimos datos con su hora`() =
        runTest {
            answer("Ana Torres", "Miraflores", "San Isidro")
            assertEquals(RefreshResult.Updated, repository().refresh())

            server.close()
            now = MORNING.plusSeconds(3_600)
            // Otra instancia, como al volver a abrir la app
            val reopened = repository()
            assertEquals(RefreshResult.Unreachable, reopened.refresh())
            val branches = listOf(Branch("${ID}1", "Miraflores"), Branch("${ID}2", "San Isidro"))
            assertEquals(SavedProfile(MyProfile("Ana Torres", branches), MORNING), reopened.saved.first())
        }

    private fun access(profiles: String) {
        val body = """{"displayName":"Diego Ramos","profiles":$profiles}"""
        account = MockResponse(200, headersOf("Content-Type", "application/json"), body)
    }

    private suspend fun savedProfiles() =
        repository()
            .saved
            .first()
            ?.profile
            ?.profiles

    @Test
    fun `CU08_E42 sin internet ve los mismos perfiles, y si no llegan quedan los guardados`() =
        runTest {
            answer("Diego Ramos", "Centro")
            repository().refresh()
            assertNull("Todavía no llegaron", savedProfiles())

            access("""[{"name":"Cajero","allBranches":false,"branches":["Centro"]}]""")
            repository().refresh()
            val cashier = listOf(AssignedProfile("Cajero", allBranches = false, branches = listOf("Centro")))
            assertEquals(cashier, savedProfiles())

            account = MockResponse(500)
            repository().refresh()
            assertEquals(cashier, savedProfiles())

            access("[]")
            repository().refresh()
            assertEquals("Ya no tiene ninguno", emptyList<AssignedProfile>(), savedProfiles())
        }

    @Test
    fun `R29 los perfiles se borran con los datos de la persona anterior`() =
        runTest {
            answer("Diego Ramos", "Centro")
            access("""[{"name":"Cajero","allBranches":true,"branches":[]}]""")
            repository().refresh()
            tokens.enter("luis")
            repository().saved.first()
            assertNull(database.profiles().accessOf("ana"))
        }

    @Test
    fun `con el servidor caído siguen los últimos datos`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            repository().refresh()
            response = MockResponse(503)
            assertEquals(RefreshResult.Unreachable, repository().refresh())
            assertEquals(MORNING, repository().saved.first()?.updatedAt)
        }

    @Test
    fun `H1_E11 al volver la conexión los datos y la hora cambian`() =
        runTest {
            answer("Ana Torres", "Miraflores", "San Isidro")
            repository().refresh()
            answer("Ana Torres", "Surco")
            now = MORNING.plusSeconds(60)
            assertEquals(RefreshResult.Updated, repository().refresh())
            val saved = repository().saved.first()!!
            assertEquals(listOf("Surco"), saved.profile.branches.map { it.name })
            assertEquals(now, saved.updatedAt)
        }

    @Test
    fun `quien ingresa después no ve los datos de la persona anterior`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            repository().refresh()
            tokens.enter("luis")
            assertNull(repository().saved.first())
            tokens.clear()
            assertNull(repository().saved.first())
        }

    @Test
    fun `una respuesta que llega tarde no se guarda a nombre de otra persona`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            beforeAnswer = { tokens.enter("luis") }
            assertEquals(RefreshResult.Failed(null), repository().refresh())
            assertNull(repository().saved.first())
            tokens.enter("ana")
            assertNull(repository().saved.first())
        }

    @Test
    fun `los datos de la persona anterior se borran antes de mostrar nada`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            repository().refresh()
            tokens.enter("luis")
            assertNull(repository().saved.first())
            tokens.enter("ana")
            assertNull(repository().saved.first())
        }

    @Test
    fun `borrar la base con Inicio abierto no cierra la app`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            repository().refresh()
            val shown = CompletableDeferred<Unit>()
            val home = backgroundScope.launch { repository().saved.collect { if (it != null) shown.complete(Unit) } }
            shown.await()
            tokens.clear()
            withContext(Dispatchers.IO) {
                database.close()
                delay(300)
            }
            assertFalse(home.isCancelled)
        }

    @Test
    fun `una respuesta que llega después de cerrar sesión no se guarda`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            beforeAnswer = tokens::clear
            var opened = 0
            assertEquals(RefreshResult.Failed(null), repository { database.also { opened++ } }.refresh())
            assertEquals("No crea otra base vacía", 0, opened)
            tokens.enter("ana")
            assertNull(repository().saved.first())
        }

    @Test
    fun `si la base no se puede abrir, lo dice sin cerrar la app`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            val broken = repository { throw IOException("sin espacio") }
            assertNull(broken.saved.first())
            assertEquals(RefreshResult.Failed(null), broken.refresh())
        }

    @Test
    fun `si la base falla al abrir y después se arregla, los datos aparecen solos`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            repository().refresh()
            var attempts = 0
            val recovering = repository { if (attempts++ == 0) throw IOException("sin espacio") else database }
            assertEquals(
                "Ana Torres",
                recovering.saved
                    .filterNotNull()
                    .first()
                    .profile.displayName,
            )
        }

    private companion object {
        const val ID = "01940000-0000-7000-8000-00000000010"
        val MORNING: Instant = Instant.parse("2027-01-20T15:16:00Z")
    }
}
