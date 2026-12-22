package com.techstore.core.data

import com.techstore.core.security.SessionTokens
import com.techstore.core.security.TokenStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.Base64

/** La sesión de [sub], en memoria. */
internal class FakeTokens(
    sub: String,
) : TokenStore {
    private val current = MutableStateFlow(tokensOf(sub))
    override val signedIn = current.map { it != null }

    fun enter(sub: String) = save(tokensOf(sub)!!)

    override fun read() = current.value

    override fun save(tokens: SessionTokens) {
        current.value = tokens
    }

    override fun replace(
        previous: SessionTokens,
        next: SessionTokens?,
    ) = current.compareAndSet(previous, next)

    override fun clear() {
        current.value = null
    }

    private fun tokensOf(sub: String): SessionTokens? {
        val claims = Base64.getUrlEncoder().encodeToString("""{"sub":"$sub"}""".toByteArray())
        return SessionTokens(
            "e30.$claims.firma",
            "renovacion",
            0,
            "https://ejemplo",
            "identidad",
            "https://ejemplo/salir",
        )
    }
}
