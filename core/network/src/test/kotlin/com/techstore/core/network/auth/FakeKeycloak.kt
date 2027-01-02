package com.techstore.core.network.auth

import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.robolectric.Shadows.shadowOf
import java.util.Base64
import java.util.concurrent.TimeUnit

/** Lo que responde el servicio de ingreso, en el orden en que se pide. */
internal class FakeKeycloak(
    private val server: MockWebServer,
) {
    val issuer get() = server.url("/realms/techstore").toString()

    fun configuration() =
        server.enqueue(
            MockResponse(
                body =
                    """{"issuer":"$issuer","authorization_endpoint":"$issuer/auth","token_endpoint":"$issuer/token",
                    "end_session_endpoint":"$issuer/logout","jwks_uri":"$issuer/certs","response_types_supported":["code"],
                    "subject_types_supported":["public"],"id_token_signing_alg_values_supported":["RS256"]}""",
            ),
        )

    fun idToken(audience: String): String {
        val now = System.currentTimeMillis() / 1_000
        return jwt("""{"iss":"$issuer","sub":"ana","aud":"$audience","iat":$now,"exp":${now + 300},"nonce":"nonce"}""")
    }

    fun tokens(
        idToken: String,
        access: String = "acceso",
    ) = server.enqueue(
        MockResponse(
            body =
                """{"access_token":"$access","refresh_token":"renovacion","token_type":"Bearer",
                "expires_in":300,"id_token":"$idToken"}""",
        ),
    )
}

internal fun jwt(claims: String) =
    listOf("""{"alg":"RS256"}""", claims, "firma")
        .joinToString(".") { Base64.getUrlEncoder().withoutPadding().encodeToString(it.toByteArray()) }

/** AppAuth entrega su respuesta en el hilo principal, que aquí es el de la prueba. */
internal fun <T> onAnotherThread(action: suspend () -> T): T {
    val result = CoroutineScope(Dispatchers.IO).async { action() }
    val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
    while (!result.isCompleted && System.nanoTime() < deadline) {
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(5)
    }
    return runBlocking { withTimeout(1) { result.await() } }
}
