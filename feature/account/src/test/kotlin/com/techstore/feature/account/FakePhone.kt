package com.techstore.feature.account

import androidx.lifecycle.SavedStateHandle
import com.techstore.core.domain.connection.Connection
import com.techstore.core.domain.device.DeviceAnswer
import com.techstore.core.domain.device.DeviceRegistration
import com.techstore.core.domain.device.DeviceRepository
import com.techstore.core.domain.session.AccountRepository
import com.techstore.core.domain.session.AssignedProfile
import com.techstore.core.domain.session.ChangeMyPassword
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.PasswordChange
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SavedProfile
import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant

internal val CASHIER = AssignedProfile("Cajero", allBranches = false, branches = listOf("Centro"))
internal val DIEGO = MyProfile("Diego Ramos", emptyList(), listOf(CASHIER))

/** Un equipo con la sesión de Diego: cada prueba decide cómo termina el cambio en el navegador. */
internal class FakePhone(
    private val registration: DeviceRegistration? = null,
) : ProfileRepository,
    DeviceRepository,
    Connection,
    AccountRepository,
    SessionRepository {
    override val saved = MutableStateFlow<SavedProfile?>(SavedProfile(DIEGO, Instant.EPOCH))
    override val online = MutableStateFlow(true)
    override val state = MutableStateFlow(SessionState.SignedIn)
    override val model = "Motorola"

    var changes = 0
    var confirmations = 0
    var result = CompletableDeferred(PasswordChange.Saved)

    override suspend fun changePassword(): PasswordChange {
        changes++
        return result.await()
    }

    override suspend fun confirm(): PasswordChange {
        confirmations++
        return result.await()
    }

    fun ends(change: PasswordChange) {
        result = CompletableDeferred(change)
    }

    override suspend fun forget() {
        state.value = SessionState.SignedOut
        saved.value = null
    }

    override suspend fun saved() = registration

    override fun isOver() = false

    override suspend fun signIn() = SignInResult.Cancelled

    override suspend fun signOut() = forget()

    override suspend fun refresh() = RefreshResult.Updated

    override suspend fun register(code: String) = DeviceAnswer.Unreachable

    override suspend fun check() = DeviceAnswer.Unreachable

    fun viewModel(kept: SavedStateHandle = SavedStateHandle()) =
        AccountViewModel(this, this, this, ChangeMyPassword(this, this), kept)
}
