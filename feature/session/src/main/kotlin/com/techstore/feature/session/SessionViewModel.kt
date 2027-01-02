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
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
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
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

        /** Inicio en pantalla y la actualización de sus datos, para cortarlos en el acto al terminar la sesión. */
        private var home: Job? = null
        private var refreshing: Job? = null
        private var leaving: Job? = null
        private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        init {
            viewModelScope.launch {
                sessions.state.collectLatest { session ->
                    when (session) {
                        SessionState.SignedIn -> {
                            coroutineScope { home = launch { showHome() } }
                        }

                        SessionState.Expired -> {
                            leave(Notice.Expired)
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
                // Lo que se estaba borrando no puede tocar la sesión nueva
                leaving?.join()
                val result = sessions.signIn()
                // Con sesión, la pantalla cambia sola al llegar el nuevo estado
                if (result != SignInResult.SignedIn) current.value = SessionUiState.Welcome(noticeOf(result))
            }
        }

        fun signOut() {
            if (current.value is SessionUiState.Home) leave(notice = null) { sessions.signOut() }
        }

        /** Mientras la app está en pantalla: al volver actualiza los datos y cada cierto tiempo revisa las 12 h. */
        suspend fun whileVisible() {
            if (isStillValid()) retry()
            try {
                while (true) {
                    delay(LOOK_MILLIS)
                    isStillValid()
                }
            } finally {
                // Al salir anota la hora: si reinician el equipo, cuenta desde aquí
                isStillValid()
            }
        }

        private fun isStillValid(): Boolean {
            if (current.value !is SessionUiState.Home) return false
            val over = sessions.isOver()
            if (over) leave(Notice.Expired) { sessions.forget() }
            return !over
        }

        /** Oculta los datos ya mismo y después termina la sesión. */
        private fun leave(
            notice: Notice?,
            finish: suspend () -> Unit = {},
        ) {
            val running = listOfNotNull(home, refreshing).onEach { it.cancel() }
            current.value = SessionUiState.Welcome(notice)
            leaving =
                viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    // Salir de la app justo ahora no puede dejar la sesión sin borrar
                    withContext(NonCancellable) {
                        running.joinAll()
                        finish()
                    }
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
                        when (it) {
                            RefreshResult.NoAccess -> current.value = SessionUiState.Welcome(Notice.NoAccess)
                            RefreshResult.SignedOut -> current.value = SessionUiState.Welcome(Notice.Expired)
                            else -> Unit
                        }
                    }
                }.also { refreshing = it }
                .await()

        private fun noticeOf(result: SignInResult): Notice? =
            when (result) {
                SignInResult.NoConnection -> Notice.NoConnection

                SignInResult.Unavailable -> Notice.Unavailable

                // Solo pasa al cambiar la contraseña: al ingresar, quien entra es la persona de la sesión
                SignInResult.Failed, SignInResult.OtherPerson -> Notice.Failed

                SignInResult.SignedIn, SignInResult.Cancelled -> null
            }

        private companion object {
            const val SLOW_MILLIS = 2_000L
            const val LOOK_MILLIS = 30_000L
        }
    }
