package com.techstore.core.network.auth

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.domain.session.SignInResult
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationException.AuthorizationRequestErrors
import net.openid.appauth.AuthorizationException.GeneralErrors
import net.openid.appauth.EndSessionResponse
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SignInFlowTest {
    private val server = MockWebServer()
    private val store = MemoryTokenStore()
    private var online = true

    private val flow by lazy {
        val issuer = server.url("/realms/techstore").toString()
        val identity = IdentityService(ApplicationProvider.getApplicationContext(), issuer, OkHttpClient())
        SignInFlow(identity, store) { online }
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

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

    private companion object {
        const val REDIRECT = "com.techstore.app:/oauth2redirect"
    }
}
