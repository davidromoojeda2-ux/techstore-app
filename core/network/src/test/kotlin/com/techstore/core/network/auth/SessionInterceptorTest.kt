package com.techstore.core.network.auth

import com.techstore.core.security.SessionTokens
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** Un servidor que solo acepta el último token entregado, como Keycloak con renovación rotativa (R6). */
class SessionInterceptorTest {
    private val server = MockWebServer()
    private val renewals = AtomicInteger()
    private var accepted = "acceso-0"
    private var renewalStatus = 200
    private var renewalBody: String? = null
    private lateinit var store: MemoryTokenStore

    @BeforeEach
    fun start() {
        server.dispatcher = FakeServer()
        server.start()
    }

    @AfterEach
    fun stop() = server.close()

    private fun signedIn(expiresAt: Long = NOW + HOUR) {
        val tokens = SessionTokens("acceso-0", "renovacion-0", expiresAt, server.url("/token").toString())
        store = MemoryTokenStore(tokens)
    }

    private val client by lazy {
        val tokens = AccessTokens(store, OkHttpClient()) { NOW }
        OkHttpClient.Builder().addInterceptor(SessionInterceptor(tokens)).build()
    }

    private fun call() =
        client.newCall(Request.Builder().url(server.url("/mobile/me")).build()).execute().use { it.code }

    @Test
    fun `lleva el token de la sesión`() {
        signedIn()
        assertEquals(200, call())
        assertEquals("Bearer acceso-0", server.takeRequest().headers["Authorization"])
        assertEquals(0, renewals.get())
    }

    @Test
    fun `H1_E9 un token vencido se renueva sin pedir la contraseña`() {
        signedIn(expiresAt = NOW)
        assertEquals(200, call())
        val renewal = server.takeRequest().body!!.utf8()
        assertEquals("grant_type=refresh_token&client_id=techstore-app&refresh_token=renovacion-0", renewal)
        assertEquals(
            SessionTokens("acceso-1", "renovacion-1", NOW + FIVE_MINUTES, server.url("/token").toString()),
            store.read(),
        )
    }

    @Test
    fun `si el servidor rechaza el token, lo renueva y repite una sola vez`() {
        signedIn()
        accepted = "otro"
        assertEquals(200, call())
        assertEquals(1, renewals.get())
    }

    @Test
    fun `si también rechaza el token nuevo, no insiste`() {
        signedIn()
        accepted = "ninguno"
        renewalBody = tokenBody("rechazado", "renovacion-1")
        assertEquals(401, call())
        assertEquals(1, renewals.get())
    }

    @Test
    fun `varias llamadas a la vez renuevan una sola vez`() {
        signedIn(expiresAt = NOW)
        val pool = Executors.newFixedThreadPool(CALLS)
        val codes = pool.invokeAll(List(CALLS) { Callable { call() } }).map { it.get() }
        pool.shutdown()
        assertEquals(List(CALLS) { 200 }, codes)
        assertEquals(1, renewals.get())
    }

    @Test
    fun `una renovación rechazada borra la sesión`() {
        signedIn(expiresAt = NOW)
        renewalStatus = 400
        renewalBody = """{"error":"invalid_grant"}"""
        assertThrows(SignedOutException::class.java) { call() }
        assertNull(store.read())
    }

    @Test
    fun `si el servicio de ingreso no responde, conserva la sesión`() {
        signedIn(expiresAt = NOW)
        renewalStatus = 503
        val failure = assertThrows(IOException::class.java) { call() }
        assertFalse(failure is SignedOutException)
        assertEquals("renovacion-0", store.read()?.refreshToken)
    }

    @Test
    fun `CU08_E35 los tokens del cambio de contraseña los renueva su cliente`() {
        signedIn(expiresAt = NOW)
        store.save(store.read()!!.copy(clientId = "techstore-app-account"))
        assertEquals(200, call())
        val renewal = server.takeRequest().body!!.utf8()
        assertEquals("grant_type=refresh_token&client_id=techstore-app-account&refresh_token=renovacion-0", renewal)
        assertEquals("techstore-app-account", store.read()?.clientId)
    }

    @ParameterizedTest
    @ValueSource(ints = [200, 400])
    fun `CU08_E35 si cambió su contraseña mientras se renovaba, sigue con los tokens nuevos`(status: Int) {
        signedIn(expiresAt = NOW)
        renewalStatus = status
        if (status == 400) renewalBody = """{"error":"invalid_grant"}"""
        val changed = store.read()!!.copy(accessToken = "del-cambio", expiresAtMillis = NOW + HOUR)
        store.beforeReplace = {
            store.save(changed)
            accepted = changed.accessToken
        }
        assertEquals(200, call())
        assertEquals(changed, store.read())
    }

    @Test
    fun `si la sesión se borró mientras se renovaba, no la revive`() {
        signedIn(expiresAt = NOW)
        store.beforeReplace = { store.clear() }
        assertThrows(SignedOutException::class.java) { call() }
        assertNull(store.read())
    }

    @Test
    fun `sin sesión no llama al servidor`() {
        store = MemoryTokenStore()
        assertThrows(SignedOutException::class.java) { call() }
        assertEquals(0, server.requestCount)
    }

    private inner class FakeServer : Dispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse =
            if (request.url.encodedPath == "/token") {
                renew()
            } else {
                MockResponse(if (request.headers["Authorization"] == "Bearer $accepted") 200 else 401)
            }

        private fun renew(): MockResponse {
            val number = renewals.incrementAndGet()
            if (renewalBody == null) accepted = "acceso-$number"
            val body = renewalBody ?: tokenBody("acceso-$number", "renovacion-$number")
            return MockResponse(renewalStatus, body = body)
        }
    }

    private fun tokenBody(
        access: String,
        refresh: String,
    ) = """{"access_token":"$access","refresh_token":"$refresh","expires_in":300,"token_type":"Bearer"}"""

    private companion object {
        const val NOW = 1_000_000L
        const val HOUR = 3_600_000L
        const val FIVE_MINUTES = 300_000L
        const val CALLS = 5
    }
}
