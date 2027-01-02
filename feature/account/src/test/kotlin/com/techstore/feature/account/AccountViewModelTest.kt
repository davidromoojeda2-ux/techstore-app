package com.techstore.feature.account

import androidx.lifecycle.SavedStateHandle
import com.techstore.core.domain.session.PasswordChange
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val phone = FakePhone()

    @BeforeEach
    fun start() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun stop() = Dispatchers.resetMain()

    @Test
    fun `CU08_E42 muestra lo guardado y sigue la conexión`() =
        runTest(dispatcher) {
            phone.online.value = false
            val viewModel = phone.viewModel()
            runCurrent()
            assertEquals(DIEGO, viewModel.state.value.profile)
            assertFalse(viewModel.state.value.online)
            phone.online.value = true
            runCurrent()
            assertTrue(viewModel.state.value.online)
        }

    @Test
    fun `CU08_E35 avisa que la guardó y el aviso se va solo`() =
        runTest(dispatcher) {
            val viewModel = phone.viewModel()
            viewModel.changePassword()
            runCurrent()
            assertEquals(Notice.Saved, viewModel.state.value.notice)
            advanceTimeBy(6_001)
            assertNull(viewModel.state.value.notice)
        }

    @ParameterizedTest
    @CsvSource(
        "OtherPerson, OtherPerson",
        "NoConnection, NoConnection",
        "Unavailable, Unavailable",
        "Failed, Failed",
        "Unconfirmed, Unconfirmed",
        "Cancelled,",
    )
    fun `lo que no salió bien se queda a la vista, y cancelar no avisa nada`(
        change: PasswordChange,
        expected: Notice?,
    ) = runTest(dispatcher) {
        phone.ends(change)
        val viewModel = phone.viewModel()
        viewModel.changePassword()
        advanceTimeBy(60_000)
        assertEquals(expected, viewModel.state.value.notice)
        assertFalse(viewModel.state.value.changing)
        viewModel.dismiss()
        assertNull(viewModel.state.value.notice)
    }

    @Test
    fun `dos toques abren el navegador una sola vez`() =
        runTest(dispatcher) {
            phone.result = CompletableDeferred()
            val viewModel = phone.viewModel()
            repeat(2) { viewModel.changePassword() }
            runCurrent()
            assertEquals(1, phone.changes)
            assertTrue(viewModel.state.value.changing)
        }

    @Test
    fun `reintentar solo pregunta al servidor, sin otra contraseña`() =
        runTest(dispatcher) {
            phone.ends(PasswordChange.Unconfirmed)
            val viewModel = phone.viewModel()
            viewModel.changePassword()
            runCurrent()
            phone.ends(PasswordChange.Saved)
            viewModel.confirm()
            runCurrent()
            assertEquals(Notice.Saved, viewModel.state.value.notice)
            assertEquals(1 to 1, phone.changes to phone.confirmations)
        }

    @Test
    fun `si Android cerró la app en el navegador, al volver pregunta si alcanzó a cambiarla`() =
        runTest(dispatcher) {
            val kept = SavedStateHandle()
            val before = FakePhone().apply { result = CompletableDeferred() }
            before.viewModel(kept).changePassword()
            runCurrent()

            val viewModel = phone.viewModel(kept)
            runCurrent()
            assertEquals(Notice.Saved, viewModel.state.value.notice)
            assertEquals(0 to 1, phone.changes to phone.confirmations)
            phone.viewModel(kept)
            runCurrent()
            assertEquals(1, phone.confirmations, "Una sola vez")
        }

    @Test
    fun `al terminar la sesión no queda ningún aviso para la próxima persona`() =
        runTest(dispatcher) {
            phone.ends(PasswordChange.Failed)
            val viewModel = phone.viewModel()
            viewModel.changePassword()
            runCurrent()
            phone.ends(PasswordChange.SignedOut)
            viewModel.confirm()
            runCurrent()
            assertNull(viewModel.state.value.profile)
            assertNull(viewModel.state.value.notice)
        }
}
