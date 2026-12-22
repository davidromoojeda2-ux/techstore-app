package com.techstore.core.domain.session

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LoadMyProfileTest {
    private val sessions = FakeSessions()

    private suspend fun load(result: ProfileResult) = LoadMyProfile({ result }, sessions)()

    @Test
    fun `H1_E7 tras ingresar entrega el nombre y las sucursales`() =
        runTest {
            sessions.forget()
            assertEquals(SignInResult.SignedIn, sessions.signIn())
            val branches = listOf(Branch("1", "Miraflores"), Branch("2", "San Isidro"))

            val result = load(ProfileResult.Loaded(MyProfile("Ana Torres", branches))) as ProfileResult.Loaded

            assertEquals("Ana Torres", result.profile.displayName)
            assertEquals(
                listOf("1" to "Miraflores", "2" to "San Isidro"),
                result.profile.branches.map {
                    it.id to
                        it.name
                },
            )
            assertEquals(SessionState.SignedIn, sessions.state.first())
        }

    @Test
    fun `una cuenta sin acceso pierde la sesión del equipo`() =
        runTest {
            assertEquals(ProfileResult.NoAccess, load(ProfileResult.NoAccess))
            assertEquals(SessionState.SignedOut, sessions.state.first())
        }

    @Test
    fun `una sesión que el servidor no reconoce se borra del equipo`() =
        runTest {
            assertEquals(ProfileResult.SignedOut, load(ProfileResult.SignedOut))
            assertEquals(SessionState.SignedOut, sessions.state.first())
        }

    @Test
    fun `una falla del sistema conserva la sesión`() =
        runTest {
            assertEquals(ProfileResult.Unreachable, load(ProfileResult.Unreachable))
            assertEquals("4bf92f35", (load(ProfileResult.Failed("4bf92f35")) as ProfileResult.Failed).code)
            assertEquals(SessionState.SignedIn, sessions.state.first())
        }

    private class FakeSessions : SessionRepository {
        private var current = SessionState.SignedIn
        override val state get() = flowOf(current)

        override suspend fun signIn(): SignInResult {
            current = SessionState.SignedIn
            return SignInResult.SignedIn
        }

        override suspend fun forget() {
            current = SessionState.SignedOut
        }
    }
}
