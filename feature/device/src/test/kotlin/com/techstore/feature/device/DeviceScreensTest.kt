package com.techstore.feature.device

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.core.domain.device.DeviceAnswer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class DeviceScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()

    private fun show(state: DeviceUiState) =
        compose.setContent {
            TechstoreTheme {
                DeviceScreen(
                    state,
                    model = "Motorola moto g84",
                    DeviceActions(
                        onWrite = { done += it },
                        onRegister = { done += "registrar" },
                        onScan = { done += "escanear" },
                        onCheck = { done += "comprobar" },
                        onSignIn = { done += "ingresar" },
                        onStartAgain = { done += "otro" },
                    ),
                )
            }
        }

    private fun text(value: String) = compose.onNodeWithText(value)

    @Test
    fun `CU08_E3 pide el código y no deja enviarlo incompleto`() {
        show(DeviceUiState.Enter("K7M4"))
        text("Registra este equipo").assertIsDisplayed()
        text("Motorola moto g84").assertIsDisplayed()
        text("Registrar equipo").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Código de registro, 8 letras y números").performTextInput("9")
        text("Escanear código QR").performClick()
        assertEquals(listOf("K7M49", "escanear"), done)
    }

    @Test
    fun `con el código completo lo envía`() {
        show(DeviceUiState.Enter("K7M492QX"))
        text("Registrar equipo").performClick()
        assertEquals(listOf("registrar"), done)
    }

    @Test
    fun `mientras lo envía no deja tocar nada`() {
        show(DeviceUiState.Enter("K7M492QX", sending = true))
        text("Registrando").assertIsNotEnabled()
        text("Escanear código QR").assertIsNotEnabled()
    }

    @Test
    fun `CU08_E8 sin internet dice qué hacer y deja repetir`() {
        show(DeviceUiState.Enter("K7M492QX", notice = DeviceNotice.Offline))
        text("No hay internet. Conéctate y toca otra vez Registrar equipo.").assertIsDisplayed()
        text("Registrar equipo").assertIsEnabled()
    }

    @Test
    fun `CU08_E6 el código que no sirve deja escribir otro`() {
        show(DeviceUiState.InvalidCode)
        text("Ese código ya no sirve").assertIsDisplayed()
        text("Escribir otro código").performClick()
        assertEquals(listOf("otro"), done)
    }

    @Test
    fun `CU08_E7 la espera dice hasta qué hora, la de la tienda, y cuánto falta`() {
        show(DeviceUiState.Waiting(Instant.parse("2027-02-22T15:27:00Z"), minutesLeft = 11))
        text("Espera hasta las 10:27").assertIsDisplayed()
        text("Faltan 11 minutos").assertIsDisplayed()
        text("Escribir otro código").assertIsNotEnabled()
    }

    @Test
    fun `el último minuto va en singular`() {
        show(DeviceUiState.Waiting(Instant.EPOCH, minutesLeft = 1))
        text("Falta 1 minuto").assertIsDisplayed()
    }

    @Test
    fun `CU08_E3 por aprobar muestra las tres palabras`() {
        show(DeviceUiState.Pending(PENDING))
        text("Falta que lo aprueben").assertIsDisplayed()
        text("Caja 3, Centro").assertIsDisplayed()
        PENDING.words.forEach { compose.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed() }
        text("Comprobar ahora").performClick()
        assertEquals(listOf("comprobar"), done)
    }

    @Test
    fun `si todavía no lo aprueban, comprobar responde algo`() {
        show(DeviceUiState.Pending(PENDING, notice = DeviceNotice.StillPending))
        text("Todavía falta que lo aprueben.").assertIsDisplayed()
    }

    /** 640 dp de alto, menos las barras de Android. */
    @Test
    @Config(qualifiers = "w360dp-h560dp")
    fun `en un teléfono chico se ven las tres palabras y el aviso aparece a la vista`() {
        var state by mutableStateOf<DeviceUiState>(DeviceUiState.Pending(PENDING))
        compose.setContent { TechstoreTheme { DeviceScreen(state, "", DeviceActions({}, {}, {}, {}, {}, {})) } }
        PENDING.words.forEach { compose.onNodeWithText(it, useUnmergedTree = true).assertIsCompletelyDisplayed() }
        state = DeviceUiState.Pending(PENDING, notice = DeviceNotice.Offline)
        text("No hay internet. Conéctate y toca otra vez Comprobar ahora.").assertIsCompletelyDisplayed()
        text("Comprobar ahora").assertIsCompletelyDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp", fontScale = 1.3f)
    fun `con letra grande en un teléfono chico, el aviso del código aparece a la vista`() {
        var state by mutableStateOf<DeviceUiState>(DeviceUiState.Enter("K7M492QX"))
        compose.setContent { TechstoreTheme { DeviceScreen(state, "", DeviceActions({}, {}, {}, {}, {}, {})) } }
        state = DeviceUiState.Enter("K7M492QX", notice = DeviceNotice.Offline)
        text("No hay internet. Conéctate y toca otra vez Registrar equipo.").assertIsCompletelyDisplayed()
    }

    /** `assertIsDisplayed` acepta que se vea solo una parte. */
    private fun SemanticsNodeInteraction.assertIsCompletelyDisplayed() {
        val node = fetchSemanticsNode()
        assertEquals(node.size.height.toFloat(), node.boundsInRoot.height, 1f)
    }

    @Test
    fun `una falla del servidor trae su código`() {
        show(DeviceUiState.Pending(PENDING, notice = DeviceNotice.Failed("4bf92f35")))
        text(
            "No se pudo completar. Toca otra vez Comprobar ahora. Si sigue igual, da este código al equipo: 4bf92f35",
        ).assertIsDisplayed()
    }

    @Test
    fun `CU08_E4 aprobado deja iniciar sesión`() {
        show(DeviceUiState.Approved(APPROVED))
        text("Equipo aprobado").assertIsDisplayed()
        text("Iniciar sesión").performClick()
        assertEquals(listOf("ingresar"), done)
    }

    @Test
    fun `CU08_E5 rechazado deja registrar de nuevo`() {
        show(DeviceUiState.NoAccess)
        text("Este equipo ya no tiene acceso").assertIsDisplayed()
        text("Registrar de nuevo").performClick()
        assertEquals(listOf("otro"), done)
    }

    @Test
    fun `CU08_E4 de las palabras al ingreso, con dos toques`() {
        val devices = FakeDevices(PENDING).apply { answers(DeviceAnswer.Registered(PENDING)) }
        val viewModel = devices.viewModel()
        compose.setContent {
            TechstoreTheme { DeviceRoute(viewModel) { open -> Text("Ingreso $open") } }
        }
        compose.waitForIdle()
        devices.answers(DeviceAnswer.Registered(APPROVED))
        text("Comprobar ahora").performClick()
        text("Iniciar sesión").performClick()
        text("Ingreso true").assertIsDisplayed()
    }
}
