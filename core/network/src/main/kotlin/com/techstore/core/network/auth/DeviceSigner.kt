package com.techstore.core.network.auth

import com.techstore.core.security.DeviceKey
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyPair
import java.security.PrivateKey
import java.security.ProviderException
import java.security.SecureRandom
import java.security.Signature
import java.time.Instant

/** Android no pudo usar la clave del equipo. Es una falla del equipo, no de la conexión. */
class DeviceKeyException(
    cause: Exception,
) : IOException("No se pudo firmar con la clave del equipo", cause)

/** El equipo todavía no tiene clave: no está registrado. */
class MissingDeviceKeyException : IOException("Este equipo no tiene clave")

/**
 * Firma cada solicitud con la clave del equipo (`contracts/device-signature.md`, en la base).
 *
 * Va como *network interceptor*: así ve las cabeceras que de verdad salen, y cada reenvío lleva hora y número nuevos.
 */
internal class DeviceSigner(
    private val key: DeviceKey,
    private val now: () -> Instant = Instant::now,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val signed =
            try {
                sign(chain.request(), keyFor(chain.request()))
            } catch (e: GeneralSecurityException) {
                throw DeviceKeyException(e)
            } catch (e: ProviderException) {
                throw DeviceKeyException(e)
            }
        return chain.proceed(signed)
    }

    private fun keyFor(request: Request): KeyPair =
        if (request.isEnrollment()) key.getOrCreate() else key.get() ?: throw MissingDeviceKeyException()

    private fun sign(
        request: Request,
        pair: KeyPair,
    ): Request {
        val public = pair.public.encoded.toByteString()
        val keyId = public.sha256().unpadded()
        val time = now().epochSecond.toString()
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes).toByteString().unpadded()
        val signature = pair.private.sign(signedText(request, keyId, time, nonce)).unpadded()
        return request
            .newBuilder()
            .header("X-Device-Signature", "v=1;k=$keyId;t=$time;n=$nonce;s=$signature")
            // Al registrarse, el servidor todavía no conoce la clave
            .apply { if (request.isEnrollment()) header("X-Device-Key", public.unpadded()) }
            .build()
    }

    private fun Request.isEnrollment() = method == "POST" && url.encodedPath == "/mobile/devices"

    private fun PrivateKey.sign(text: String): ByteString =
        Signature
            .getInstance("SHA256withECDSA")
            .run {
                initSign(this@sign)
                update(text.toByteArray())
                sign()
            }.toByteString()

    private fun ByteString.unpadded() = base64Url().trimEnd('=')

    private companion object {
        const val NONCE_BYTES = 16
        val random = SecureRandom()
    }
}

/** Las once líneas del contrato. Un guion marca lo que no va. */
internal fun signedText(
    request: Request,
    keyId: String,
    time: String,
    nonce: String,
): String =
    listOf(
        "TECHSTORE-EQUIPO-1",
        keyId,
        request.method,
        request.url.encodedPath + (request.url.encodedQuery?.let { "?$it" } ?: ""),
        time,
        nonce,
        Buffer().also { request.body?.writeTo(it) }.sha256().hex(),
        request
            .header("Authorization")
            ?.encodeUtf8()
            ?.sha256()
            ?.hex() ?: ABSENT,
        request.header("Idempotency-Key") ?: ABSENT,
        request.header("If-Match") ?: ABSENT,
        request.header("Content-Type") ?: ABSENT,
    ).joinToString("\n")

private const val ABSENT = "-"
