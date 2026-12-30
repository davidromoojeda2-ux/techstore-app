package com.techstore.feature.device

import com.techstore.core.domain.device.DeviceAnswer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceViewModelTest {
    @BeforeEach
    fun start() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterEach
    fun stop() = Dispatchers.resetMain()

    /** Abre la app y espera a que sepa cómo está el equipo. */
    private fun TestScope.open(devices: FakeDevices): DeviceViewModel =
        devices.viewModel().also {
            assertEquals(DeviceUiState.Checking, it.state.value)
            advanceUntilIdle()
        }

    /** Escribe un código completo y lo envía. */
    private fun TestScope.send(viewModel: DeviceViewModel) {
        viewModel.write("K7M492QX")
        viewModel.register()
        advanceUntilIdle()
    }

    @Test
    fun `CU08_E3 al escribir un código vigente ve sus tres palabras`() =
        runTest {
            val devices = FakeDevices().apply { answers(DeviceAnswer.Registered(PENDING)) }
            val viewModel = open(devices)
            assertEquals(DeviceUiState.Enter(), viewModel.state.value)

            viewModel.write("k7m4 92qx")
            assertEquals(DeviceUiState.Enter("K7M492QX"), viewModel.state.value)
            viewModel.register()
            advanceUntilIdle()
            assertEquals(listOf("K7M492QX"), devices.codes)
            assertEquals(DeviceUiState.Pending(PENDING), viewModel.state.value)
        }

    @Test
    fun `un código incompleto no se envía`() =
        runTest {
            val devices = FakeDevices()
            val viewModel = open(devices)
            viewModel.write("K7M492Q")
            viewModel.register()
            advanceUntilIdle()
            assertEquals(emptyList<String>(), devices.codes)
        }

    @Test
    fun `tocar dos veces lo envía una, y mientras tanto no cambia`() =
        runTest {
            val devices = FakeDevices()
            val viewModel = open(devices)
            send(viewModel)
            viewModel.register()
            viewModel.write("OTRO")
            viewModel.scan()
            advanceUntilIdle()
            assertEquals(1, devices.codes.size)
            assertEquals(0, devices.scans)
            assertEquals(DeviceUiState.Enter("K7M492QX", sending = true), viewModel.state.value)
        }

    @Test
    fun `CU08_E3 al leer el cuadro QR se registra sin escribir nada`() =
        runTest {
            val devices = FakeDevices().apply { answers(DeviceAnswer.Registered(PENDING)) }
            devices.reads(QrResult.Read("TECHSTORE:EQUIPO:K7M492QX"))
            val viewModel = open(devices)
            viewModel.scan()
            advanceUntilIdle()
            assertEquals(listOf("K7M492QX"), devices.codes)
            assertEquals(DeviceUiState.Pending(PENDING), viewModel.state.value)
        }

    @Test
    fun `CU08_E6 otro cuadro QR no se envía`() =
        runTest {
            val devices = FakeDevices().apply { reads(QrResult.Read("https://ejemplo.pe")) }
            val viewModel = open(devices)
            viewModel.scan()
            advanceUntilIdle()
            assertEquals(emptyList<String>(), devices.codes)
            assertEquals(DeviceUiState.InvalidCode, viewModel.state.value)
        }

    @Test
    fun `si el lector no abre, queda escribir el código`() =
        runTest {
            val devices = FakeDevices().apply { reads(QrResult.Unavailable) }
            val viewModel = open(devices)
            viewModel.write("K7M")
            viewModel.scan()
            advanceUntilIdle()
            assertEquals(DeviceUiState.Enter("K7M", notice = DeviceNotice.NoReader), viewModel.state.value)

            devices.reads(QrResult.Cancelled)
            viewModel.scan()
            advanceUntilIdle()
            assertEquals(DeviceUiState.Enter("K7M"), viewModel.state.value)
        }

    @Test
    fun `CU08_E4 al comprobar que lo aprobaron, deja iniciar sesión`() =
        runTest {
            val devices = FakeDevices().apply { answers(DeviceAnswer.Registered(PENDING)) }
            val viewModel = open(devices)
            send(viewModel)
            viewModel.check()
            advanceUntilIdle()
            assertEquals(DeviceUiState.Pending(PENDING, notice = DeviceNotice.StillPending), viewModel.state.value)

            devices.answers(DeviceAnswer.Registered(APPROVED))
            viewModel.check()
            advanceUntilIdle()
            assertEquals(DeviceUiState.Approved(APPROVED), viewModel.state.value)
            viewModel.signIn()
            assertEquals(DeviceUiState.Ready(open = true), viewModel.state.value)
        }

    @Test
    fun `CU08_E4 si lo aprobaron con la app cerrada, lo ve al abrirla`() =
        runTest {
            val devices = FakeDevices(PENDING).apply { answers(DeviceAnswer.Registered(APPROVED)) }
            assertEquals(DeviceUiState.Approved(APPROVED), open(devices).state.value)
        }

    @Test
    fun `al abrir la app sin internet muestra las palabras guardadas, sin avisos`() =
        runTest {
            val devices = FakeDevices(PENDING).apply { answers(DeviceAnswer.Unreachable) }
            assertEquals(DeviceUiState.Pending(PENDING), open(devices).state.value)
        }

    @Test
    fun `CU08_E5 si lo rechazan pierde el acceso y empieza con un código nuevo`() =
        runTest {
            val devices = FakeDevices(PENDING).apply { answers(DeviceAnswer.Registered(PENDING)) }
            val viewModel = open(devices)
            devices.answers(DeviceAnswer.Removed)
            viewModel.check()
            advanceUntilIdle()
            assertEquals(DeviceUiState.NoAccess, viewModel.state.value)
            viewModel.startAgain()
            assertEquals(DeviceUiState.Enter(), viewModel.state.value)
        }

    @Test
    fun `si el servidor no conoce el equipo, hay que registrarlo`() =
        runTest {
            val devices = FakeDevices(PENDING).apply { answers(DeviceAnswer.Unknown) }
            assertEquals(DeviceUiState.Enter(), open(devices).state.value)
        }

    @Test
    fun `CU08_E6 un código que no sirve se dice y deja escribir otro`() =
        runTest {
            val viewModel = open(FakeDevices().apply { answers(DeviceAnswer.InvalidCode) })
            send(viewModel)
            assertEquals(DeviceUiState.InvalidCode, viewModel.state.value)
            viewModel.startAgain()
            assertEquals(DeviceUiState.Enter(), viewModel.state.value)
        }

    @Test
    fun `CU08_E7 espera los 15 minutos, aunque salga de la app, y después deja escribir otro`() =
        runTest {
            val devices = FakeDevices()
            val until = devices.now.plus(Duration.ofMinutes(15))
            devices.answers(DeviceAnswer.Wait(until))
            val viewModel = open(devices)
            send(viewModel)
            assertEquals(DeviceUiState.Waiting(until, minutesLeft = 15), viewModel.state.value)
            viewModel.startAgain()
            assertEquals(DeviceUiState.Waiting(until, minutesLeft = 15), viewModel.state.value)

            val visible = launch { viewModel.whileVisible() }
            devices.now = until.minusSeconds(61)
            advanceTimeBy(1_100)
            assertEquals(DeviceUiState.Waiting(until, minutesLeft = 2), viewModel.state.value)
            visible.cancel()

            devices.now = until
            val back = launch { viewModel.whileVisible() }
            runCurrent()
            assertEquals(DeviceUiState.Enter(), viewModel.state.value)
            back.cancel()
        }

    @Test
    fun `CU08_E8 tras un corte conserva el código y al tocar otra vez queda registrado`() =
        runTest {
            val devices = FakeDevices().apply { answers(DeviceAnswer.Unreachable) }
            devices.online.value = false
            val viewModel = open(devices)
            send(viewModel)
            assertEquals(DeviceUiState.Enter("K7M492QX", notice = DeviceNotice.Offline), viewModel.state.value)

            devices.answers(DeviceAnswer.Registered(PENDING))
            viewModel.register()
            advanceUntilIdle()
            assertEquals(listOf("K7M492QX", "K7M492QX"), devices.codes)
            assertEquals(DeviceUiState.Pending(PENDING), viewModel.state.value)
        }

    @Test
    fun `cada falla dice qué pasó y se quita al escribir`() =
        runTest {
            val devices = FakeDevices()
            val viewModel = open(devices)
            listOf(
                DeviceAnswer.Unreachable to DeviceNotice.Unreachable,
                DeviceAnswer.WrongClock to DeviceNotice.WrongClock,
                DeviceAnswer.Failed("4bf92f35") to DeviceNotice.Failed("4bf92f35"),
            ).forEach { (answer, notice) ->
                devices.answers(answer)
                send(viewModel)
                assertEquals(DeviceUiState.Enter("K7M492QX", notice = notice), viewModel.state.value)
            }
            viewModel.write("K7M492Q")
            assertEquals(DeviceUiState.Enter("K7M492Q"), viewModel.state.value)
        }

    @Test
    fun `tocar dos veces Comprobar ahora pregunta una vez y conserva las palabras`() =
        runTest {
            val devices = FakeDevices(PENDING).apply { answers(DeviceAnswer.Unreachable) }
            val viewModel = open(devices)
            devices.answer = CompletableDeferred()
            viewModel.check()
            viewModel.check()
            advanceUntilIdle()
            assertEquals(2, devices.checks, "Una al abrir y otra al tocar")
            assertEquals(DeviceUiState.Pending(PENDING, checking = true), viewModel.state.value)
            devices.answer.complete(DeviceAnswer.Unreachable)
            advanceUntilIdle()
            assertEquals(DeviceUiState.Pending(PENDING, notice = DeviceNotice.Unreachable), viewModel.state.value)
        }

    @Test
    fun `si la app ya estaba preguntando, el toque espera esa respuesta y no pregunta otra vez`() =
        runTest {
            val devices = FakeDevices(PENDING)
            val viewModel = open(devices)
            assertEquals(DeviceUiState.Pending(PENDING), viewModel.state.value)
            viewModel.check()
            advanceUntilIdle()
            assertEquals(DeviceUiState.Pending(PENDING, checking = true), viewModel.state.value)
            assertEquals(1, devices.checks)

            devices.answer.complete(DeviceAnswer.Registered(PENDING))
            advanceUntilIdle()
            assertEquals(DeviceUiState.Pending(PENDING, notice = DeviceNotice.StillPending), viewModel.state.value)
        }

    @Test
    fun `FR_011 si se perdió el archivo, el servidor devuelve el registro y no hace falta otro código`() =
        runTest {
            val devices = FakeDevices().apply { opening = CompletableDeferred() }
            val viewModel = open(devices)
            viewModel.write("K7")
            assertEquals(DeviceUiState.Enter("K7"), viewModel.state.value)
            devices.opening.complete(DeviceAnswer.Registered(APPROVED))
            advanceUntilIdle()
            assertEquals(DeviceUiState.Approved(APPROVED), viewModel.state.value)
        }

    @Test
    fun `un equipo nuevo no ve ningún aviso de esa consulta ni pierde lo escrito`() =
        runTest {
            listOf(DeviceAnswer.Unknown, DeviceAnswer.Unreachable, DeviceAnswer.Removed).forEach { answer ->
                val devices = FakeDevices().apply { opening = CompletableDeferred() }
                val viewModel = open(devices)
                viewModel.write("K7")
                devices.opening.complete(answer)
                advanceUntilIdle()
                assertEquals(DeviceUiState.Enter("K7"), viewModel.state.value)
            }
        }

    @Test
    fun `si ya envió un código, la consulta del comienzo no cambia la pantalla`() =
        runTest {
            val devices = FakeDevices().apply { opening = CompletableDeferred() }
            val viewModel = open(devices)
            devices.answers(DeviceAnswer.InvalidCode)
            send(viewModel)
            devices.opening.complete(DeviceAnswer.Registered(PENDING))
            advanceUntilIdle()
            assertEquals(DeviceUiState.InvalidCode, viewModel.state.value)
        }

    @Test
    fun `lo que escribe mientras se abre el lector no se pierde ni se envía dos veces`() =
        runTest {
            val devices = FakeDevices().apply { scanned = CompletableDeferred() }
            val viewModel = open(devices)
            viewModel.scan()
            viewModel.scan()
            viewModel.write("K7M")
            advanceUntilIdle()
            assertEquals(1, devices.scans)
            devices.scanned.complete(QrResult.Unavailable)
            advanceUntilIdle()
            assertEquals(DeviceUiState.Enter("K7M", notice = DeviceNotice.NoReader), viewModel.state.value)

            devices.scanned = CompletableDeferred()
            viewModel.scan()
            send(viewModel)
            devices.scanned.complete(QrResult.Read("TECHSTORE:EQUIPO:AAAA2222"))
            advanceUntilIdle()
            assertEquals(listOf("K7M492QX"), devices.codes)
        }

    @Test
    fun `CU08_E17 un equipo aprobado va directo al ingreso, también sin internet`() =
        runTest {
            val devices = FakeDevices(APPROVED)
            assertEquals(DeviceUiState.Ready(open = false), open(devices).state.value)
            assertEquals(0, devices.checks)
        }
}
