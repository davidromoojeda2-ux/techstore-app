package com.techstore.core.data.session

import com.techstore.core.domain.session.Branch
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.ProfileResult
import com.techstore.core.network.auth.SignedOutException
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.models.Problem
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import com.techstore.core.network.generated.models.MyProfile as ProfileDto

/** Lee el perfil del servidor. Los datos guardados para usar sin conexión llegan en H1-15. */
internal class MobileProfileRepository
    @Inject
    constructor(
        private val api: MeApi,
    ) : ProfileRepository {
        override suspend fun load(): ProfileResult =
            try {
                val response = api.getMyMobileProfile()
                response.body()?.let { ProfileResult.Loaded(it.toDomain()) } ?: failure(response)
            } catch (_: SignedOutException) {
                ProfileResult.SignedOut
            } catch (_: IOException) {
                ProfileResult.Unreachable
            } catch (_: SerializationException) {
                ProfileResult.Failed(code = null)
            }

        private fun failure(response: Response<ProfileDto>): ProfileResult {
            val problem = response.errorBody()?.let { problemOf(it.string()) }
            return when {
                response.code() == UNAUTHORIZED -> ProfileResult.SignedOut
                problem?.code == "NO_ACCESS" -> ProfileResult.NoAccess
                response.code() in GATEWAY_ERRORS -> ProfileResult.Unreachable
                else -> ProfileResult.Failed(problem?.traceId)
            }
        }

        private fun problemOf(body: String): Problem? =
            try {
                json.decodeFromString<Problem>(body)
            } catch (_: SerializationException) {
                null
            }

        private fun ProfileDto.toDomain() = MyProfile(displayName, branches.map { Branch(it.id.toString(), it.name) })

        private companion object {
            val json = Json { ignoreUnknownKeys = true }
            const val UNAUTHORIZED = 401

            // Responde el proxy porque el servidor está apagado o se está actualizando
            val GATEWAY_ERRORS = 502..504
        }
    }
