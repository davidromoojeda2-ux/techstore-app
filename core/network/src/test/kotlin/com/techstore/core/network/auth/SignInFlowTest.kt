package com.techstore.core.network.auth

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.domain.session.DeviceTime
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.security.SessionClock
import com.techstore.core.security.SessionClockStore
import com.techstore.core.security.SessionKey
import kotlinx.coroutines.test.runTest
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
import java.io.File
import java.time.Duration
import java.time.Instant
import javax.crypto.spec.SecretKeySpec

@RunWith(AndroidJUnit4::class)
class SignInFlowTest {
    private val server = MockWebServer()
    private val keycloak = FakeKeycloak(server)
    private val store = MemoryTokenStore()
    private var online = true
    private val marks = File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "marcas")
    private val clock =
        SessionClock(SessionClockStore(marks, PlainKey)) { DeviceTime(Instant.EPOCH, Duration.ZERO, 1) }

    private val flow by lazy {
        val identity = IdentityService(ApplicationProvider.getApplicationContext(), keycloak.issuer, OkHttpClient())
        SignInFlow(identity, store, clock) { online }
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() {
        server.close()
        clock.end()
    }

    private fun intentOf(error: AuthorizationException) = AuthorizationException.fromTemplate(error, null).toIntent()

    @Test
    fun `H1_E7 primero cierra la sesión anterior del navegador`() =
        runTest {
            keycloak.configuration()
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
            keycloak.configuration()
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

    private fun finish(data: Intent) = onAnotherThread { flow.afterAuthorizing(data) }

    private suspend fun authorized(): Intent {
        keycloak.configuration()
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

    @Test
    fun `H1_E17 al ingresar empiezan las 12 horas y queda lo necesario para cerrar la sesión`() =
        runTest {
            val data = authorized()
            val idToken = keycloak.idToken("techstore-app").also { keycloak.tokens(it) }
            assertTrue(clock.isOver())

            assertEquals(SignInResult.SignedIn, finish(data))

            assertFalse(clock.isOver())
            assertEquals(idToken, store.read()?.idToken)
            assertEquals(server.url("/realms/techstore/logout").toString(), store.read()?.endSessionEndpoint)
            assertEquals("techstore-app", store.read()?.clientId)
        }

    @Test
    fun `un ingreso que no se completa no empieza una sesión`() =
        runTest {
            val data = authorized()
            keycloak.tokens(keycloak.idToken("otro"))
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
