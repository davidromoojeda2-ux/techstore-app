package com.techstore.core.data.session

import com.techstore.core.domain.session.AccountRepository
import com.techstore.core.domain.session.PasswordChange
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.network.auth.SignedOutException
import com.techstore.core.network.generated.apis.MyAccountApi
import com.techstore.core.network.generated.models.AccountChange
import kotlinx.serialization.SerializationException
import java.io.IOException

/** La contraseña se escribe en el navegador. Si cambió lo dice el servidor, no la página (specs/009, R19). */
internal class OwnAccountRepository(
    private val api: MyAccountApi,
    private val openBrowser: suspend () -> SignInResult,
) : AccountRepository {
    override suspend fun changePassword(): PasswordChange =
        when (openBrowser()) {
            SignInResult.SignedIn -> confirm()
            SignInResult.Cancelled -> PasswordChange.Cancelled
            SignInResult.OtherPerson -> PasswordChange.OtherPerson
            SignInResult.NoConnection -> PasswordChange.NoConnection
            SignInResult.Unavailable -> PasswordChange.Unavailable
            SignInResult.Failed -> PasswordChange.Failed
        }

    /** Además cierra sus otras sesiones. Si el servidor no responde, lo hará solo antes de un minuto. */
    override suspend fun confirm(): PasswordChange =
        try {
            val response = api.settleMyMobileAccountChanges()
            val changes = response.body()?.changes
            when {
                response.code() == UNAUTHORIZED -> PasswordChange.SignedOut
                changes == null -> PasswordChange.Unconfirmed
                AccountChange.PASSWORD_CHANGED in changes -> PasswordChange.Saved
                else -> PasswordChange.Cancelled
            }
        } catch (_: SignedOutException) {
            PasswordChange.SignedOut
        } catch (_: IOException) {
            PasswordChange.Unconfirmed
        } catch (_: SerializationException) {
            PasswordChange.Unconfirmed
        }

    private companion object {
        const val UNAUTHORIZED = 401
    }
}
