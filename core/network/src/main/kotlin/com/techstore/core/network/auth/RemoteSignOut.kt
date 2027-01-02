package com.techstore.core.network.auth

import com.techstore.core.security.SessionTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject

/** Cierra la sesión también en Keycloak, sin abrir el navegador (R5). */
class RemoteSignOut
    @Inject
    constructor(
        private val http: OkHttpClient,
    ) {
        /** Si no hay conexión no hace nada: esa sesión vence sola y el ingreso siguiente pide la contraseña. */
        suspend operator fun invoke(tokens: SessionTokens) {
            val address = tokens.endSessionEndpoint ?: return
            val idToken = tokens.idToken ?: return
            val form =
                FormBody
                    .Builder()
                    .add("client_id", tokens.clientId ?: CLIENT_ID)
                    .add("id_token_hint", idToken)
                    .build()
            val request =
                Request
                    .Builder()
                    .url(address)
                    .post(form)
                    .build()
            withContext(Dispatchers.IO) {
                try {
                    http.newCall(request).execute().close()
                } catch (_: IOException) {
                    // Los datos del equipo ya se borraron
                }
            }
        }
    }
