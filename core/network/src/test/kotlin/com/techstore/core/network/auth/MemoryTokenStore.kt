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

    /** Lo que ocurre justo antes de guardar, para probar cruces. */
    var beforeReplace: () -> Unit = {}

    override fun save(tokens: SessionTokens) {
        current.value = tokens
    }

    override fun replace(
        previous: SessionTokens,
        next: SessionTokens?,
    ): Boolean {
        beforeReplace()
        return current.compareAndSet(previous, next)
    }

    override fun clear() {
        current.value = null
    }
}
