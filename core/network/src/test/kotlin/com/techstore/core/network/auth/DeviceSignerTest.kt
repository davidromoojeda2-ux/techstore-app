package com.techstore.core.network.auth

import com.techstore.core.network.NetworkModule
import com.techstore.core.network.ServerAddresses
import com.techstore.core.network.generated.models.DeviceRegistration
import com.techstore.core.security.DeviceKey
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.ByteString
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.File
import java.io.IOException
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.ProviderException
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.time.Instant

/** Formato de `contracts/device-signature.md`, en la base. */
class DeviceSignerTest {
    private val server = MockWebServer()
    private val key = MemoryDeviceKey()

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private val api by lazy {
        val address = server.url("/").toString()
        NetworkModule.devicesApi(ServerAddresses(address, address), OkHttpClient(), key)
    }

    private fun client(key: DeviceKey = this.key) =
        OkHttpClient.Builder().addNetworkInterceptor(DeviceSigner(key) { NOW }).build()

    @Test
    fun `el texto que se firma es el del ejemplo del contrato`() {
        example().forEach { example ->
            val signed = signedText(request(example.request), example.keyId, example.timestamp, example.nonce)
            assertEquals(example.signedText, signed, example.name)
            val public = publicKey(example.publicKey)
            assertEquals(example.keyId, public.fingerprint())
            assertTrue(verifies(public, signed, example.signature))
        }
    }

    @Test
    fun `CU08_E3 al registrarse manda su clave y firma lo que de verdad sale`() =
        runTest {
            server.enqueue(MockResponse(201, headersOf("Content-Type", "application/json"), DEVICE))
            val answer = api.registerDevice(DeviceRegistration("K7M492QX", "Motorola Moto G84"))
            assertEquals(listOf("mate", "esbelto", "quinoa"), answer.body()!!.words)

            val sent = server.takeRequest()
            assertEquals("/mobile/devices", sent.target)
            // El charset lo agrega la librería después de armar la solicitud
            assertTrue(sent.headers["Content-Type"]!!.contains("charset", ignoreCase = true))
            assertEquals(base64(key.getOrCreate().public.encoded), sent.headers["X-Device-Key"])
            assertNull(sent.headers["Authorization"])
            assertSigned(sent)
        }

    @Test
    fun `CU08_E4 al comprobar cómo está no repite la clave`() =
        runTest {
            server.enqueue(MockResponse(200, headersOf("Content-Type", "application/json"), DEVICE))
            api.getMyDevice()
            val sent = server.takeRequest()
            assertEquals("/mobile/devices/current", sent.target)
            assertNull(sent.headers["X-Device-Key"])
            assertSigned(sent)
        }

    @Test
    fun `firma los parámetros, el token y las cabeceras que cambian lo que se pide`() {
        server.enqueue(MockResponse(200))
        val request =
            Request
                .Builder()
                .url(server.url("/mobile/ventas?texto=a%20b&n=1"))
                .header("Authorization", "Bearer acceso")
                .header("Idempotency-Key", "0194")
                .header("If-Match", "\"3\"")
                .put("ñ".toRequestBody())
                .build()
        client().newCall(request).execute().close()
        val sent = server.takeRequest()
        assertSigned(sent)
        val lines = textOf(sent).lines()
        assertEquals("/mobile/ventas?texto=a%20b&n=1", lines[3])
        assertEquals("Bearer acceso".toByteArray().toByteString().sha256().hex(), lines[7])
        assertEquals(listOf("0194", "\"3\"", "-"), lines.takeLast(3))
    }

    @Test
    fun `cada envío lleva la hora y un número distinto`() {
        repeat(2) { server.enqueue(MockResponse(200)) }
        val client = client()
        val (first, second) =
            List(2) {
                client.newCall(Request.Builder().url(server.url("/mobile/devices/current")).build()).execute().close()
                parts(server.takeRequest())
            }
        assertEquals("1", first["v"])
        assertEquals("1803222000", first["t"])
        assertEquals(22, first.getValue("n").length)
        assertNotEquals(first["n"], second["n"])
    }

    @ParameterizedTest
    @ValueSource(ints = [301, 302, 307, 308])
    fun `una redirección no se sigue ni se firma para otro servidor`(status: Int) =
        runTest {
            MockWebServer().use { other ->
                other.start()
                val elsewhere = headersOf("Location", other.url("/mobile/devices/current").toString())
                repeat(2) { server.enqueue(MockResponse(status, elsewhere)) }
                assertEquals(status, api.registerDevice(DeviceRegistration("K7M492QX", "Motorola Moto G84")).code())
                assertEquals(status, api.getMyDevice().code())
                assertEquals(0, other.requestCount)
            }
        }

    @Test
    fun `sin clave no pregunta ni crea una, y al registrarse la crea`() =
        runTest {
            key.pair = null
            assertThrows(MissingDeviceKeyException::class.java) { runBlocking { api.getMyDevice() } }
            assertNull(key.pair)
            assertEquals(0, server.requestCount)

            server.enqueue(MockResponse(201, headersOf("Content-Type", "application/json"), DEVICE))
            api.registerDevice(DeviceRegistration("K7M492QX", "Motorola Moto G84"))
            assertSigned(server.takeRequest())
        }

    @Test
    fun `CU08_E8 si se corta, el segundo envío lleva la misma clave`() =
        runTest {
            server.enqueue(MockResponse.Builder().onRequestBody(SocketEffect.CloseSocket()).build())
            server.enqueue(MockResponse(200, headersOf("Content-Type", "application/json"), DEVICE))
            val device = DeviceRegistration("K7M492QX", "Motorola Moto G84")
            assertThrows(IOException::class.java) { runBlocking { api.registerDevice(device) } }
            api.registerDevice(device)
            val (first, second) = List(2) { parts(server.takeRequest()) }
            assertEquals(first["k"], second["k"])
            assertNotEquals(first["n"], second["n"])
        }

    @Test
    fun `si Android no puede usar la clave, lo dice sin cerrar la app`() {
        val broken =
            object : DeviceKey {
                override fun get(): KeyPair = throw ProviderException("clave dañada")

                override fun getOrCreate() = get()

                override fun reset() = Unit
            }
        val call = client(broken).newCall(Request.Builder().url(server.url("/mobile/devices/current")).build())
        assertThrows(DeviceKeyException::class.java) { call.execute() }
        assertEquals(0, server.requestCount)
    }

    /** Lo que hace el servidor: arma el texto con lo que recibió y comprueba la firma. */
    private fun assertSigned(sent: RecordedRequest) {
        val parts = parts(sent)
        assertEquals(key.getOrCreate().public.fingerprint(), parts["k"])
        assertTrue(verifies(key.getOrCreate().public, textOf(sent), parts.getValue("s")))
    }

    private fun parts(sent: RecordedRequest) =
        sent.headers["X-Device-Signature"]!!.split(";").associate { it.substringBefore("=") to it.substringAfter("=") }

    private fun textOf(sent: RecordedRequest): String {
        val parts = parts(sent)
        return listOf(
            "TECHSTORE-EQUIPO-1",
            parts["k"],
            sent.method,
            sent.target,
            parts["t"],
            parts["n"],
            (sent.body ?: ByteString.EMPTY).sha256().hex(),
            sent.headers["Authorization"]?.let {
                it
                    .toByteArray()
                    .toByteString()
                    .sha256()
                    .hex()
            } ?: "-",
            sent.headers["Idempotency-Key"] ?: "-",
            sent.headers["If-Match"] ?: "-",
            sent.headers["Content-Type"] ?: "-",
        ).joinToString("\n")
    }

    private fun request(example: ExampleRequest): Request =
        Request
            .Builder()
            .url("https://erp.ejemplo${example.target}")
            .apply {
                example.authorization?.let { header("Authorization", it) }
                example.idempotencyKey?.let { header("Idempotency-Key", it) }
                example.ifMatch?.let { header("If-Match", it) }
                example.contentType?.let { header("Content-Type", it) }
            }.method(example.method, example.body?.toRequestBody())
            .build()

    private fun example() =
        json
            .decodeFromString<List<Example>>(File("../../contrato/device-signature.json").readText())

    private fun publicKey(encoded: String): PublicKey =
        KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(encoded.decodeBase64()!!.toByteArray()))

    private fun PublicKey.fingerprint() = base64(encoded.toByteString().sha256().toByteArray())

    private fun base64(content: ByteArray) = content.toByteString().base64Url().trimEnd('=')

    private fun verifies(
        public: PublicKey,
        text: String,
        signature: String,
    ) = Signature.getInstance("SHA256withECDSA").run {
        initVerify(public)
        update(text.toByteArray())
        verify(signature.decodeBase64()!!.toByteArray())
    }

    private class MemoryDeviceKey : DeviceKey {
        var pair: KeyPair? = newPair()

        override fun get() = pair

        override fun getOrCreate() = pair ?: newPair().also { pair = it }

        override fun reset() = Unit

        private fun newPair() =
            KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
    }

    @Serializable
    private data class Example(
        val name: String,
        val publicKey: String,
        val keyId: String,
        val request: ExampleRequest,
        val timestamp: String,
        val nonce: String,
        val signedText: String,
        val signature: String,
    )

    @Serializable
    private data class ExampleRequest(
        val method: String,
        val target: String,
        val body: String?,
        val authorization: String?,
        val idempotencyKey: String?,
        val ifMatch: String?,
        val contentType: String?,
    )

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
        val NOW: Instant = Instant.ofEpochSecond(1_803_222_000)
        const val DEVICE = """
            {
              "id": "01940000-0000-7000-8000-000000000901",
              "name": "Caja 3",
              "branchName": "Centro",
              "use": "CAJA",
              "status": "PENDING",
              "words": ["mate", "esbelto", "quinoa"]
            }
        """
    }
}
