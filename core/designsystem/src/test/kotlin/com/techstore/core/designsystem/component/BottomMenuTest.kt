package com.techstore.core.designsystem.component

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BottomMenuTest {
    @get:Rule
    val compose = createComposeRule()

    private val names = listOf("Vender", "Leads", "Inventario", "Garantías", "Comisiones", "Asistencia")
    private val modules = names.map { MenuModule(TechstoreIcon.Store, it) }
    private val opened = mutableListOf<String>()

    private val openModule get() = compose.onNodeWithText("Inventario")

    private fun show(fontScale: Float = 1f) =
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TechstoreTheme { BottomMenu(modules, open = modules[2], onOpen = { opened += it.name }) }
            }
        }

    @Test
    fun `el módulo abierto es una píldora amarilla de 48 dp con su nombre`() {
        show()
        openModule.assertIsDisplayed().assertIsSelected().assertHeightIsEqualTo(48.dp)
        assertEquals(TechstoreColors.OpenModule.container, openModule.drawing().at(x = 6.dp, y = 24.dp))
    }

    @Test
    fun `los demás van solo con su dibujo y TalkBack lee su nombre`() {
        show()
        compose.onNodeWithText("Vender").assertDoesNotExist()
        compose
            .onNodeWithContentDescription("Vender")
            .assertIsNotSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
    }

    @Test
    fun `tocar un módulo lo abre`() {
        show()
        compose.onNodeWithContentDescription("Leads").performClick()
        assertEquals(listOf("Leads"), opened)
    }

    @Test
    fun `con la letra al doble todos siguen a la vista y miden 48 dp`() {
        show(fontScale = 2f)
        openModule.assertIsDisplayed()
        (names - "Inventario").forEach {
            compose
                .onNodeWithContentDescription(it)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
    }
}
