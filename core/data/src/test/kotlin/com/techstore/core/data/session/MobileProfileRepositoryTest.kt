package com.techstore.core.data.session

import com.techstore.core.domain.session.Branch
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.ProfileResult
import com.techstore.core.network.auth.SignedOutException
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.infrastructure.ApiClient
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class MobileProfileRepositoryTest {
    private val server = MockWebServer()

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun repository(http: OkHttpClient.Builder = OkHttpClient.Builder()) =
        MobileProfileRepository(ApiClient(server.url("/").toString(), http).createService(MeApi::class.java))

    private suspend fun answer(
        status: Int,
        body: String,
    ): ProfileResult {
        server.enqueue(MockResponse(status, headersOf("Content-Type", "application/json"), body))
        return repository().load()
    }

    private fun problem(
        status: Int,
        code: String,
    ) = """{"type":"about:blank","title":"x","status":$status,"code":"$code","traceId":"4bf92f35"}"""

    @Test
    fun `H1_E7 lee el nombre y las sucursales`() =
        runTest {
            val ana = """{"userId":"$ID","displayName":"Ana Torres","branches":[{"id":"$ID","name":"Miraflores"}]}"""
            assertEquals(
                ProfileResult.Loaded(MyProfile("Ana Torres", listOf(Branch(ID, "Miraflores")))),
                answer(200, ana),
            )
        }

    @Test
    fun `una cuenta sin acceso no es una falla`() =
        runTest { assertEquals(ProfileResult.NoAccess, answer(403, problem(403, "NO_ACCESS"))) }

    @Test
    fun `si el servidor no reconoce la sesión, hay que ingresar otra vez`() =
        runTest { assertEquals(ProfileResult.SignedOut, answer(401, problem(401, "UNAUTHENTICATED"))) }

    @Test
    fun `un error inesperado trae su código`() =
        runTest { assertEquals(ProfileResult.Failed("4bf92f35"), answer(500, problem(500, "INTERNAL_ERROR"))) }

    @Test
    fun `si no se entiende la respuesta, falla sin código`() =
        runTest {
            assertEquals(ProfileResult.Failed(null), answer(200, "<html>"))
            assertEquals(ProfileResult.Failed(null), answer(403, "<html>"))
        }

    @Test
    fun `si el servidor está apagado o en mantenimiento, no responde`() =
        runTest {
            assertEquals(ProfileResult.Unreachable, answer(503, "<html>"))
            server.close()
            assertEquals(ProfileResult.Unreachable, repository().load())
        }

    @Test
    fun `si la sesión venció al renovarla, hay que ingresar otra vez`() =
        runTest {
            val expired = OkHttpClient.Builder().addInterceptor { throw SignedOutException() }
            assertEquals(ProfileResult.SignedOut, repository(expired).load())
        }

    private companion object {
        const val ID = "01940000-0000-7000-8000-000000000101"
    }
}
