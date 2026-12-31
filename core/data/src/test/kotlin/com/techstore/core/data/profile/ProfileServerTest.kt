package com.techstore.core.data.profile

import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.network.auth.SignedOutException
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.apis.MyAccountApi
import com.techstore.core.network.generated.infrastructure.ApiClient
import com.techstore.core.network.generated.models.MyProfile
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ProfileServerTest {
    private val server = MockWebServer()

    private var profile = MockResponse(503)
    private var account = MockResponse(503)

    @BeforeEach
    fun start() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest) =
                    if (request.url.encodedPath == "/mobile/me") profile else account
            }
        server.start()
    }

    @AfterEach
    fun stop() = server.close()

    private fun profiles(http: OkHttpClient.Builder = OkHttpClient.Builder()) =
        ApiClient(server.url("/").toString(), http).run {
            ProfileServer(createService(MeApi::class.java), createService(MyAccountApi::class.java))
        }

    private suspend fun answer(
        status: Int,
        body: String,
    ): Any {
        profile = MockResponse(status, headersOf("Content-Type", "application/json"), body)
        return profiles().fetch().outcome()
    }

    private fun Fetched.outcome(): Any =
        when (this) {
            is Fetched.Profile -> value
            is Fetched.Nothing -> reason
        }

    private fun problem(
        status: Int,
        code: String,
    ) = """{"type":"about:blank","title":"x","status":$status,"code":"$code","traceId":"4bf92f35"}"""

    @Test
    fun `H1_E7 lee el nombre y las sucursales`() =
        runTest {
            val ana = """{"userId":"$ID","displayName":"Ana Torres","branches":[{"id":"$ID","name":"Miraflores"}]}"""
            val profile = answer(200, ana) as MyProfile
            assertEquals("Ana Torres", profile.displayName)
            assertEquals(listOf("Miraflores"), profile.branches.map { it.name })
        }

    @Test
    fun `CU08_E42 trae a la vez sus perfiles, y si fallan Inicio no espera ni se queja`() =
        runTest {
            val json = headersOf("Content-Type", "application/json")
            profile = MockResponse(200, json, """{"userId":"$ID","displayName":"Diego","branches":[]}""")
            val access = """[{"name":"Cajero","allBranches":false,"branches":["Centro"]}]"""
            account = MockResponse(200, json, """{"displayName":"Diego","profiles":$access}""")
            val complete = profiles().fetch() as Fetched.Profile
            assertEquals(listOf("Cajero"), complete.account?.profiles?.map { it.name })

            for (broken in listOf(MockResponse(500), MockResponse(200, json, "<html>"))) {
                account = broken
                val partial = profiles().fetch() as Fetched.Profile
                assertEquals("Diego", partial.value.displayName)
                assertNull(partial.account)
            }
        }

    @Test
    fun `una cuenta sin acceso no es una falla`() =
        runTest { assertEquals(RefreshResult.NoAccess, answer(403, problem(403, "NO_ACCESS"))) }

    @Test
    fun `si el servidor no reconoce la sesión, hay que ingresar otra vez`() =
        runTest { assertEquals(RefreshResult.SignedOut, answer(401, problem(401, "UNAUTHENTICATED"))) }

    @Test
    fun `un error inesperado trae su código`() =
        runTest { assertEquals(RefreshResult.Failed("4bf92f35"), answer(500, problem(500, "INTERNAL_ERROR"))) }

    @Test
    fun `si no se entiende la respuesta, falla sin código`() =
        runTest {
            assertEquals(RefreshResult.Failed(null), answer(200, "<html>"))
            assertEquals(RefreshResult.Failed(null), answer(403, "<html>"))
        }

    @Test
    fun `si el servidor está apagado o en mantenimiento, no responde`() =
        runTest {
            assertEquals(RefreshResult.Unreachable, answer(503, "<html>"))
            server.close()
            assertEquals(RefreshResult.Unreachable, profiles().fetch().outcome())
        }

    @Test
    fun `si la sesión venció al renovarla, hay que ingresar otra vez`() =
        runTest {
            val expired = OkHttpClient.Builder().addInterceptor { throw SignedOutException() }
            assertEquals(RefreshResult.SignedOut, profiles(expired).fetch().outcome())
        }

    private companion object {
        const val ID = "01940000-0000-7000-8000-000000000101"
    }
}
