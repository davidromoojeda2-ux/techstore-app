package com.techstore.core.designsystem.component

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ButtonTest {
    @get:Rule
    val compose = createComposeRule()

    private var clicks = 0

    private fun show(
        enabled: Boolean = true,
        variant: ButtonVariant = ButtonVariant.Primary,
    ) = compose.setContent {
        TechstoreTheme {
            TechstoreButton("Iniciar sesión", onClick = { clicks++ }, variant = variant, enabled = enabled)
        }
    }

    private fun color() = compose.onNodeWithText("Iniciar sesión").drawing().at(x = 6.dp, y = 28.dp)

    @Test
    fun `avisa del toque y TalkBack lo lee como botón`() {
        show()
        compose
            .onNodeWithText("Iniciar sesión")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `mide 48 dp o más`() {
        show()
        compose.onNodeWithText("Iniciar sesión").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `solo el que cobra o paga va en verde`() {
        show(variant = ButtonVariant.Pay)
        assertEquals(TechstoreColors.Settled.container, color())
    }

    @Test
    fun `la acción principal va en grafito`() {
        show()
        assertEquals(TechstoreColors.Header.container, color())
    }

    @Test
    fun `deshabilitado no responde`() {
        show(enabled = false)
        compose.onNodeWithText("Iniciar sesión").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }
}
