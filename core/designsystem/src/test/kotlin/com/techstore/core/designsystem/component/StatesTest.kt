package com.techstore.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StatesTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(content: @Composable () -> Unit) = compose.setContent { TechstoreTheme(content) }

    private fun announces(mode: LiveRegionMode) = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, mode)

    @Test
    fun `la carga dice qué se espera`() {
        show { LoadingState("Cargando tus sucursales") }
        compose.onNodeWithContentDescription("Cargando tus sucursales").assert(announces(LiveRegionMode.Polite))
    }

    @Test
    fun `el vacío explica por qué y deja su acción`() {
        var clicks = 0
        show {
            EmptyState(TechstoreIcon.Store, "Aún no tienes una sucursal", "Avisa al administrador.") {
                TechstoreButton("Cerrar sesión", onClick = { clicks++ })
            }
        }
        compose.onNodeWithText("Aún no tienes una sucursal").assert(isHeading())
        compose.onNodeWithText("Avisa al administrador.").assertIsDisplayed()
        compose.onNodeWithText("Cerrar sesión").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `el error se anuncia, deja reintentar y muestra su código`() {
        var retries = 0
        show { ErrorState("No se pudo cargar", "Vuelve a intentarlo.", onRetry = { retries++ }, code = "4bf92f35") }
        compose.onNode(hasText("No se pudo cargar").and(isHeading())).assertIsDisplayed()
        compose.onNode(announces(LiveRegionMode.Assertive)).assertExists()
        compose.onNodeWithText("Código 4bf92f35").assertIsDisplayed()
        compose.onNodeWithText("Reintentar").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `sin código no se nombra ninguno`() {
        show { ErrorState("No hay conexión", "Revisa tu internet.", onRetry = {}) }
        compose.onNodeWithText("Código", substring = true).assertDoesNotExist()
    }

    @Test
    fun `sin conexión se anuncia con la hora de los datos`() {
        show { OfflineBanner(detail = "Datos de las 10:16") }
        compose
            .onNode(hasText("Sin conexión").and(hasText("Datos de las 10:16")))
            .assertIsDisplayed()
            .assert(announces(LiveRegionMode.Polite))
    }

    @Test
    fun `sin internet es una cinta amarilla con rayas grafito, de lado a lado`() {
        show { OfflineBanner(Modifier.testTag("cinta"), detail = "Datos de las 10:16") }
        val drawing = compose.onNodeWithTag("cinta").drawing()
        val (yellow, graphite) = TechstoreColors.Offline
        assertEquals(yellow, drawing.at(x = 0.dp, y = 0.dp))
        assertTrue(drawing.lineFromBottom(4.dp).containsAll(setOf(yellow, graphite)))
        assertEquals(setOf(yellow), drawing.lineFromBottom(10.dp))
    }

    @Test
    fun `el dibujo de un error va en rojo entero`() {
        show { StateMessage(TechstoreIcon.Offline, "No se pudo cargar", "", Modifier.testTag("error"), true) {} }
        val drawing = compose.onNodeWithTag("error").drawing()
        // El círculo mide 112 dp, va centrado y empieza a 48 dp del borde
        assertEquals(TechstoreColors.Past.container, drawing.at(x = 206.dp, y = 54.dp))
    }

    @Test
    fun `con la letra al doble, Reintentar sigue a la vista`() {
        show {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                ErrorState("No se pudieron cargar tus datos", "Vuelve a intentarlo.", onRetry = {}, code = "4bf92f35")
            }
        }
        compose.onNodeWithText("Reintentar").assertIsDisplayed()
    }
}
