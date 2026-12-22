package com.techstore.feature.session

import androidx.lifecycle.viewModelScope
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SavedProfile
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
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
            val server = FakeServer(SessionState.SignedIn).apply { answers(RefreshResult.NoAccess) }
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(SessionUiState.Welcome(Notice.NoAccess), viewModel.state.value)

            server.answers(RefreshResult.Updated)
            viewModel.signIn()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
        }

    @Test
    fun `una sesión que ya no sirve vuelve al ingreso`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn).apply { answers(RefreshResult.SignedOut) }
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(SessionUiState.Welcome(Notice.Expired), viewModel.state.value)
        }

    @Test
    fun `si no se cargan los datos, reintenta sin volver a ingresar`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn).apply { answers(RefreshResult.Unreachable) }
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Missing(Problem.Unreachable)), viewModel.state.value)

            server.answer = CompletableDeferred()
            viewModel.retry()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Loading), viewModel.state.value)
            server.answer.complete(RefreshResult.Failed("4bf92f35"))
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Missing(Problem.Failed("4bf92f35"))), viewModel.state.value)

            server.answers(RefreshResult.Updated)
            viewModel.retry()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
            assertEquals(0, server.signIns)
        }

    @Test
    fun `H1_E10 sin conexión ve los últimos datos con su hora`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn, SavedProfile(ANA, MORNING))
            server.online.value = false
            server.answers(RefreshResult.Unreachable)
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(stale(Problem.Offline), viewModel.state.value)
        }

    @Test
    fun `H1_E11 al volver la conexión se actualiza solo y el aviso desaparece`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn, SavedProfile(ANA, MORNING))
            server.online.value = false
            server.answers(RefreshResult.Unreachable)
            val viewModel = server.viewModel()
            advanceUntilIdle()

            server.answer = CompletableDeferred()
            server.fresh = SavedProfile(ANA.copy(displayName = "Ana T."), NOON)
            server.online.value = true
            advanceUntilIdle()
            assertEquals(stale(Problem.Offline), viewModel.state.value, "El aviso sigue hasta tener datos nuevos")

            server.answer.complete(RefreshResult.Updated)
            advanceUntilIdle()
            assertEquals(
                SessionUiState.Home(HomeContent.Ready(ANA.copy(displayName = "Ana T."))),
                viewModel.state.value,
            )
            assertEquals(2, server.refreshes)
        }

    @Test
    fun `si la conexión se va mientras usa la app, aparece el aviso`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn)
            val viewModel = server.viewModel()
            advanceUntilIdle()
            server.online.value = false
            advanceUntilIdle()
            assertEquals(
                SessionUiState.Home(HomeContent.Ready(ANA, Stale(NOON, Problem.Offline))),
                viewModel.state.value,
            )
        }

    @Test
    fun `con el servidor caído ve los últimos datos y puede reintentar`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn, SavedProfile(ANA, MORNING))
            server.answers(RefreshResult.Unreachable)
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(stale(Problem.Unreachable), viewModel.state.value)

            server.answers(RefreshResult.Updated)
            viewModel.retry()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
        }

    @Test
    fun `sin conexión y sin datos guardados lo dice`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn).apply { online.value = false }
            server.answers(RefreshResult.Unreachable)
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Missing(Problem.Offline)), viewModel.state.value)
        }

    @Test
    fun `sin una conexión reconocida, si el servidor responde los datos están al día`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn, SavedProfile(ANA, MORNING)).apply { online.value = false }
            val viewModel = server.viewModel()
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
        }

    @Test
    fun `si el servidor tarda, dice de cuándo son los datos que se ven`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn, SavedProfile(ANA, MORNING))
            server.answer = CompletableDeferred()
            val viewModel = server.viewModel()
            advanceTimeBy(1_000)
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
            advanceTimeBy(2_000)
            assertEquals(stale(Problem.Slow), viewModel.state.value)

            server.answer.complete(RefreshResult.Updated)
            advanceUntilIdle()
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
        }

    @Test
    fun `H1_E14 al cerrar sesión deja de ver sus datos en el acto`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn).apply { erasing = CompletableDeferred() }
            val viewModel = server.viewModel()
            advanceUntilIdle()
            viewModel.signOut()
            assertEquals(SessionUiState.Welcome(), viewModel.state.value)

            viewModel.signIn()
            advanceUntilIdle()
            assertEquals(0, server.signIns, "Primero termina de borrar")
            server.erasing.complete(Unit)
            advanceUntilIdle()
            assertTrue(server.erased)
            assertEquals(1, server.signIns)
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)
        }

    @Test
    fun `H1_E14 salir de la app justo después de cerrar no detiene el borrado`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn)
            val viewModel = server.viewModel()
            advanceUntilIdle()
            viewModel.signOut()
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
            assertTrue(server.erased)
        }

    @Test
    fun `H1_E15 sin conexión también se cierra`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn, SavedProfile(ANA, MORNING))
            server.online.value = false
            server.answer = CompletableDeferred()
            val viewModel = server.viewModel()
            advanceUntilIdle()
            viewModel.signOut()
            server.answer.complete(RefreshResult.Unreachable)
            advanceUntilIdle()
            assertTrue(server.erased)
            assertEquals(SessionUiState.Welcome(), viewModel.state.value)
        }

    @Test
    fun `H1_E17 al abrir la app con la sesión vencida pide ingresar y dice por qué`() =
        runTest {
            val server = FakeServer(SessionState.Expired, SavedProfile(ANA, MORNING))
            val viewModel = server.viewModel()
            advanceUntilIdle()
            server.forget()
            advanceUntilIdle()
            assertEquals(SessionUiState.Welcome(Notice.Expired), viewModel.state.value)
            assertEquals(0, server.refreshes)
        }

    @Test
    fun `H1_E17 si vence con la app en pantalla, los datos se ocultan`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn)
            val viewModel = server.viewModel()
            val screen = launch { viewModel.whileVisible() }
            advanceTimeBy(60_000)
            assertEquals(SessionUiState.Home(HomeContent.Ready(ANA)), viewModel.state.value)

            server.over = true
            advanceTimeBy(30_000)
            assertEquals(SessionUiState.Welcome(Notice.Expired), viewModel.state.value)
            screen.cancel()
            advanceUntilIdle()
            assertFalse(server.erased, "Si vuelve a entrar Ana, sus datos siguen ahí")
            assertEquals(SessionUiState.Welcome(Notice.Expired), viewModel.state.value)
        }

    @Test
    fun `H1_E17 al volver a la app se revisa antes de dibujar`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn, SavedProfile(ANA, MORNING))
            val viewModel = server.viewModel()
            advanceUntilIdle()
            server.over = true
            val screen = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.whileVisible() }
            assertEquals(SessionUiState.Welcome(Notice.Expired), viewModel.state.value)
            screen.cancel()
        }

    @Test
    fun `H1_E17 al salir de la app anota la última hora vista`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn)
            val viewModel = server.viewModel()
            advanceUntilIdle()
            val screen = launch { viewModel.whileVisible() }
            advanceTimeBy(1_000)
            val before = server.looks
            screen.cancel()
            advanceTimeBy(1)
            assertEquals(before + 1, server.looks)
        }

    @Test
    fun `al volver a la app los datos se actualizan solos`() =
        runTest {
            val server = FakeServer(SessionState.SignedIn)
            val viewModel = server.viewModel()
            advanceUntilIdle()
            val screen = launch { viewModel.whileVisible() }
            advanceTimeBy(60_000)
            assertEquals(2, server.refreshes, "Una al abrir y otra al volver")
            screen.cancel()
        }

    @Test
    fun `sin sesión no hay nada que revisar`() =
        runTest {
            val server = FakeServer().apply { over = true }
            val viewModel = server.viewModel()
            val screen = launch { viewModel.whileVisible() }
            advanceTimeBy(60_000)
            assertEquals(SessionUiState.Welcome(), viewModel.state.value)
            assertEquals(0, server.looks)
            screen.cancel()
        }

    private fun stale(problem: Problem) = SessionUiState.Home(HomeContent.Ready(ANA, Stale(MORNING, problem)))
}
