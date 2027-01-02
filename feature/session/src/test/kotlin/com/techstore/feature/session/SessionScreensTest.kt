package com.techstore.feature.session

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.component.TechstoreButton
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.SavedProfile
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.TimeZone

@RunWith(AndroidJUnit4::class)
class SessionScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private var signIns = 0
    private var retries = 0
    private var signOuts = 0

    private fun show(state: SessionUiState) =
        compose.setContent {
            TechstoreTheme {
                SessionScreen(
                    state,
                    HomeActions(onRetry = { retries++ }, onAccount = {}, onSignOut = { signOuts++ }),
                    onSignIn = { signIns++ },
                )
            }
        }

    private val account: @Composable (() -> Unit, () -> Unit) -> Unit = { onBack, onSignOut ->
        Column {
            TechstoreButton("Volver", onBack)
            TechstoreButton("Salir", onSignOut)
        }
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
    fun `CU08_E4 al venir del equipo aprobado abre el ingreso sin otro toque, una sola vez`() {
        val server = FakeServer().apply { signInResult = CompletableDeferred(SignInResult.Cancelled) }
        val viewModel = server.viewModel()
        val app = StateRestorationTester(compose)
        app.setContent { TechstoreTheme { SessionRoute(account, viewModel, open = true) } }
        text("Inicia sesión").assertIsDisplayed()
        assertEquals(1, server.signIns)
        // Al girar el equipo no se abre otra vez
        app.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals(1, server.signIns)
    }

    @Test
    fun `sin venir del equipo aprobado espera a que lo toquen`() {
        val server = FakeServer()
        val viewModel = server.viewModel()
        compose.setContent { TechstoreTheme { SessionRoute(account, viewModel) } }
        text("Inicia sesión").assertIsDisplayed()
        assertEquals(0, server.signIns)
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
    fun `H1_E17 una sesión vencida lo explica y deja volver a entrar`() {
        show(SessionUiState.Welcome(Notice.Expired))
        text("Cerramos tu sesión").assertIsDisplayed()
        text("Por seguridad, entra otra vez con tu usuario.").assertIsDisplayed()
        text("Volver a entrar").performClick()
        assertEquals(1, signIns)
    }

    @Test
    fun `H1_E14 Inicio deja cerrar la sesión`() {
        home(HomeContent.Ready(ANA))
        text("Cerrar sesión").performClick()
        assertEquals(1, signOuts)
    }

    @Test
    fun `CU08_E42 desde Inicio abre Mi cuenta, vuelve y puede cerrar la sesión`() {
        val server = FakeServer(SessionState.SignedIn, SavedProfile(ANA, MORNING))
        val viewModel = server.viewModel()
        val app = StateRestorationTester(compose)
        app.setContent { TechstoreTheme { SessionRoute(account, viewModel) } }
        text("Mi cuenta").performClick()
        text("Hola, Ana Torres").assertDoesNotExist()
        app.emulateSavedInstanceStateRestore()
        text("Volver").performClick()
        text("Hola, Ana Torres").assertIsDisplayed()

        text("Mi cuenta").performClick()
        text("Salir").performClick()
        text("Iniciar sesión").performClick()
        // La próxima persona empieza en Inicio, no en la cuenta de quien salió
        text("Hola, Ana Torres").assertIsDisplayed()
    }

    @Test
    fun `H1_E15 sin conexión y sin datos también se puede cerrar`() {
        home(HomeContent.Missing(Problem.Offline))
        text("Cerrar sesión").performClick()
        assertEquals(1, signOuts)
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
        home(HomeContent.Missing(Problem.Failed("4bf92f35")))
        text("Código 4bf92f35").assertIsDisplayed()
        text("Reintentar").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `si el sistema no responde lo dice`() {
        home(HomeContent.Missing(Problem.Unreachable))
        text("El sistema no responde").assertIsDisplayed()
    }

    @Test
    fun `H1_E10 muestra los datos, el aviso y la hora de Lima aunque el equipo use otra zona`() {
        val zone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
            home(HomeContent.Ready(ANA, Stale(MORNING, Problem.Offline)))
            text("Miraflores").assertIsDisplayed()
            text("Sin conexión").assertIsDisplayed()
            text("Datos del 20 de enero, 10:16").assertIsDisplayed()
            text("Reintentar").performClick()
            assertEquals(1, retries)
        } finally {
            TimeZone.setDefault(zone)
        }
    }

    @Test
    fun `sin conexión la cinta va pegada al encabezado, de lado a lado`() {
        home(HomeContent.Ready(ANA, Stale(MORNING, Problem.Offline)))
        val header = text("Hola, Ana Torres").getUnclippedBoundsInRoot()
        val banner = text("Sin conexión").getUnclippedBoundsInRoot()
        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        assertEquals(header.bottom, banner.top)
        assertEquals(screen.left to screen.right, banner.left to banner.right)
        assertEquals(screen.left to screen.right, header.left to header.right)
    }

    @Test
    fun `H1_E11 con datos al día no hay aviso`() {
        home(HomeContent.Ready(ANA))
        text("Sin conexión").assertDoesNotExist()
    }

    @Test
    fun `con el servidor caído muestra los datos guardados y deja reintentar`() {
        home(HomeContent.Ready(ANA, Stale(MORNING, Problem.Unreachable)))
        text("Miraflores").assertIsDisplayed()
        text("El sistema no responde").assertIsDisplayed()
        text("Datos del 20 de enero, 10:16").assertIsDisplayed()
        text("Reintentar").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `mientras actualiza dice de cuándo son los datos`() {
        home(HomeContent.Ready(ANA, Stale(MORNING, Problem.Slow)))
        text("Actualizando. Datos del 20 de enero, 10:16").assertIsDisplayed()
        text("Reintentar").assertDoesNotExist()
    }

    @Test
    fun `si falla con datos guardados también da el código`() {
        home(HomeContent.Ready(ANA, Stale(MORNING, Problem.Failed("4bf92f35"))))
        text("No se pudieron cargar tus datos").assertIsDisplayed()
        text("Datos del 20 de enero, 10:16. Código 4bf92f35").assertIsDisplayed()
    }

    @Test
    fun `sin conexión y sin datos dice qué hacer`() {
        home(HomeContent.Missing(Problem.Offline))
        text("Sin conexión").assertIsDisplayed()
        text("Conéctate a internet para ver tus datos.").assertIsDisplayed()
    }
}
