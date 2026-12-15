package com.techstore.core.network

import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.infrastructure.ApiClient
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

/** El cliente generado pide `/mobile/me` y entiende el ejemplo de Ana del contrato. */
class MobileApiClientTest {
    @Test
    fun `lee el nombre y las sucursales de Ana`() =
        runTest {
            MockWebServer().use { server ->
                server.enqueue(MockResponse(200, headersOf("Content-Type", "application/json"), ANA))
                server.start()

                val api = ApiClient(baseUrl = server.url("/").toString()).createService(MeApi::class.java)
                val profile = api.getMyMobileProfile().body()!!

                assertEquals("/mobile/me", server.takeRequest().url.encodedPath)
                assertEquals(UUID.fromString("01940000-0000-7000-8000-000000000001"), profile.userId)
                assertEquals("Ana Torres", profile.displayName)
                assertEquals(listOf("Miraflores", "San Isidro"), profile.branches.map { it.name })
            }
        }

    private companion object {
        const val ANA = """
            {
              "userId": "01940000-0000-7000-8000-000000000001",
              "displayName": "Ana Torres",
              "branches": [
                { "id": "01940000-0000-7000-8000-000000000101", "name": "Miraflores" },
                { "id": "01940000-0000-7000-8000-000000000102", "name": "San Isidro" }
              ]
            }
        """
    }
}
