package com.techstore.core.network.auth

import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.domain.session.DeviceTime
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.security.SessionClock
import com.techstore.core.security.SessionClockStore
import com.techstore.core.security.SessionKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationException.AuthorizationRequestErrors
import net.openid.appauth.AuthorizationException.GeneralErrors
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.EndSessionResponse
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.crypto.spec.SecretKeySpec

@RunWith(AndroidJUnit4::class)
class SignInFlowTest {
    private val server = MockWebServer()
    private val store = MemoryTokenStore()
    private var online = true
    private val marks = File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "marcas")
    private val clock =
        SessionClock(SessionClockStore(marks, PlainKey)) { DeviceTime(Instant.EPOCH, Duration.ZERO, 1) }

    private val flow by lazy {
        val issuer = server.url("/realms/techstore").toString()
        val identity = IdentityService(ApplicationProvider.getApplicationContext(), issuer, OkHttpClient())
        SignInFlow(identity, store, clock) { online }
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() {
        server.close()
        clock.end()
    }

    private fun configuration() {
        val base = server.url("/realms/techstore").toString()
        server.enqueue(
            MockResponse(
                body =
                    """{"issuer":"$base","authorization_endpoint":"$base/auth","token_endpoint":"$base/token",
                    "end_session_endpoint":"$base/logout","jwks_uri":"$base/certs","response_types_supported":["code"],
                    "subject_types_supported":["public"],"id_token_signing_alg_values_supported":["RS256"]}""",
            ),
        )
    }

    private fun intentOf(error: AuthorizationException) = AuthorizationException.fromTemplate(error, null).toIntent()

    @Test
    fun `H1_E7 primero cierra la sesión anterior del navegador`() =
        runTest {
            configuration()
            val url = (flow.begin() as SignInStep.ClosePrevious).request.toUri()

            assertEquals("/realms/techstore/.well-known/openid-configuration", server.takeRequest().url.encodedPath)
            assertEquals("/realms/techstore/logout", url.path)
            assertEquals("techstore-app", url.getQueryParameter("client_id"))
            assertEquals(REDIRECT, url.getQueryParameter("post_logout_redirect_uri"))
            assertNull(url.getQueryParameter("id_token_hint"))
        }

    @Test
    fun `H1_E7 después pide siempre la contraseña, con PKCE`() =
        runTest {
            configuration()
            val closing = (flow.begin() as SignInStep.ClosePrevious).request
            val closed =
                EndSessionResponse
                    .Builder(closing)
                    .setState(closing.state)
                    .build()
                    .toIntent()

            val url = (flow.afterClosing(closed) as SignInStep.Authorize).request.toUri()

            assertEquals("/realms/techstore/auth", url.path)
            assertEquals("login", url.getQueryParameter("prompt"))
            assertEquals("S256", url.getQueryParameter("code_challenge_method"))
            assertEquals("openid", url.getQueryParameter("scope"))
            assertEquals(REDIRECT, url.getQueryParameter("redirect_uri"))
        }

    @Test
    fun `H1_E8 cerrar la página en cualquiera de los dos pasos es cancelar`() =
        runTest {
            val closed = intentOf(GeneralErrors.USER_CANCELED_AUTH_FLOW)
            assertEquals(SignInStep.Finish(SignInResult.Cancelled), flow.afterClosing(closed))
            assertEquals(SignInResult.Cancelled, flow.afterAuthorizing(closed))
            assertEquals(SignInResult.Cancelled, flow.afterAuthorizing(null))
        }

    @Test
    fun `H1_E12 sin conexión lo dice y no abre el navegador`() =
        runTest {
            server.close()
            online = false
            assertEquals(SignInStep.Finish(SignInResult.NoConnection), flow.begin())
        }

    @Test
    fun `con conexión pero sin servicio de ingreso dice que no está disponible`() =
        runTest {
            server.enqueue(MockResponse(503))
            server.enqueue(MockResponse(body = "<html>"))
            repeat(2) { assertEquals(SignInStep.Finish(SignInResult.Unavailable), flow.begin()) }
        }

    @Test
    fun `un rechazo del servicio de ingreso no guarda sesión`() =
        runTest {
            val denied = intentOf(AuthorizationRequestErrors.ACCESS_DENIED)
            assertEquals(SignInResult.Failed, flow.afterAuthorizing(denied))
            assertEquals(SignInResult.Failed, flow.afterAuthorizing(Intent()))
            assertNull(store.read())
        }

    /** AppAuth entrega su respuesta en el hilo principal, que aquí es el de la prueba. */
    private fun finish(data: Intent): SignInResult {
        val result = CoroutineScope(Dispatchers.IO).async { flow.afterAuthorizing(data) }
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (!result.isCompleted && System.nanoTime() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
        return runBlocking { withTimeout(1) { result.await() } }
    }

    private suspend fun authorized(): Intent {
        configuration()
        val closing = (flow.begin() as SignInStep.ClosePrevious).request
        val request =
            AuthorizationRequest
                .Builder(closing.configuration, CLIENT_ID, "code", REDIRECT.toUri())
                .setNonce("nonce")
                .build()
        return AuthorizationResponse
            .Builder(request)
            .setAuthorizationCode("codigo")
            .build()
            .toIntent()
    }

    private fun tokensFor(audience: String): String {
        val now = System.currentTimeMillis() / 1_000
        val issuer = server.url("/realms/techstore")
        val claims =
            """{"iss":"$issuer","sub":"ana","aud":"$audience","iat":$now,"exp":${now + 300},"nonce":"nonce"}"""
        return listOf("""{"alg":"RS256"}""", claims, "firma")
            .joinToString(".") { Base64.getUrlEncoder().withoutPadding().encodeToString(it.toByteArray()) }
    }

    private fun answer(idToken: String) =
        server.enqueue(
            MockResponse(
                body =
                    """{"access_token":"acceso","refresh_token":"renovacion","token_type":"Bearer",
                    "expires_in":300,"id_token":"$idToken"}""",
            ),
        )

    @Test
    fun `H1_E17 al ingresar empiezan las 12 horas y queda lo necesario para cerrar la sesión`() =
        runTest {
            val data = authorized()
            val idToken = tokensFor("techstore-app").also(::answer)
            assertTrue(clock.isOver())

            assertEquals(SignInResult.SignedIn, finish(data))

            assertFalse(clock.isOver())
            assertEquals(idToken, store.read()?.idToken)
            assertEquals(server.url("/realms/techstore/logout").toString(), store.read()?.endSessionEndpoint)
        }

    @Test
    fun `un ingreso que no se completa no empieza una sesión`() =
        runTest {
            val data = authorized()
            answer(tokensFor("otro"))
            assertEquals(SignInResult.Failed, finish(data))
            assertTrue(clock.isOver())
            assertNull(store.read())
        }

    private object PlainKey : SessionKey {
        private val key = SecretKeySpec(ByteArray(32), "AES")

        override fun get() = key

        override fun reset() = Unit
    }

    private companion object {
        const val REDIRECT = "com.techstore.app:/oauth2redirect"
    }
}
