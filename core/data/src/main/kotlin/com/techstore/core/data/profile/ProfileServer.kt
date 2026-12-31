package com.techstore.core.data.profile

import com.techstore.core.data.isServerDown
import com.techstore.core.data.problem
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.network.auth.SignedOutException
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.apis.MyAccountApi
import com.techstore.core.network.generated.models.MyMobileAccount
import com.techstore.core.network.generated.models.MyProfile
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerializationException
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

internal sealed interface Fetched {
    data class Profile(
        val value: MyProfile,
        /** Sus perfiles, o null si esta vez no llegaron. */
        val account: MyMobileAccount?,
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
        private val accounts: MyAccountApi,
    ) {
        suspend fun fetch(): Fetched =
            try {
                coroutineScope {
                    // A la vez: Mi cuenta también se ve sin conexión, aunque nunca se haya abierto (CU-08-E42)
                    val account = async { account() }
                    val response = api.getMyMobileProfile()
                    val profile = response.body()
                    if (profile == null) account.cancel()
                    profile?.let { Fetched.Profile(it, account.await()) } ?: Fetched.Nothing(failure(response))
                }
            } catch (_: SignedOutException) {
                Fetched.Nothing(RefreshResult.SignedOut)
            } catch (_: IOException) {
                Fetched.Nothing(RefreshResult.Unreachable)
            } catch (_: SerializationException) {
                Fetched.Nothing(RefreshResult.Failed(code = null))
            }

        /** Inicio no la necesita: si falla, quedan los perfiles guardados. */
        private suspend fun account(): MyMobileAccount? =
            try {
                accounts.getMyMobileAccount().body()
            } catch (_: IOException) {
                null
            } catch (_: SerializationException) {
                null
            }

        private fun failure(response: Response<MyProfile>): RefreshResult {
            val problem = response.problem()
            return when {
                response.code() == UNAUTHORIZED -> RefreshResult.SignedOut
                problem?.code == "NO_ACCESS" -> RefreshResult.NoAccess
                response.isServerDown -> RefreshResult.Unreachable
                else -> RefreshResult.Failed(problem?.traceId)
            }
        }

        private companion object {
            const val UNAUTHORIZED = 401
        }
    }
