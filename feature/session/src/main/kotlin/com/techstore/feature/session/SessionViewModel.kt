package com.techstore.feature.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techstore.core.domain.session.LoadMyProfile
import com.techstore.core.domain.session.ProfileResult
import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SessionViewModel
    @Inject
    constructor(
        private val sessions: SessionRepository,
        private val loadMyProfile: LoadMyProfile,
    ) : ViewModel() {
        private val current = MutableStateFlow<SessionUiState>(SessionUiState.Checking)
        val state: StateFlow<SessionUiState> = current.asStateFlow()

        init {
            viewModelScope.launch {
                sessions.state.collect { session ->
                    when (session) {
                        SessionState.SignedIn -> {
                            load()
                        }

                        // Si ya está en el ingreso, conserva el aviso que se está mostrando
                        SessionState.SignedOut -> {
                            current.update {
                                it as? SessionUiState.Welcome
                                    ?: SessionUiState.Welcome()
                            }
                        }
                    }
                }
            }
        }

        fun signIn() {
            val welcome = current.value as? SessionUiState.Welcome
            if (welcome == null || welcome.opening) return
            current.value = SessionUiState.Welcome(opening = true)
            viewModelScope.launch {
                val result = sessions.signIn()
                // Con sesión, la pantalla cambia sola al llegar el nuevo estado
                if (result != SignInResult.SignedIn) current.value = SessionUiState.Welcome(noticeOf(result))
            }
        }

        fun retry() = load()

        private fun load() {
            current.value = SessionUiState.Home(HomeContent.Loading)
            viewModelScope.launch {
                current.value =
                    when (val result = loadMyProfile()) {
                        is ProfileResult.Loaded -> SessionUiState.Home(HomeContent.Ready(result.profile))
                        is ProfileResult.Failed -> SessionUiState.Home(HomeContent.Failed(result.code))
                        ProfileResult.Unreachable -> SessionUiState.Home(HomeContent.Unreachable)
                        ProfileResult.NoAccess -> SessionUiState.Welcome(Notice.NoAccess)
                        ProfileResult.SignedOut -> SessionUiState.Welcome()
                    }
            }
        }

        private fun noticeOf(result: SignInResult): Notice? =
            when (result) {
                SignInResult.NoConnection -> Notice.NoConnection
                SignInResult.Unavailable -> Notice.Unavailable
                SignInResult.Failed -> Notice.Failed
                SignInResult.SignedIn, SignInResult.Cancelled -> null
            }
    }
