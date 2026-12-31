package com.techstore.core.security

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Base64

/** Credenciales de la sesión. No escribir nunca en un registro. */
@Serializable
data class SessionTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
    /** Dirección donde se renuevan, leída al ingresar. */
    val tokenEndpoint: String,
    /** Dice a Keycloak qué sesión cerrar. */
    val idToken: String? = null,
    val endSessionEndpoint: String? = null,
    /** Cliente de Keycloak que los pidió: solo él puede renovarlos. Null en las sesiones guardadas antes. */
    val clientId: String? = null,
) {
    /** `sub` de Keycloak: de quién es la sesión. No se verifica aquí; de eso se encarga el servidor. */
    val subject: String?
        get() =
            try {
                val claims = Base64.getUrlDecoder().decode(accessToken.split(".")[1]).decodeToString()
                ((Json.parseToJsonElement(claims) as? JsonObject)?.get("sub") as? JsonPrimitive)?.contentOrNull
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: IndexOutOfBoundsException) {
                null
            }

    override fun toString() = "SessionTokens(expiresAtMillis=$expiresAtMillis)"
}

/** Guarda la sesión en el equipo. [read], [save] y [clear] usan el disco: no llamarlas en el hilo principal. */
interface TokenStore {
    val signedIn: Flow<Boolean>

    fun read(): SessionTokens?

    /** Lanza [java.io.IOException] si el equipo no puede guardarla. */
    fun save(tokens: SessionTokens)

    /**
     * Cambia [previous] por [next], o la borra si es null, solo si sigue siendo la sesión guardada.
     * Así una renovación que llega tarde no revive una sesión borrada.
     */
    fun replace(
        previous: SessionTokens,
        next: SessionTokens?,
    ): Boolean

    fun clear()
}
