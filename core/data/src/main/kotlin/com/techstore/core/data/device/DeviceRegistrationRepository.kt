package com.techstore.core.data.device

import com.techstore.core.data.isServerDown
import com.techstore.core.data.problem
import com.techstore.core.domain.device.DeviceAnswer
import com.techstore.core.domain.device.DeviceRegistration
import com.techstore.core.domain.device.DeviceRepository
import com.techstore.core.network.auth.DeviceKeyException
import com.techstore.core.network.auth.MissingDeviceKeyException
import com.techstore.core.network.generated.apis.DevicesApi
import com.techstore.core.network.generated.models.MyDevice
import com.techstore.core.security.DeviceKey
import com.techstore.core.security.EncryptedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException
import java.time.Instant
import com.techstore.core.network.generated.models.DeviceRegistration as RegistrationRequest

/** Registra el equipo en el servidor y guarda en un archivo cifrado cómo quedó (CU-08). */
internal class DeviceRegistrationRepository(
    private val api: DevicesApi,
    private val key: DeviceKey,
    private val file: EncryptedFile,
    override val model: String,
    private val now: () -> Instant,
) : DeviceRepository {
    // Una respuesta atrasada no puede guardar ni borrar encima de otra
    private val turn = Mutex()

    override suspend fun saved(): DeviceRegistration? =
        inTurn {
            try {
                file.read()?.let { json.decodeFromString<SavedDevice>(it.decodeToString()).toDomain() }
            } catch (_: SerializationException) {
                null
            }
        }

    override suspend fun register(code: String) =
        inTurn {
            val send: suspend () -> Response<MyDevice> = { api.registerDevice(RegistrationRequest(code, model)) }
            try {
                ask(send)
            } catch (_: DeviceKeyException) {
                registerWithBadKey(send)
            }
        }

    override suspend fun check() =
        inTurn {
            try {
                ask(api::getMyDevice)
            } catch (_: DeviceKeyException) {
                DeviceAnswer.Failed(code = null)
            }
        }

    private suspend fun <T> inTurn(block: suspend () -> T): T =
        turn.withLock { withContext(Dispatchers.IO) { block() } }

    private suspend fun ask(call: suspend () -> Response<MyDevice>): DeviceAnswer =
        try {
            val response = call()
            response.body()?.let { save(it.toDomain()) } ?: failure(response)
        } catch (e: DeviceKeyException) {
            throw e
        } catch (_: MissingDeviceKeyException) {
            DeviceAnswer.Unknown
        } catch (_: IOException) {
            DeviceAnswer.Unreachable
        } catch (_: SerializationException) {
            DeviceAnswer.Failed(code = null)
        }

    /** Pudo ser una falla pasajera. Si se repite, la clave se dañó: sin otra, el equipo no podría registrarse nunca. */
    private suspend fun registerWithBadKey(send: suspend () -> Response<MyDevice>): DeviceAnswer =
        try {
            ask(send)
        } catch (_: DeviceKeyException) {
            resetKey()
            try {
                ask(send)
            } catch (_: DeviceKeyException) {
                DeviceAnswer.Failed(code = null)
            }
        }

    private fun save(registration: DeviceRegistration): DeviceAnswer =
        try {
            file.write(json.encodeToString(SavedDevice(registration)).toByteArray())
            DeviceAnswer.Registered(registration)
        } catch (_: IOException) {
            // Sin espacio en el equipo. Al intentarlo otra vez, el servidor responde con el mismo registro (E8)
            DeviceAnswer.Failed(code = null)
        }

    private fun failure(response: Response<MyDevice>): DeviceAnswer {
        val problem = response.problem()
        return when (problem?.code) {
            "DEVICE_REMOVED" -> DeviceAnswer.Removed.also { forget() }
            "DEVICE_UNKNOWN" -> DeviceAnswer.Unknown
            "DEVICE_CLOCK" -> DeviceAnswer.WrongClock
            "DEVICE_CODE_INVALID" -> DeviceAnswer.InvalidCode
            "DEVICE_CODE_WAIT" -> DeviceAnswer.Wait(now().plusSeconds(response.secondsToWait()))
            else -> if (response.isServerDown) DeviceAnswer.Unreachable else DeviceAnswer.Failed(problem?.traceId)
        }
    }

    private fun Response<*>.secondsToWait() =
        (headers()["Retry-After"]?.toLongOrNull() ?: MAX_WAIT).coerceIn(1, MAX_WAIT)

    /** Con la clave vieja el servidor lo rechazaría siempre: para volver hace falta otra. */
    private fun forget() {
        file.delete()
        resetKey()
    }

    private fun resetKey() {
        try {
            key.reset()
        } catch (_: GeneralSecurityException) {
            // Android no pudo descartarla. Al registrarse otra vez, el servidor la rechaza y se intenta de nuevo
        } catch (_: ProviderException) {
            // Igual
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
        const val MAX_WAIT = 900L
    }
}
