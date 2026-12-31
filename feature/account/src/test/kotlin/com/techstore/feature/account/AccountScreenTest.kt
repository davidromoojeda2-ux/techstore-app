package com.techstore.feature.account

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.core.domain.device.DeviceRegistration
import com.techstore.core.domain.device.DeviceStatus
import com.techstore.core.domain.device.DeviceUse
import com.techstore.core.domain.session.AssignedProfile
import com.techstore.core.domain.session.PasswordChange
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var backs = 0
    private var signOuts = 0

    private fun open(phone: FakePhone) {
        val viewModel = phone.viewModel()
        compose.setContent { TechstoreTheme { AccountRoute({ backs++ }, { signOuts++ }, viewModel) } }
    }

    private fun show(state: AccountUiState) =
        compose.setContent { TechstoreTheme { AccountScreen(state, AccountActions({}, {}, {})) } }

    private fun text(value: String) = compose.onNodeWithText(value)

    @Test
    fun `CU08_E42 con internet ve su nombre, su perfil y su sucursal, y puede cambiar la contraseña`() {
        val phone = FakePhone(REGISTRATION)
        open(phone)
        text("Mi cuenta").assert(isHeading())
        text("Caja 3, Centro").assertIsDisplayed()
        text("Diego Ramos, cajero en Centro").assertIsDisplayed()
        text("Cambiar contraseña").performClick()
        text("Contraseña guardada.").assertIsDisplayed()
        assertEquals(1, phone.changes)
    }

    @Test
    fun `CU08_E42 sin internet ve sus datos, no puede cambiarla y lee que lo necesita`() {
        val phone = FakePhone().apply { online.value = false }
        open(phone)
        text("Diego Ramos, cajero en Centro").assertIsDisplayed()
        compose
            .onNode(hasText("Cambiar contraseña").and(hasText("Necesitas internet")))
            .assertIsNotEnabled()
            .performClick()
        assertEquals(0, phone.changes)
        text("Cerrar sesión").performClick()
        assertEquals(1, signOuts)
    }

    @Test
    fun `todavía no ofrece el PIN ni la huella`() {
        open(FakePhone())
        compose.onNodeWithText("PIN", substring = true).assertDoesNotExist()
        compose.onNodeWithText("huella", substring = true).assertDoesNotExist()
    }

    @Test
    fun `con varios perfiles muestra uno por línea y dónde vale cada uno`() {
        val everywhere = AssignedProfile("Supervisor", allBranches = true, branches = emptyList())
        val seller = AssignedProfile("Vendedor", allBranches = false, branches = listOf("Centro", "Ica"))
        val nowhere = AssignedProfile("Técnico", allBranches = false, branches = emptyList())
        show(AccountUiState(DIEGO.copy(profiles = listOf(everywhere, seller, nowhere))))
        val lines =
            listOf("Diego Ramos", "Supervisor en todas las sucursales", "Vendedor en Centro e Ica", "Técnico")
        text(lines.joinToString("\n")).assertIsDisplayed()
    }

    @Test
    fun `si sus perfiles todavía no llegaron, muestra solo su nombre`() {
        show(AccountUiState(DIEGO.copy(profiles = null)))
        text("Diego Ramos").assertIsDisplayed()
    }

    @Test
    fun `mientras cambia, la fila espera`() {
        show(AccountUiState(DIEGO, changing = true))
        compose.onNode(hasText("Cambiar contraseña").and(hasText("Espera un momento"))).assertIsNotEnabled()
    }

    @Test
    fun `si falta terminar el cambio, puede reintentar`() {
        val phone = FakePhone().apply { ends(PasswordChange.Unconfirmed) }
        open(phone)
        text("Cambiar contraseña").performClick()
        text("Falta terminar el cambio. Espera un momento y toca Reintentar.").assertIsDisplayed()
        phone.ends(PasswordChange.Saved)
        text("Reintentar").performClick()
        text("Contraseña guardada.").assertIsDisplayed()
        text("Reintentar").assertDoesNotExist()
    }

    @Test
    fun `si en el navegador hay otra persona, dice qué hacer, y el aviso se va al volver a Inicio`() {
        open(FakePhone().apply { ends(PasswordChange.OtherPerson) })
        text("Cambiar contraseña").performClick()
        val notice = "En el navegador está la cuenta de otra persona. Ciérrala ahí y vuelve a intentarlo."
        text(notice).assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        text(notice).assertDoesNotExist()
        assertEquals(1, backs)
    }

    private companion object {
        val REGISTRATION =
            DeviceRegistration("1", "Caja 3", "Centro", DeviceUse.Till, DeviceStatus.Approved, emptyList())
    }
}
