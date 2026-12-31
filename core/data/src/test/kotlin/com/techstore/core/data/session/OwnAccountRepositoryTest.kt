package com.techstore.core.data.session

import com.techstore.core.domain.session.PasswordChange
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.network.auth.SignedOutException
import com.techstore.core.network.generated.apis.MyAccountApi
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
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class OwnAccountRepositoryTest {
    private val server = MockWebServer()

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun repository(
        returned: SignInResult = SignInResult.SignedIn,
        http: OkHttpClient.Builder = OkHttpClient.Builder(),
    ): OwnAccountRepository {
        val api = ApiClient(server.url("/").toString(), http).createService(MyAccountApi::class.java)
        return OwnAccountRepository(api) { returned }
    }

    private suspend fun answer(
        status: Int,
        body: String,
    ): PasswordChange {
        server.enqueue(MockResponse(status, headersOf("Content-Type", "application/json"), body))
        return repository().changePassword()
    }

    @Test
    fun `CU08_E35 dice que la guardó solo si el servidor lo confirma`() =
        runTest {
            assertEquals(PasswordChange.Saved, answer(200, """{"changes":["PASSWORD_CHANGED"]}"""))
            val asked = server.takeRequest()
            assertEquals("POST /mobile/me/account-changes/settle", "${asked.method} ${asked.url.encodedPath}")
            assertEquals(PasswordChange.Cancelled, answer(200, """{"changes":[]}"""))
            assertEquals(PasswordChange.Cancelled, answer(200, """{"changes":["PHONE_CONNECTED"]}"""))
        }

    @Test
    fun `si el servidor no puede confirmarlo todavía, lo dice y se puede volver a preguntar`() =
        runTest {
            val busy = """{"type":"about:blank","title":"x","status":503,"code":"IDENTITY_PROVIDER_UNAVAILABLE"}"""
            assertEquals(PasswordChange.Unconfirmed, answer(503, busy))
            assertEquals(PasswordChange.Unconfirmed, answer(200, "<html>"))
            val changed = """{"changes":["PASSWORD_CHANGED"]}"""
            server.enqueue(MockResponse(200, headersOf("Content-Type", "application/json"), changed))
            assertEquals(PasswordChange.Saved, repository().confirm())
            server.close()
            assertEquals(PasswordChange.Unconfirmed, repository().confirm())
        }

    @Test
    fun `una sesión que ya no vale se reconoce`() =
        runTest {
            assertEquals(PasswordChange.SignedOut, answer(401, "{}"))
            val expired = OkHttpClient.Builder().addInterceptor { throw SignedOutException() }
            assertEquals(PasswordChange.SignedOut, repository(http = expired).confirm())
        }

    @ParameterizedTest
    @CsvSource(
        "Cancelled, Cancelled",
        "OtherPerson, OtherPerson",
        "NoConnection, NoConnection",
        "Unavailable, Unavailable",
        "Failed, Failed",
    )
    fun `si no terminó en el navegador, no pregunta al servidor`(
        returned: SignInResult,
        expected: PasswordChange,
    ) = runTest {
        assertEquals(expected, repository(returned).changePassword())
        assertEquals(0, server.requestCount)
    }
}
