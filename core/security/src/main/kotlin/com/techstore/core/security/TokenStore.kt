package com.techstore.core.security

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** Credenciales de la sesión. No escribir nunca en un registro. */
@Serializable
data class SessionTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
    /** Dirección donde se renuevan, leída al ingresar. */
    val tokenEndpoint: String,
) {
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
