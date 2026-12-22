package com.techstore.feature.session

import com.techstore.core.domain.session.ProfileResult
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    @BeforeEach
    fun start() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterEach
    fun stop() = Dispatchers.resetMain()

    @Test
    fun `H1_E7 al ingresar ve su nombre y sus sucursales`() =
        runTest {
            val viewModel = FakeServer().viewModel()
            assertEquals(SessionUiState.Checking, viewModel.state.value)
            advanceUntilIdle()
            assertEquals(SessionUiState.Welcome(), viewModel.state.value)

            viewModel.signIn()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
        }

    @Test
    fun `H1_E8 si cierra la página de ingreso puede intentar otra vez`() =
        runTest {
            val server = FakeServer().apply { signInResult = CompletableDeferred() }
            val viewModel = server.viewModel()
            advanceUntilIdle()

            viewModel.signIn()
            advanceUntilIdle()
            assertEquals(SessionUiState.Welcome(opening = true), viewModel.state.value)
            viewModel.signIn()
            advanceUntilIdle()
            assertEquals(1, server.signIns, "Tocar dos veces no abre dos páginas")

            server.signInResult.complete(SignInResult.Cancelled)
            advanceUntilIdle()
            assertEquals(SessionUiState.Welcome(), viewModel.state.value)

            server.signInResult = CompletableDeferred(SignInResult.SignedIn)
            viewModel.signIn()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
        }

    @Test
    fun `H1_E9 al abrir la app con sesión entra sin contraseña`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn)
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
            assertEquals(0, server.signIns)
        }

    @ParameterizedTest
    @CsvSource("NoConnection, NoConnection", "Unavailable, Unavailable", "Failed, Failed")
    fun `H1_E12 si no puede ingresar, lee por qué`(
        result: SignInResult,
        notice: Notice,
    ) = runTest {
        val viewModel = FakeServer().apply { signInResult = CompletableDeferred(result) }.viewModel()
        advanceUntilIdle()
        viewModel.signIn()
        advanceUntilIdle()
        assertEquals(SessionUiState.Welcome(notice), viewModel.state.value)
    }

    @Test
    fun `una cuenta sin acceso vuelve al ingreso con su aviso`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn).apply { profile = ProfileResult.NoAccess }
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(SessionUiState.Welcome(Notice.NoAccess), viewModel.state.value)

            server.profile = ProfileResult.Loaded(ANA)
            viewModel.signIn()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
        }

    @Test
    fun `una sesión que ya no sirve vuelve al ingreso`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn).apply { profile = ProfileResult.SignedOut }
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(SessionUiState.Welcome(), viewModel.state.value)
        }

    @Test
    fun `si no se cargan los datos, reintenta sin volver a ingresar`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn).apply { profile = ProfileResult.Unreachable }
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Unreachable), viewModel.state.value)

            server.profile = ProfileResult.Failed("4bf92f35")
            viewModel.retry()
            assertEquals(SessionUiState.Home(HomeContent.Loading), viewModel.state.value)
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Failed("4bf92f35")), viewModel.state.value)

            server.profile = ProfileResult.Loaded(ANA)
            viewModel.retry()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
        }
}
