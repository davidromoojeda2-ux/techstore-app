package com.techstore.core.data

import com.techstore.core.network.generated.models.Problem
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.Response

private val json = Json { ignoreUnknownKeys = true }

// Responde el proxy porque el servidor está apagado o se está actualizando
private val GATEWAY_ERRORS = 502..504

/** El error que explicó el servidor, o null si respondió otro, como el proxy. Se lee una sola vez. */
internal fun Response<*>.problem(): Problem? =
    try {
        errorBody()?.let { json.decodeFromString<Problem>(it.string()) }
    } catch (_: SerializationException) {
        null
    }

internal val Response<*>.isServerDown get() = code() in GATEWAY_ERRORS
