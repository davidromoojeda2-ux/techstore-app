package com.techstore.core.data.session

import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.domain.session.SessionState
import com.techstore.core.network.auth.BrowserSignIn
import com.techstore.core.security.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Hay sesión mientras el equipo guarde sus tokens. */
internal class DeviceSessionRepository
    @Inject
    constructor(
        private val store: TokenStore,
        private val browser: BrowserSignIn,
    ) : SessionRepository {
        override val state = store.signedIn.map { if (it) SessionState.SignedIn else SessionState.SignedOut }

        override suspend fun signIn() = browser.start()

        override suspend fun forget() = withContext(Dispatchers.IO) { store.clear() }
    }
