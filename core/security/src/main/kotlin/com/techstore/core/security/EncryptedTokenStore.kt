package com.techstore.core.security

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Sesión cifrada en un archivo (docs/02 §3.1).
 *
 * Si no se puede leer, se borra y la persona ingresa otra vez.
 */
class EncryptedTokenStore(
    file: File,
    key: SessionKey,
) : TokenStore {
    private val content = EncryptedFile(file, key)
    private val current by lazy { MutableStateFlow(load()) }

    override val signedIn: Flow<Boolean> =
        flow { emitAll(current.map { it != null }) }.distinctUntilChanged().flowOn(Dispatchers.IO)

    override fun read(): SessionTokens? = current.value

    @Synchronized
    override fun save(tokens: SessionTokens) {
        content.write(Json.encodeToString(tokens).toByteArray())
        current.value = tokens
    }

    @Synchronized
    override fun replace(
        previous: SessionTokens,
        next: SessionTokens?,
    ): Boolean {
        if (read() != previous) return false
        if (next == null) clear() else save(next)
        return true
    }

    @Synchronized
    override fun clear() {
        content.delete()
        current.value = null
    }

    private fun load(): SessionTokens? =
        try {
            content.read()?.let { Json.decodeFromString(it.decodeToString()) }
        } catch (_: SerializationException) {
            content.delete()
            null
        }
}
