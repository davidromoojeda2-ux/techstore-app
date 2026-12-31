package com.techstore.core.network.auth

import com.techstore.core.security.SessionTokens
import com.techstore.core.security.TokenStore
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

/** No hay sesión, o el servicio de ingreso ya no la acepta: la persona debe ingresar otra vez. */
class SignedOutException : IOException("Sin sesión")

/**
 * Token de acceso vigente. Dura 5 min y cada renovación anula la anterior, así que se renueva
 * de una en una: dos a la vez cerrarían la sesión (R6).
 */
internal class AccessTokens(
    private val store: TokenStore,
    private val http: OkHttpClient,
    private val now: () -> Long = System::currentTimeMillis,
) {
    @Synchronized
    fun valid(): String {
        val tokens = store.read() ?: throw SignedOutException()
        return if (tokens.expiresAtMillis - MARGIN_MILLIS > now()) tokens.accessToken else renew(tokens)
    }

    /** Otro token en lugar de [rejected]. Si otra llamada ya lo renovó, usa ese. */
    @Synchronized
    fun replace(rejected: String): String {
        val tokens = store.read() ?: throw SignedOutException()
        return if (tokens.accessToken != rejected) tokens.accessToken else renew(tokens)
    }

    private fun renew(tokens: SessionTokens): String {
        val form =
            FormBody
                .Builder()
                .add("grant_type", "refresh_token")
                .add("client_id", tokens.clientId ?: CLIENT_ID)
                .add("refresh_token", tokens.refreshToken)
                .build()
        val request =
            Request
                .Builder()
                .url(tokens.tokenEndpoint)
                .post(form)
                .build()
        val renewed = http.newCall(request).execute().use { read(it, tokens) }
        if (!store.replace(tokens, renewed)) return newerThan(tokens)
        return renewed?.accessToken ?: throw SignedOutException()
    }

    /**
     * Durante la llamada la persona cambió su contraseña y la app ya tiene otros tokens suyos (CU-08, R17).
     * Si en cambio cerró la sesión, no se vuelve a guardar.
     */
    private fun newerThan(tokens: SessionTokens): String =
        store.read()?.takeIf { it.subject == tokens.subject }?.accessToken ?: throw SignedOutException()

    /** Null si el servicio de ingreso ya no acepta la sesión. */
    private fun read(
        response: Response,
        previous: SessionTokens,
    ): SessionTokens? {
        val body = response.body.string()
        if (response.code == BAD_REQUEST && parse<Rejection>(body).error == "invalid_grant") return null
        if (!response.isSuccessful) throw IOException("La renovación respondió ${response.code}")
        val renewal = parse<Renewal>(body)
        return previous.copy(
            accessToken = renewal.accessToken,
            refreshToken = renewal.refreshToken,
            expiresAtMillis = now() + renewal.expiresInSeconds * MILLIS,
        )
    }

    // Sin la causa: su mensaje puede traer parte del token
    private inline fun <reified T> parse(body: String): T =
        try {
            json.decodeFromString<T>(body)
        } catch (_: SerializationException) {
            throw IOException("La renovación respondió algo inesperado")
        }

    @Serializable
    private data class Renewal(
        @SerialName("access_token") val accessToken: String,
        @SerialName("refresh_token") val refreshToken: String,
        @SerialName("expires_in") val expiresInSeconds: Long,
    )

    @Serializable
    private data class Rejection(
        val error: String? = null,
    )

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
        const val BAD_REQUEST = 400
        const val MILLIS = 1_000L

        // Para que no venza mientras viaja la llamada
        const val MARGIN_MILLIS = 30_000L
    }
}
