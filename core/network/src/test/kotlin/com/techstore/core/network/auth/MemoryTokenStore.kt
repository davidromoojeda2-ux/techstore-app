package com.techstore.core.network.auth

import com.techstore.core.security.SessionTokens
import com.techstore.core.security.TokenStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class MemoryTokenStore(
    tokens: SessionTokens? = null,
) : TokenStore {
    private val current = MutableStateFlow(tokens)
    override val signedIn = current.map { it != null }

    override fun read() = current.value

    override fun save(tokens: SessionTokens) {
        current.value = tokens
    }

    override fun clear() {
        current.value = null
    }
}
