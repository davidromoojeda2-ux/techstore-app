package com.techstore.core.network.auth

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/** Pone el token de la sesión. Ante un 401 lo renueva y repite la llamada una sola vez (R9). */
internal class SessionInterceptor(
    private val tokens: AccessTokens,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokens.valid()
        val response = chain.proceed(chain.request().with(token))
        if (response.code != UNAUTHORIZED) return response
        response.close()
        return chain.proceed(chain.request().with(tokens.replace(token)))
    }

    private fun Request.with(token: String) = newBuilder().header("Authorization", "Bearer $token").build()

    private companion object {
        const val UNAUTHORIZED = 401
    }
}
