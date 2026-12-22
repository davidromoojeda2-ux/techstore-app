package com.techstore.core.network.auth

import android.content.Intent
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.security.SessionClock
import com.techstore.core.security.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationException.GeneralErrors
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.EndSessionRequest
import net.openid.appauth.EndSessionResponse
import java.io.IOException

/** Lo siguiente que hace la pantalla de ingreso. */
internal sealed interface SignInStep {
    data class ClosePrevious(
        val request: EndSessionRequest,
    ) : SignInStep

    data class Authorize(
        val request: AuthorizationRequest,
    ) : SignInStep

    data class Finish(
        val result: SignInResult,
    ) : SignInStep
}

/**
 * Pasos del ingreso: cerrar la sesión anterior del navegador, pedir la contraseña y guardar la sesión.
 *
 * No guarda nada entre pasos. Android puede cerrar la app mientras la persona escribe su contraseña.
 */
internal class SignInFlow(
    private val identity: IdentityService,
    private val store: TokenStore,
    private val clock: SessionClock,
    private val isOnline: () -> Boolean,
) {
    suspend fun begin(): SignInStep =
        try {
            SignInStep.ClosePrevious(identity.closePrevious(identity.configuration()))
        } catch (_: IOException) {
            SignInStep.Finish(if (isOnline()) SignInResult.Unavailable else SignInResult.NoConnection)
        }

    fun afterClosing(data: Intent?): SignInStep {
        val response = data?.let(EndSessionResponse::fromIntent) ?: return SignInStep.Finish(failure(data))
        return SignInStep.Authorize(identity.authorize(response.request.configuration))
    }

    suspend fun afterAuthorizing(data: Intent?): SignInResult {
        val response = data?.let(AuthorizationResponse::fromIntent) ?: return failure(data)
        return try {
            val tokens = identity.exchange(response)
            withContext(Dispatchers.IO) {
                // Primero las marcas: al guardar los tokens la app ya muestra Inicio
                clock.start()
                store.save(tokens)
            }
            SignInResult.SignedIn
        } catch (e: AuthorizationException) {
            resultOf(e)
        } catch (_: IOException) {
            // El equipo no pudo guardar la sesión
            SignInResult.Failed
        }
    }

    private fun failure(data: Intent?): SignInResult =
        if (data == null) SignInResult.Cancelled else resultOf(AuthorizationException.fromIntent(data))

    private fun resultOf(error: AuthorizationException?): SignInResult =
        when (error) {
            GeneralErrors.USER_CANCELED_AUTH_FLOW -> SignInResult.Cancelled
            GeneralErrors.NETWORK_ERROR -> if (isOnline()) SignInResult.Unavailable else SignInResult.NoConnection
            else -> SignInResult.Failed
        }
}
