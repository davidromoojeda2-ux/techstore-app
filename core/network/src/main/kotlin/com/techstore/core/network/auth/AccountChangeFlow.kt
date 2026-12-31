package com.techstore.core.network.auth

import android.content.Intent
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.security.SessionTokens
import com.techstore.core.security.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationResponse
import java.io.IOException

/**
 * Cambio de contraseña en la página de ingreso (CU-08, specs/009 R17).
 *
 * Si el navegador ya no tenía la sesión de la app, Keycloak abre otra y la anterior se cierra: por eso la app se queda
 * con los tokens que recibe al volver. Las 12 horas siguen contando desde el ingreso.
 */
internal class AccountChangeFlow(
    private val identity: IdentityService,
    private val store: TokenStore,
    private val isOnline: () -> Boolean,
) : BrowserFlow {
    override suspend fun begin(): SignInStep =
        try {
            SignInStep.Authorize(identity.changePassword(identity.configuration()))
        } catch (_: IOException) {
            SignInStep.Finish(noAnswer(isOnline))
        }

    override suspend fun afterAuthorizing(data: Intent?): SignInResult {
        val response = data?.let(AuthorizationResponse::fromIntent) ?: return failureOf(data, isOnline)
        // «Cancelar» también vuelve con un código. No cambió nada: la app sigue con su sesión
        val cancelled = response.additionalParameters[STATUS] == "cancelled"
        return if (cancelled) SignInResult.Cancelled else adopt(response)
    }

    private suspend fun adopt(response: AuthorizationResponse): SignInResult =
        try {
            val tokens = identity.exchange(response)
            withContext(Dispatchers.IO) { keep(tokens) }
        } catch (_: AuthorizationException) {
            MAYBE_CHANGED
        } catch (_: IOException) {
            MAYBE_CHANGED
        }

    private tailrec fun keep(tokens: SessionTokens): SignInResult {
        val current = store.read()
        return when {
            // Cerró la sesión de la app mientras estaba en el navegador: no se abre otra
            current == null -> SignInResult.Cancelled

            current.subject == null || current.subject != tokens.subject -> SignInResult.OtherPerson

            store.replace(current, tokens) -> SignInResult.SignedIn

            // La app los renovó justo ahora: se mira otra vez de quién son
            else -> keep(tokens)
        }
    }

    private companion object {
        const val STATUS = "kc_action_status"

        // Volvió con un código: pudo cambiarla aunque los tokens no llegaran o no se guardaran. Lo dirá el servidor
        val MAYBE_CHANGED = SignInResult.SignedIn
    }
}
