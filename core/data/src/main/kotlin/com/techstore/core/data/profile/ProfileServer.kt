package com.techstore.core.data.profile

import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.network.auth.SignedOutException
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.models.MyProfile
import com.techstore.core.network.generated.models.Problem
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

internal sealed interface Fetched {
    data class Profile(
        val value: MyProfile,
    ) : Fetched

    data class Nothing(
        val reason: RefreshResult,
    ) : Fetched
}

/** Pide el perfil al servidor. */
internal class ProfileServer
    @Inject
    constructor(
        private val api: MeApi,
    ) {
        suspend fun fetch(): Fetched =
            try {
                val response = api.getMyMobileProfile()
                response.body()?.let(Fetched::Profile) ?: Fetched.Nothing(failure(response))
            } catch (_: SignedOutException) {
                Fetched.Nothing(RefreshResult.SignedOut)
            } catch (_: IOException) {
                Fetched.Nothing(RefreshResult.Unreachable)
            } catch (_: SerializationException) {
                Fetched.Nothing(RefreshResult.Failed(code = null))
            }

        private fun failure(response: Response<MyProfile>): RefreshResult {
            val problem = response.errorBody()?.let { problemOf(it.string()) }
            return when {
                response.code() == UNAUTHORIZED -> RefreshResult.SignedOut
                problem?.code == "NO_ACCESS" -> RefreshResult.NoAccess
                response.code() in GATEWAY_ERRORS -> RefreshResult.Unreachable
                else -> RefreshResult.Failed(problem?.traceId)
            }
        }

        private fun problemOf(body: String): Problem? =
            try {
                json.decodeFromString<Problem>(body)
            } catch (_: SerializationException) {
                null
            }

        private companion object {
            val json = Json { ignoreUnknownKeys = true }
            const val UNAUTHORIZED = 401

            // Responde el proxy porque el servidor está apagado o se está actualizando
            val GATEWAY_ERRORS = 502..504
        }
    }
