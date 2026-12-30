package com.techstore.core.designsystem.component

import androidx.compose.material3.Text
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
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class StepScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun show(content: @Composable () -> Unit) = compose.setContent { TechstoreTheme(content) }

    @Test
    fun `dice de qué equipo se trata y anuncia el título`() {
        show { StepScreen("Falta que lo aprueben", "Dile estas palabras.", footer = {}, device = "Caja 3, Centro") }
        compose.onNodeWithText("Tech Solutions").assertIsDisplayed()
        compose.onNodeWithText("Caja 3, Centro").assertIsDisplayed()
        compose.onNodeWithText("Falta que lo aprueben").assert(isHeading()).assert(polite)
    }

    @Test
    fun `con la letra al doble el botón sigue a la vista y el contenido se desliza`() {
        show {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                StepScreen(
                    heading = "Este equipo ya no tiene acceso",
                    message = "Para usarlo otra vez, pide un código nuevo al administrador.",
                    footer = { TechstoreButton("Registrar de nuevo", onClick = {}) },
                ) { Text("Al final") }
            }
        }
        compose.onNodeWithText("Registrar de nuevo").assertIsDisplayed()
        compose.onNodeWithText("Al final").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w640dp-h300dp-land")
    fun `con poco alto el botón baja con el contenido y no lo tapa`() {
        show {
            StepScreen("Título", "Mensaje", footer = { TechstoreButton("Seguir", onClick = {}) }) { Text("Contenido") }
        }
        compose.onNodeWithText("Contenido").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Seguir").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `el aviso se anuncia y su marca va en ámbar`() {
        show { WarningNotice("No hay internet.", Modifier.testTag("aviso")) }
        compose.onNodeWithText("No hay internet.").assert(polite)
        // El borde de arriba, lejos de las esquinas
        assertEquals(TechstoreColors.Upcoming.container, compose.onNodeWithTag("aviso").drawing().at(206.dp, 1.dp))
    }

    @Test
    fun `la regla de tiempo llena lo que ya pasó`() {
        show { TimeRuler(total = 15, spent = 4, Modifier.testTag("regla")) }
        val drawing = compose.onNodeWithTag("regla").drawing()
        // 412 dp de ancho: 4 de 15 llegan a 110. Entre marcas, para no leer una
        assertEquals(TechstoreColors.Header.container, drawing.at(x = 40.dp, y = 16.dp))
        assertEquals(TechstoreColors.TimeTrack, drawing.at(x = 260.dp, y = 16.dp))
    }
}
