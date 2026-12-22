package com.techstore.feature.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techstore.core.domain.connection.Connection
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.RefreshMyProfile
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SessionViewModel
    @Inject
    constructor(
        private val sessions: SessionRepository,
        private val profiles: ProfileRepository,
        private val connection: Connection,
        private val refreshMyProfile: RefreshMyProfile,
    ) : ViewModel() {
        private val current = MutableStateFlow<SessionUiState>(SessionUiState.Checking)
        val state: StateFlow<SessionUiState> = current.asStateFlow()

        private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        init {
            viewModelScope.launch {
                sessions.state.collectLatest { session ->
                    when (session) {
                        SessionState.SignedIn -> {
                            showHome()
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

        fun retry() {
            retries.tryEmit(Unit)
        }

        /** Muestra lo guardado en el equipo y lo actualiza al empezar, al reintentar y al volver la conexión. */
        private suspend fun showHome() =
            coroutineScope {
                val progress = MutableStateFlow(HomeProgress())
                val reconnections = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
                launch {
                    combine(profiles.saved, progress) { saved, step -> step.contentOf(saved) }
                        .collect { current.value = SessionUiState.Home(it) }
                }
                launch {
                    connection.online.withIndex().collect { (index, online) ->
                        progress.update { it.connection(online) }
                        if (online && index > 0) reconnections.emit(Unit)
                    }
                }
                // De una en una: si piden otra mientras tanto, se hace al terminar
                merge(retries, reconnections).onStart { emit(Unit) }.conflate().collect {
                    progress.update { it.started() }
                    val slow =
                        launch {
                            delay(SLOW_MILLIS)
                            progress.update { it.slow() }
                        }
                    val result = refresh()
                    slow.cancel()
                    // Sin sesión, Inicio se está cerrando: volver a dibujarlo taparía el aviso del ingreso
                    val signedOut = result == RefreshResult.NoAccess || result == RefreshResult.SignedOut
                    if (!signedOut) progress.update { it.finished(result) }
                }
            }

        /** Corre aparte: si borra la sesión, Inicio se cierra y aún falta decir por qué. */
        private suspend fun refresh(): RefreshResult =
            viewModelScope
                .async {
                    refreshMyProfile().also {
                        if (it == RefreshResult.NoAccess) current.value = SessionUiState.Welcome(Notice.NoAccess)
                    }
                }.await()

        private fun noticeOf(result: SignInResult): Notice? =
            when (result) {
                SignInResult.NoConnection -> Notice.NoConnection
                SignInResult.Unavailable -> Notice.Unavailable
                SignInResult.Failed -> Notice.Failed
                SignInResult.SignedIn, SignInResult.Cancelled -> null
            }

        private companion object {
            const val SLOW_MILLIS = 2_000L
        }
    }
