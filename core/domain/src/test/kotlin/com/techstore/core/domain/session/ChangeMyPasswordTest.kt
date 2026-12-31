package com.techstore.core.domain.session

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class ChangeMyPasswordTest {
    private val sessions = FakeSessions()

    private class FakeAccounts(
        private val result: PasswordChange,
    ) : AccountRepository {
        override suspend fun changePassword() = result

        override suspend fun confirm() = result
    }

    @ParameterizedTest
    @EnumSource(PasswordChange::class)
    fun `la sesión termina solo si ya no vale, y los datos quedan guardados`(result: PasswordChange) =
        runTest {
            val change = ChangeMyPassword(FakeAccounts(result), sessions)
            val expected = if (result == PasswordChange.SignedOut) SessionState.SignedOut else SessionState.SignedIn

            assertEquals(result, change())
            assertEquals(expected, sessions.state.first())
            sessions.signIn()
            assertEquals(result, change.confirm())
            assertEquals(expected, sessions.state.first())
            assertFalse(sessions.erased)
        }
}
