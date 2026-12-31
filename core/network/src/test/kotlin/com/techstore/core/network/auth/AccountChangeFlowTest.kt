package com.techstore.core.network.auth

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.security.SessionTokens
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationException.GeneralErrors
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountChangeFlowTest {
    private val server = MockWebServer()
    private val keycloak = FakeKeycloak(server)
    private val before = SessionTokens(accessOf("ana", "sesion-1"), "anterior", 0, "https://ejemplo")
    private val store = MemoryTokenStore(before)
    private var online = true

    private val flow by lazy {
        val identity = IdentityService(ApplicationProvider.getApplicationContext(), keycloak.issuer, OkHttpClient())
        AccountChangeFlow(identity, store) { online }
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    private fun accessOf(
        sub: String,
        session: String,
    ) = jwt("""{"sub":"$sub","sid":"$session"}""")

    /** Lo que trae la app al volver del navegador. */
    private suspend fun returned(vararg extra: Pair<String, String>): Intent {
        keycloak.configuration()
        val asked = (flow.begin() as SignInStep.Authorize).request
        val request =
            AuthorizationRequest
                .Builder(asked.configuration, asked.clientId, asked.responseType, asked.redirectUri)
                .setNonce("nonce")
                .build()
        return AuthorizationResponse
            .Builder(request)
            .setAuthorizationCode("codigo")
            .setAdditionalParameters(mapOf(*extra))
            .build()
            .toIntent()
    }

    private fun finish(data: Intent?) = onAnotherThread { flow.afterAuthorizing(data) }

    @Test
    fun `CU08_E42 pide cambiar la contraseña sin cerrar la sesión del navegador`() =
        runTest {
            keycloak.configuration()
            val url = (flow.begin() as SignInStep.Authorize).request.toUri()

            assertEquals("/realms/techstore/auth", url.path)
            assertEquals("techstore-app-account", url.getQueryParameter("client_id"))
            assertEquals("UPDATE_PASSWORD", url.getQueryParameter("kc_action"))
            assertEquals("S256", url.getQueryParameter("code_challenge_method"))
            assertEquals("com.techstore.app:/oauth2redirect", url.getQueryParameter("redirect_uri"))
            assertNull("Así la sesión sigue siendo la misma", url.getQueryParameter("prompt"))
        }

    @Test
    fun `CU08_E35 al volver se queda con los tokens nuevos, también si son de otra sesión suya`() =
        runTest {
            for (session in listOf("sesion-1", "sesion-2")) {
                val data = returned("kc_action_status" to "success")
                val access = accessOf("ana", session)
                keycloak.tokens(keycloak.idToken("techstore-app-account"), access)

                assertEquals(SignInResult.SignedIn, finish(data))

                assertEquals(access, store.read()?.accessToken)
                assertEquals("Solo este cliente puede renovarlos", "techstore-app-account", store.read()?.clientId)
            }
        }

    @Test
    fun `CU08_E39 cancelar o cerrar la página deja la sesión como estaba`() =
        runTest {
            assertEquals(SignInResult.Cancelled, finish(returned("kc_action_status" to "cancelled")))
            val closed = AuthorizationException.fromTemplate(GeneralErrors.USER_CANCELED_AUTH_FLOW, null).toIntent()
            assertEquals(SignInResult.Cancelled, finish(closed))
            assertEquals(SignInResult.Cancelled, finish(null))
            assertEquals(before, store.read())
        }

    @Test
    fun `R17 si en el navegador estaba otra persona, descarta sus tokens`() =
        runTest {
            val data = returned()
            keycloak.tokens(keycloak.idToken("techstore-app-account"), accessOf("luis", "sesion-9"))
            assertEquals(SignInResult.OtherPerson, finish(data))
            assertEquals(before, store.read())
        }

    @Test
    fun `R17 unos tokens sin dueño no reemplazan los de nadie`() =
        runTest {
            val unreadable = before.copy(accessToken = "ilegible")
            store.save(unreadable)
            val data = returned()
            keycloak.tokens(keycloak.idToken("techstore-app-account"), "tampoco")
            assertEquals(SignInResult.OtherPerson, finish(data))
            assertEquals(unreadable, store.read())
        }

    @Test
    fun `si la app renovó su sesión mientras tanto, igual se queda con los nuevos`() =
        runTest {
            val data = returned()
            val access = accessOf("ana", "sesion-1")
            keycloak.tokens(keycloak.idToken("techstore-app-account"), access)
            store.beforeReplace = {
                store.beforeReplace = {}
                store.save(before.copy(refreshToken = "renovado"))
            }
            assertEquals(SignInResult.SignedIn, finish(data))
            assertEquals(access, store.read()?.accessToken)
        }

    @Test
    fun `si la sesión de la app terminó mientras tanto, no abre otra`() =
        runTest {
            val data = returned()
            keycloak.tokens(keycloak.idToken("techstore-app-account"), accessOf("ana", "sesion-1"))
            store.clear()
            assertEquals(SignInResult.Cancelled, finish(data))
            assertNull(store.read())
        }

    @Test
    fun `si volvió pero los tokens no llegan, conserva los suyos y hay que preguntar al servidor`() =
        runTest {
            val data = returned()
            server.enqueue(MockResponse(400, body = """{"error":"invalid_grant"}"""))
            assertEquals(SignInResult.SignedIn, finish(data))
            assertEquals(before, store.read())
        }

    @Test
    fun `si no se puede abrir, dice por qué y no toca la sesión`() =
        runTest {
            assertEquals(SignInResult.Failed, finish(Intent()))
            server.enqueue(MockResponse(503))
            assertEquals(SignInStep.Finish(SignInResult.Unavailable), flow.begin())
            online = false
            server.close()
            assertEquals(SignInStep.Finish(SignInResult.NoConnection), flow.begin())
            assertEquals(before, store.read())
        }
}
