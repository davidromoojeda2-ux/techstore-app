package com.techstore.core.network.auth

import com.techstore.core.security.SessionTokens
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class RemoteSignOutTest {
    private val server = MockWebServer()
    private val signOut = RemoteSignOut(OkHttpClient())

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun tokens(idToken: String? = "identidad") =
        SessionTokens("acceso", "renovacion", 0, "https://ejemplo", idToken, server.url("/logout").toString())

    @Test
    fun `H1_E14 dice al servicio de ingreso qué sesión cerrar`() =
        runTest {
            server.enqueue(MockResponse(200))
            signOut(tokens())
            val request = server.takeRequest()
            assertEquals("POST /logout", "${request.method} ${request.url.encodedPath}")
            assertEquals("client_id=techstore-app&id_token_hint=identidad", request.body?.utf8())
        }

    @Test
    fun `tras cambiar la contraseña la cierra el cliente que pidió esos tokens`() =
        runTest {
            server.enqueue(MockResponse(200))
            signOut(tokens().copy(clientId = "techstore-app-account"))
            assertEquals(
                "client_id=techstore-app-account&id_token_hint=identidad",
                server.takeRequest().body?.utf8(),
            )
        }

    @Test
    fun `H1_E15 sin conexión no falla`() =
        runTest {
            val gone = tokens()
            server.close()
            signOut(gone)
        }

    @Test
    fun `una sesión guardada antes de tener ese dato no llama a nadie`() =
        runTest {
            signOut(tokens(idToken = null))
            assertEquals(0, server.requestCount)
        }
}
