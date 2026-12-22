package com.techstore.core.domain.session

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class RefreshMyProfileTest {
    private val sessions = FakeSessions()

    private suspend fun refresh(result: RefreshResult) = RefreshMyProfile(FakeProfiles(result), sessions)()

    @Test
    fun `H1_E7 tras ingresar trae los datos y conserva la sesión`() =
        runTest {
            sessions.forget()
            assertEquals(SignInResult.SignedIn, sessions.signIn())
            assertEquals(RefreshResult.Updated, refresh(RefreshResult.Updated))
            assertEquals(SessionState.SignedIn, sessions.state.first())
        }

    @Test
    fun `H1_E20 una cuenta sin acceso pierde la sesión y los datos del equipo`() =
        runTest {
            assertEquals(RefreshResult.NoAccess, refresh(RefreshResult.NoAccess))
            assertEquals(SessionState.SignedOut, sessions.state.first())
            assertTrue(sessions.erased)
        }

    @Test
    fun `una sesión que el servidor no reconoce termina, pero conserva los datos ocultos`() =
        runTest {
            assertEquals(RefreshResult.SignedOut, refresh(RefreshResult.SignedOut))
            assertEquals(SessionState.SignedOut, sessions.state.first())
            assertFalse(sessions.erased)
        }

    @Test
    fun `una falla del sistema conserva la sesión`() =
        runTest {
            assertEquals(RefreshResult.Unreachable, refresh(RefreshResult.Unreachable))
            assertEquals("4bf92f35", (refresh(RefreshResult.Failed("4bf92f35")) as RefreshResult.Failed).code)
            assertEquals(SessionState.SignedIn, sessions.state.first())
        }

    private class FakeProfiles(
        private val result: RefreshResult,
    ) : ProfileRepository {
        override val saved = flowOf(SavedProfile(MyProfile("Ana Torres", emptyList()), Instant.EPOCH))

        override suspend fun refresh() = result
    }

    private class FakeSessions : SessionRepository {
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
}
