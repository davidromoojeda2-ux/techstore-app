package com.techstore.core.data.session

import com.techstore.core.database.LocalDatabase
import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.security.SessionClock
import com.techstore.core.security.SessionTokens
import com.techstore.core.security.TokenStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Hay sesión mientras el equipo guarde sus tokens y no hayan pasado 12 h. */
internal class DeviceSessionRepository(
    private val tokens: TokenStore,
    private val clock: SessionClock,
    private val database: LocalDatabase,
    private val openBrowser: suspend () -> SignInResult,
    private val closeRemote: suspend (SessionTokens) -> Unit,
    private val background: CoroutineScope,
) : SessionRepository {
    override val state: Flow<SessionState> =
        tokens.signedIn
            .transform { signedIn ->
                when {
                    !signedIn -> {
                        emit(SessionState.SignedOut)
                    }

                    isOver() -> {
                        emit(SessionState.Expired)
                        forget()
                    }

                    else -> {
                        emit(SessionState.SignedIn)
                    }
                }
            }.flowOn(Dispatchers.IO)

    override suspend fun signIn() = openBrowser()

    override fun isOver(): Boolean = clock.isOver().also { background.launch { clock.save() } }

    override suspend fun forget() =
        untilDone {
            tokens.clear()
            clock.end()
        }

    override suspend fun signOut() =
        untilDone {
            val last = tokens.read()
            // Primero los tokens: sin ellos, una respuesta que llega tarde ya no se guarda
            tokens.clear()
            clock.end()
            database.erase()
            if (last != null) background.launch { closeRemote(last) }
        }

    /** Salir de la pantalla no puede dejar el borrado a medias. */
    private suspend fun untilDone(action: suspend () -> Unit) =
        withContext(NonCancellable + Dispatchers.IO) { action() }
}
