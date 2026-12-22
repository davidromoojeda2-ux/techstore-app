package com.techstore.feature.session

import com.techstore.core.domain.session.Branch
import com.techstore.core.domain.session.LoadMyProfile
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.ProfileResult
import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

internal val ANA = MyProfile("Ana Torres", listOf(Branch("1", "Miraflores"), Branch("2", "San Isidro")))

/** Sesión y perfil de mentira: cada prueba decide qué responde el ingreso y qué responde el servidor. */
internal class FakeServer(
    session: SessionState = SessionState.SignedOut,
) : SessionRepository,
    ProfileRepository {
    override val state = MutableStateFlow(session)

    var signIns = 0
    var signInResult = CompletableDeferred(SignInResult.SignedIn)
    var profile: ProfileResult = ProfileResult.Loaded(ANA)

    override suspend fun signIn(): SignInResult {
        signIns++
        return signInResult.await().also { if (it == SignInResult.SignedIn) state.value = SessionState.SignedIn }
    }

    override suspend fun forget() {
        state.value = SessionState.SignedOut
    }

    override suspend fun load() = profile

    fun viewModel() = SessionViewModel(this, LoadMyProfile(this, this))
}
