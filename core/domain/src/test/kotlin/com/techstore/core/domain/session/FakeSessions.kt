package com.techstore.core.domain.session

import kotlinx.coroutines.flow.flowOf

/** Una sesión abierta, en memoria. */
internal class FakeSessions : SessionRepository {
    private var current = SessionState.SignedIn
    override val state get() = flowOf(current)
    var erased = false

    override fun isOver() = false

    override suspend fun signIn(): SignInResult {
        current = SessionState.SignedIn
        return SignInResult.SignedIn
    }

    override suspend fun forget() {
        current = SessionState.SignedOut
    }

    override suspend fun signOut() {
        forget()
        erased = true
    }
}
