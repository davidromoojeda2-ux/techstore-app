package com.techstore.feature.session

import com.techstore.core.domain.connection.Connection
import com.techstore.core.domain.session.Branch
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.RefreshMyProfile
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SavedProfile
import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onEach
import java.time.Instant

internal val ANA = MyProfile("Ana Torres", listOf(Branch("1", "Miraflores"), Branch("2", "San Isidro")))
internal val MORNING: Instant = Instant.parse("2027-01-20T15:16:00Z")
internal val NOON: Instant = Instant.parse("2027-01-20T17:00:00Z")

/** Sesión, conexión y perfil de mentira: cada prueba decide qué responden el ingreso y el servidor. */
internal class FakeServer(
    session: SessionState = SessionState.SignedOut,
    saved: SavedProfile? = null,
) : SessionRepository,
    ProfileRepository,
    Connection {
    private val current = MutableStateFlow(session)

    // En un equipo real el cambio llega un momento después, desde otro hilo
    override val state = current.onEach { delay(10) }
    override val saved = MutableStateFlow(saved)
    override val online = MutableStateFlow(true)

    var signIns = 0
    var signInResult = CompletableDeferred(SignInResult.SignedIn)

    var refreshes = 0
    var answer = CompletableDeferred<RefreshResult>(RefreshResult.Updated)
    var fresh = SavedProfile(ANA, NOON)

    override suspend fun signIn(): SignInResult {
        signIns++
        return signInResult.await().also { if (it == SignInResult.SignedIn) current.value = SessionState.SignedIn }
    }

    /** Ya pasaron las 12 h. */
    var over = false
    var looks = 0
    var erased = false
    var erasing = CompletableDeferred(Unit)

    override fun isOver() = over.also { looks++ }

    override suspend fun forget() {
        current.value = SessionState.SignedOut
    }

    override suspend fun signOut() {
        erasing.await()
        saved.value = null
        erased = true
        forget()
    }

    override suspend fun refresh(): RefreshResult {
        refreshes++
        return answer.await().also { if (it == RefreshResult.Updated) saved.value = fresh }
    }

    fun answers(result: RefreshResult) {
        answer = CompletableDeferred(result)
    }

    fun viewModel() = SessionViewModel(this, this, this, RefreshMyProfile(this, this))
}
