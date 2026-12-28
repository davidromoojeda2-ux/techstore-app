package com.techstore.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val STATUS_BAR_DP = 40

@RunWith(AndroidJUnit4::class)
class HeaderScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val darkIcons
        get() =
            compose.runOnIdle {
                val window = compose.activity.window
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
            }

    /** Robolectric no tiene barra de estado: se le dice cuánto mide. */
    private fun addStatusBar() =
        compose.runOnIdle {
            val density = compose.activity.resources.displayMetrics.density
            val bars = Insets.of(0, (STATUS_BAR_DP * density).toInt(), 0, 0)
            val insets = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.systemBars(), bars).build()
            ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets)
        }

    @Test
    fun `el título y la barra de estado forman un solo bloque grafito`() {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            TechstoreTheme { HeaderScreen("Inventario", Modifier.testTag("pantalla")) { Text("Contenido") } }
        }
        addStatusBar()
        compose.onNodeWithText("Inventario").assert(isHeading())
        val drawing = compose.onNodeWithTag("pantalla").drawing()
        val graphite = TechstoreColors.Header.container
        // Toda la altura de la barra de estado y del título, por el borde izquierdo
        (0 until STATUS_BAR_DP + 60).forEach { assertEquals("a $it dp", graphite, drawing.at(2.dp, it.dp)) }
    }

    @Test
    fun `la hora se lee en blanco solo mientras el encabezado está detrás`() {
        var header by mutableStateOf(true)
        compose.setContent { TechstoreTheme { if (header) HeaderScreen("Inicio") {} } }
        assertFalse(darkIcons)
        header = false
        assertTrue(darkIcons)
    }

    @Test
    fun `con un nombre largo y la letra al doble se llega a todo`() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                TechstoreTheme {
                    HeaderScreen(
                        title = "Hola, María Fernanda de los Ángeles Quispe Huamán de Rodríguez Santa Cruz",
                        footer = { TechstoreButton("Cerrar sesión", onClick = {}) },
                    ) {
                        LoadingState("Cargando")
                        Text("Última sucursal")
                    }
                }
            }
        }
        compose.onNodeWithText("Cerrar sesión").assertIsDisplayed()
        compose.onNodeWithText("Última sucursal").performScrollTo().assertIsDisplayed()
    }
}
