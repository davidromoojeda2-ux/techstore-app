package com.techstore.feature.session

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.core.domain.session.MyProfile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private var signIns = 0
    private var retries = 0

    private fun show(state: SessionUiState) =
        compose.setContent {
            TechstoreTheme { SessionScreen(state, onSignIn = { signIns++ }, onRetry = { retries++ }) }
        }

    private fun home(content: HomeContent) = show(SessionUiState.Home(content))

    private fun text(value: String) = compose.onNodeWithText(value)

    @Test
    fun `la pantalla inicial deja iniciar sesión`() {
        show(SessionUiState.Welcome())
        text("Inicia sesión").assert(isHeading())
        text("Iniciar sesión").performClick()
        assertEquals(1, signIns)
    }

    @Test
    fun `mientras abre el ingreso el botón dice qué pasa`() {
        show(SessionUiState.Welcome(opening = true))
        text("Abriendo el ingreso").assertIsNotEnabled()
    }

    @Test
    fun `H1_E12 sin conexión lee que la necesita para ingresar`() {
        show(SessionUiState.Welcome(Notice.NoConnection))
        text("Necesitas conexión para entrar").assertIsDisplayed()
        text("Reintentar").performClick()
        assertEquals(1, signIns)
    }

    @Test
    fun `el servicio de ingreso caído se explica`() {
        show(SessionUiState.Welcome(Notice.Unavailable))
        text("No se puede entrar ahora").assertIsDisplayed()
    }

    @Test
    fun `una cuenta sin acceso deja entrar con otra`() {
        show(SessionUiState.Welcome(Notice.NoAccess))
        text("Tu cuenta no tiene acceso").assertIsDisplayed()
        text("Entrar con otra cuenta").performClick()
        assertEquals(1, signIns)
    }

    @Test
    fun `H1_E7 Inicio muestra el nombre y las sucursales`() {
        home(HomeContent.Ready(ANA))
        text("Hola, Ana Torres").assert(isHeading())
        text("Miraflores").assertIsDisplayed()
        text("San Isidro").assertIsDisplayed()
    }

    @Test
    fun `sin sucursal explica a quién avisar`() {
        home(HomeContent.Ready(MyProfile("Rocío Díaz", emptyList())))
        text("Aún no tienes una sucursal").assertIsDisplayed()
    }

    @Test
    fun `la carga se anuncia`() {
        home(HomeContent.Loading)
        compose.onNodeWithContentDescription("Cargando tus datos").assertIsDisplayed()
    }

    @Test
    fun `un error muestra su código y deja reintentar`() {
        home(HomeContent.Failed("4bf92f35"))
        text("Código 4bf92f35").assertIsDisplayed()
        text("Reintentar").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `si el sistema no responde lo dice`() {
        home(HomeContent.Unreachable)
        text("El sistema no responde").assertIsDisplayed()
    }
}
