package com.techstore.core.data.profile

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.database.TechstoreDatabase
import com.techstore.core.domain.session.Branch
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SavedProfile
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.infrastructure.ApiClient
import com.techstore.core.security.SessionTokens
import com.techstore.core.security.TokenStore
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.time.Instant
import java.util.Base64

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
    private var beforeAnswer: () -> Unit = {}

    @Before
    fun start() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest) = response.also { beforeAnswer() }
            }
        server.start()
    }

    @After
    fun stop() {
        server.close()
        database.close()
    }

    private fun repository(open: () -> TechstoreDatabase = { database }): SavedProfileRepository {
        val api = ApiClient(server.url("/").toString(), OkHttpClient.Builder()).createService(MeApi::class.java)
        return SavedProfileRepository(ProfileServer(api), tokens, { open() }) { now }
    }

    private fun answer(
        name: String,
        vararg branches: String,
    ) {
        val list = branches.withIndex().joinToString { (i, branch) -> """{"id":"$ID${i + 1}","name":"$branch"}""" }
        val body = """{"userId":"${ID}9","displayName":"$name","branches":[$list]}"""
        response = MockResponse(200, headersOf("Content-Type", "application/json"), body)
    }

    private fun refuse(
        status: Int,
        code: String,
    ) {
        val body = """{"type":"about:blank","title":"x","status":$status,"code":"$code","traceId":"4bf92f35"}"""
        response = MockResponse(status, headersOf("Content-Type", "application/json"), body)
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
    fun `quien pierde el acceso pierde también los datos guardados`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            repository().refresh()
            refuse(403, "NO_ACCESS")
            assertEquals(RefreshResult.NoAccess, repository().refresh())
            assertNull(repository().saved.first())
        }

    @Test
    fun `si la base no se puede abrir, lo dice sin cerrar la app`() =
        runTest {
            answer("Ana Torres", "Miraflores")
            val broken = repository { throw IOException("sin espacio") }
            assertNull(broken.saved.first())
            assertEquals(RefreshResult.Failed(null), broken.refresh())
            refuse(403, "NO_ACCESS")
            assertEquals(RefreshResult.NoAccess, broken.refresh())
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

    private class FakeTokens(
        sub: String,
    ) : TokenStore {
        private var current: SessionTokens? = null
        override val signedIn get() = flowOf(current != null)

        init {
            enter(sub)
        }

        fun enter(sub: String) {
            val claims = Base64.getUrlEncoder().encodeToString("""{"sub":"$sub"}""".toByteArray())
            save(SessionTokens("e30.$claims.firma", "renovacion", 0, "https://ejemplo"))
        }

        override fun read() = current

        override fun save(tokens: SessionTokens) {
            current = tokens
        }

        override fun replace(
            previous: SessionTokens,
            next: SessionTokens?,
        ) = true

        override fun clear() {
            current = null
        }
    }

    private companion object {
        const val ID = "01940000-0000-7000-8000-00000000010"
        val MORNING: Instant = Instant.parse("2027-01-20T15:16:00Z")
    }
}
