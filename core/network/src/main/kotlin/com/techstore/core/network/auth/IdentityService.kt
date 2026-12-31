package com.techstore.core.network.auth

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import com.techstore.core.security.SessionTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import net.openid.appauth.AppAuthConfiguration
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.AuthorizationServiceDiscovery
import net.openid.appauth.EndSessionRequest
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenResponse
import net.openid.appauth.connectivity.ConnectionBuilder
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Cliente público de la app en Keycloak (`infra/keycloak` en la base). */
internal const val CLIENT_ID = "techstore-app"

/** Cliente con el que la app cambia la contraseña: así la página sabe qué decir (specs/009, R17). */
internal const val ACCOUNT_CLIENT_ID = "techstore-app-account"
private val REDIRECT = "com.techstore.app:/oauth2redirect".toUri()

/** Ingreso con Keycloak en el navegador del sistema: la app nunca ve la contraseña (ADR-004). */
internal class IdentityService(
    private val context: Context,
    private val issuer: String,
    private val http: OkHttpClient,
) {
    /** Direcciones del servicio. Leerlas dice además si responde (R16). */
    suspend fun configuration(): AuthorizationServiceConfiguration =
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url("$issuer/.well-known/openid-configuration").build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("El servicio de ingreso respondió ${response.code}")
                parse(response.body.string())
            }
        }

    private fun parse(body: String) =
        try {
            AuthorizationServiceConfiguration(AuthorizationServiceDiscovery(JSONObject(body)))
        } catch (e: JSONException) {
            throw IOException(e)
        } catch (e: AuthorizationServiceDiscovery.MissingArgumentException) {
            throw IOException(e)
        }

    /**
     * Cierra la sesión que quedó en el navegador. Sin esto Keycloak conserva la hora del ingreso
     * anterior y las 12 h terminan antes (R5).
     */
    fun closePrevious(configuration: AuthorizationServiceConfiguration): EndSessionRequest =
        EndSessionRequest
            .Builder(configuration)
            .setPostLogoutRedirectUri(REDIRECT)
            .setAdditionalParameters(mapOf("client_id" to CLIENT_ID))
            .build()

    fun authorize(configuration: AuthorizationServiceConfiguration): AuthorizationRequest =
        AuthorizationRequest
            .Builder(configuration, CLIENT_ID, ResponseTypeValues.CODE, REDIRECT)
            .setScope("openid")
            .setPrompt(AuthorizationRequest.Prompt.LOGIN)
            .build()

    /** Pide la contraseña actual y la nueva. Sin `prompt`: si la sesión del navegador sigue abierta, es la misma. */
    fun changePassword(configuration: AuthorizationServiceConfiguration): AuthorizationRequest =
        AuthorizationRequest
            .Builder(configuration, ACCOUNT_CLIENT_ID, ResponseTypeValues.CODE, REDIRECT)
            .setScope("openid")
            .setAdditionalParameters(mapOf("kc_action" to "UPDATE_PASSWORD"))
            .build()

    /** Cambia el código del ingreso por los tokens. Lanza [AuthorizationException] si no puede. */
    suspend fun exchange(response: AuthorizationResponse): SessionTokens {
        val service = AuthorizationService(context, appAuth())
        try {
            val tokens =
                suspendCancellableCoroutine<TokenResponse> { waiting ->
                    service.performTokenRequest(response.createTokenExchangeRequest()) { tokens, error ->
                        if (tokens != null) waiting.resume(tokens) else waiting.resumeWithException(error!!)
                    }
                }
            return SessionTokens(
                accessToken = checkNotNull(tokens.accessToken),
                refreshToken = checkNotNull(tokens.refreshToken),
                expiresAtMillis = checkNotNull(tokens.accessTokenExpirationTime),
                tokenEndpoint =
                    response.request.configuration.tokenEndpoint
                        .toString(),
                idToken = tokens.idToken,
                endSessionEndpoint =
                    response.request.configuration.endSessionEndpoint
                        ?.toString(),
                clientId = response.request.clientId,
            )
        } finally {
            service.dispose()
        }
    }

    /** AppAuth solo acepta HTTPS. Aquí decide la red de cada variante, que en `local` permite `localhost`. */
    private fun appAuth(): AppAuthConfiguration =
        AppAuthConfiguration
            .Builder()
            .setConnectionBuilder(VariantConnection)
            .setSkipIssuerHttpsCheck(issuer.startsWith("http://"))
            .build()

    private object VariantConnection : ConnectionBuilder {
        override fun openConnection(uri: Uri) =
            (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MILLIS
                readTimeout = TIMEOUT_MILLIS
                instanceFollowRedirects = false
            }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000
    }
}
