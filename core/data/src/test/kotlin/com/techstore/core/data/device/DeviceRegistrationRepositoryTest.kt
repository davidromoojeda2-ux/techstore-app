package com.techstore.core.data.device

import com.techstore.core.domain.device.DeviceAnswer
import com.techstore.core.domain.device.DeviceRegistration
import com.techstore.core.domain.device.DeviceStatus
import com.techstore.core.domain.device.DeviceUse
import com.techstore.core.network.auth.DeviceKeyException
import com.techstore.core.network.auth.MissingDeviceKeyException
import com.techstore.core.network.generated.apis.DevicesApi
import com.techstore.core.network.generated.infrastructure.ApiClient
import com.techstore.core.security.DeviceKey
import com.techstore.core.security.EncryptedFile
import com.techstore.core.security.SessionKey
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import okhttp3.Headers.Companion.headersOf
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.io.File
import java.security.KeyPair
import java.security.KeyStoreException
import java.security.ProviderException
import java.time.Instant
import java.util.concurrent.TimeUnit
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class DeviceRegistrationRepositoryTest {
    @TempDir
    lateinit var folder: File

    private val server = MockWebServer()
    private val identity = FakeDeviceKey()
    private val fileKey = MemoryKey()
    private val file get() = File(folder, "equipo")

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    /** Cada llamada es como abrir la app otra vez. */
    private fun devices(http: OkHttpClient.Builder = OkHttpClient.Builder()) =
        DeviceRegistrationRepository(
            api = ApiClient(server.url("/").toString(), http).createService(DevicesApi::class.java),
            key = identity,
            file = EncryptedFile(file, fileKey),
            model = "Motorola moto g84",
            now = { NOW },
        )

    private fun answers(
        status: Int,
        body: String,
        vararg headers: String,
    ) = server.enqueue(MockResponse(status, headersOf("Content-Type", "application/json", *headers), body))

    private fun fails(
        status: Int,
        code: String,
        vararg headers: String,
    ) = answers(
        status,
        """{"type":"about:blank","title":"x","status":$status,"code":"$code","traceId":"4bf92f35"}""",
        *headers,
    )

    @Test
    fun `CU08_E3 con un código bueno queda por aprobar, con sus tres palabras`() =
        runTest {
            answers(201, PENDING)
            assertEquals(DeviceAnswer.Registered(CAJA_3), devices().register("K7M492QX"))
            assertEquals("""{"code":"K7M492QX","model":"Motorola moto g84"}""", server.takeRequest().body!!.utf8())
            assertEquals(CAJA_3, devices().saved())
        }

    @Test
    fun `CU08_E4 al comprobar que lo aprobaron, queda guardado`() =
        runTest {
            answers(201, PENDING)
            answers(200, ACTIVE)
            devices().register("K7M492QX")
            assertEquals(DeviceAnswer.Registered(APPROVED), devices().check())
            assertEquals(APPROVED, devices().saved())
        }

    @Test
    fun `CU08_E5 si lo rechazan, borra el registro y la clave`() =
        runTest {
            answers(201, PENDING)
            fails(401, "DEVICE_REMOVED")
            devices().register("K7M492QX")
            assertEquals(DeviceAnswer.Removed, devices().check())
            assertNull(devices().saved())
            assertFalse(file.exists())
            assertEquals(1, identity.resets)
        }

    @Test
    fun `CU08_E5 aunque Android no pueda borrar la clave, el registro no queda`() =
        runTest {
            answers(201, PENDING)
            fails(401, "DEVICE_REMOVED")
            devices().register("K7M492QX")
            identity.stuck = true
            assertEquals(DeviceAnswer.Removed, devices().check())
            assertNull(devices().saved())
        }

    @Test
    fun `CU08_E6 un código que no sirve no registra nada`() =
        runTest {
            fails(409, "DEVICE_CODE_INVALID")
            assertEquals(DeviceAnswer.InvalidCode, devices().register("K7M492QX"))
            assertNull(devices().saved())
        }

    @ParameterizedTest
    @CsvSource("660, 660", "9999, 900", "0, 1", "pronto, 900")
    fun `CU08_E7 espera lo que dice el servidor, hasta 15 minutos`(
        header: String,
        seconds: Long,
    ) = runTest {
        fails(429, "DEVICE_CODE_WAIT", "Retry-After", header)
        assertEquals(DeviceAnswer.Wait(NOW.plusSeconds(seconds)), devices().register("K7M492QX"))
    }

    @Test
    fun `CU08_E8 si se corta antes de la respuesta, lo envía otra vez sin cambiar de clave`() =
        runTest {
            server.enqueue(MockResponse.Builder().onRequestBody(SocketEffect.CloseSocket()).build())
            answers(200, PENDING)
            val http = OkHttpClient.Builder().retryOnConnectionFailure(false)
            assertEquals(DeviceAnswer.Unreachable, devices(http).register("K7M492QX"))
            assertNull(devices().saved())
            assertEquals(DeviceAnswer.Registered(CAJA_3), devices().register("K7M492QX"))
            assertEquals(0, identity.resets)
        }

    @ParameterizedTest
    @ValueSource(strings = ["DEVICE_UNKNOWN", "DEVICE_UNVERIFIED", "DEVICE_CLOCK", "UNAUTHENTICATED"])
    fun `solo un rechazo borra el registro`(code: String) =
        runTest {
            answers(201, PENDING)
            fails(401, code)
            devices().register("K7M492QX")
            devices().check()
            assertEquals(CAJA_3, devices().saved())
            assertEquals(0, identity.resets)
        }

    @Test
    fun `cada falla se distingue`() =
        runTest {
            fails(401, "DEVICE_UNKNOWN")
            assertEquals(DeviceAnswer.Unknown, devices().check())
            fails(401, "DEVICE_CLOCK")
            assertEquals(DeviceAnswer.WrongClock, devices().check())
            fails(500, "INTERNAL_ERROR")
            assertEquals(DeviceAnswer.Failed("4bf92f35"), devices().check())
            answers(503, "apagado")
            assertEquals(DeviceAnswer.Unreachable, devices().check())
            answers(429, "muchas")
            assertEquals(DeviceAnswer.Failed(null), devices().register("K7M492QX"))
            answers(200, "{}")
            assertEquals(DeviceAnswer.Failed(null), devices().check())
        }

    @Test
    fun `una falla de la clave no se cuenta como falta de conexión`() =
        runTest {
            val http = OkHttpClient.Builder().addInterceptor { throw DeviceKeyException(KeyStoreException()) }
            assertEquals(DeviceAnswer.Failed(null), devices(http).check())
        }

    @Test
    fun `sin clave, el equipo todavía no está registrado`() =
        runTest {
            val http = OkHttpClient.Builder().addInterceptor { throw MissingDeviceKeyException() }
            assertEquals(DeviceAnswer.Unknown, devices(http).check())
        }

    @Test
    fun `FR_011 si Android falla una vez al abrir, el registro sigue ahí`() =
        runTest {
            answers(201, PENDING)
            devices().register("K7M492QX")
            fileKey.busy = true
            assertNull(devices().saved())
            fileKey.busy = false
            assertEquals(CAJA_3, devices().saved())
        }

    @Test
    fun `una consulta atrasada no borra el registro nuevo`() =
        runTest {
            server.enqueue(
                MockResponse
                    .Builder()
                    .code(401)
                    .addHeader("Content-Type", "application/json")
                    .body("""{"type":"about:blank","title":"x","status":401,"code":"DEVICE_REMOVED","traceId":"4b"}""")
                    .headersDelay(300, TimeUnit.MILLISECONDS)
                    .build(),
            )
            answers(201, PENDING)
            val devices = devices()
            val late = async { devices.check() }
            yield()
            assertEquals(DeviceAnswer.Registered(CAJA_3), devices.register("K7M492QX"))
            assertEquals(DeviceAnswer.Removed, late.await())
            assertEquals(CAJA_3, devices.saved())
        }

    @Test
    fun `si la clave se dañó, al registrarse usa otra y no se queda sin salida`() =
        runTest {
            answers(201, PENDING)
            val http = OkHttpClient.Builder().addInterceptor(failsUntilReset())
            assertEquals(DeviceAnswer.Registered(CAJA_3), devices(http).register("K7M492QX"))
            assertEquals(1, identity.resets)
        }

    @Test
    fun `una falla pasajera de la clave no la cambia`() =
        runTest {
            answers(201, PENDING)
            var fails = 1
            val http =
                OkHttpClient.Builder().addInterceptor {
                    if (fails-- > 0) throw DeviceKeyException(KeyStoreException())
                    it.proceed(it.request())
                }
            assertEquals(DeviceAnswer.Registered(CAJA_3), devices(http).register("K7M492QX"))
            assertEquals(0, identity.resets)
        }

    @Test
    fun `comprobar nunca cambia la clave, aunque falle`() =
        runTest {
            val http = OkHttpClient.Builder().addInterceptor(failsUntilReset())
            assertEquals(DeviceAnswer.Failed(null), devices(http).check())
            assertEquals(0, identity.resets)
        }

    private fun failsUntilReset() =
        Interceptor {
            if (identity.resets == 0) throw DeviceKeyException(KeyStoreException())
            it.proceed(it.request())
        }

    @Test
    fun `si el equipo no puede guardar el registro, no dice que quedó`() =
        runTest {
            answers(201, PENDING)
            // En el lugar del archivo hay una carpeta con algo dentro
            File(folder, "equipo/dentro").mkdirs()
            assertEquals(DeviceAnswer.Failed(null), devices().register("K7M492QX"))
        }

    @Test
    fun `nada del registro queda legible en el archivo`() =
        runTest {
            answers(201, PENDING)
            devices().register("K7M492QX")
            val text = file.readBytes().toString(Charsets.ISO_8859_1)
            listOf("Caja 3", "Centro", "quinoa").forEach { assertFalse(it in text) }
        }

    @ParameterizedTest
    @CsvSource(
        "motorola, moto g84 5G, Motorola moto g84 5G",
        "samsung, SM-A155M, Samsung SM-A155M",
        "Google, Google Pixel 9, Google Pixel 9",
        "' ', ' ', Android",
    )
    fun `el modelo se lee como lo conoce la persona`(
        manufacturer: String,
        model: String,
        expected: String,
    ) = assertEquals(expected, deviceModel(manufacturer, model))

    @Test
    fun `el modelo cumple la forma del contrato`() {
        assertEquals("Marca modelo", deviceModel("marca", "mod\u0000el\no"))
        assertEquals(80, deviceModel("marca", "m".repeat(200)).length)
    }

    private class FakeDeviceKey : DeviceKey {
        var resets = 0
        var stuck = false

        override fun get(): KeyPair = error("La firma se prueba en :core:network")

        override fun getOrCreate() = get()

        override fun reset() {
            if (stuck) throw KeyStoreException("no se pudo borrar")
            resets++
        }
    }

    private class MemoryKey : SessionKey {
        var busy = false
        private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

        override fun get(): SecretKey = if (busy) throw ProviderException("ocupado") else key

        override fun reset() = Unit
    }

    private companion object {
        val NOW: Instant = Instant.parse("2027-02-22T15:12:00Z")
        const val ID = "01940000-0000-7000-8000-000000000901"
        const val COMMON = """"id":"$ID","name":"Caja 3","branchName":"Centro","use":"CAJA""""
        const val PENDING = """{$COMMON,"status":"PENDING","words":["mate","esbelto","quinoa"]}"""
        const val ACTIVE = """{$COMMON,"status":"ACTIVE","words":null}"""
        val CAJA_3 =
            DeviceRegistration(
                id = ID,
                name = "Caja 3",
                branchName = "Centro",
                use = DeviceUse.Till,
                status = DeviceStatus.Pending,
                words = listOf("mate", "esbelto", "quinoa"),
            )
        val APPROVED = CAJA_3.copy(status = DeviceStatus.Approved, words = emptyList())
    }
}
