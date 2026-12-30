package com.techstore.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyChild
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CodeFieldTest {
    @get:Rule
    val compose = createComposeRule()

    private var code by mutableStateOf("")

    private fun show(enabled: Boolean = true) =
        compose.setContent {
            TechstoreTheme {
                Column {
                    CodeField(
                        code = code,
                        onCodeChange = { code = it.uppercase().take(LENGTH) },
                        length = LENGTH,
                        label = LABEL,
                        rule = RULE,
                        enabled = enabled,
                    )
                }
            }
        }

    private fun field() = compose.onNodeWithContentDescription(LABEL)

    private val hasError = SemanticsMatcher.expectValue(SemanticsProperties.Error, RULE)

    @Test
    fun `se escribe y se pega de una vez, con su nombre para TalkBack`() {
        show()
        field().performTextInput("k7m492qx")
        assertEquals("K7M492QX", code)
        "K7M492QX".forEachIndexed { cell, letter ->
            compose.onNodeWithTag("casilla-$cell", useUnmergedTree = true).assert(hasAnyChild(hasText("$letter")))
        }
    }

    @Test
    fun `al dejarlo incompleto dice qué falta, y al completarlo se quita`() {
        show()
        compose.onNodeWithText(RULE).assertDoesNotExist()
        field().performTextInput("K7M")
        compose.onNodeWithText(RULE).assertDoesNotExist()
        field().performImeAction()
        compose.onNodeWithText(RULE).assertIsDisplayed()
        field().assert(hasError)

        field().performTextReplacement("K7M492QX")
        compose.onNodeWithText(RULE).assertDoesNotExist()
    }

    @Test
    fun `pasar por él sin escribir no lo marca`() {
        show()
        field().performClick()
        field().performImeAction()
        compose.onNodeWithText(RULE).assertDoesNotExist()
    }

    @Test
    fun `mientras se envía no se puede cambiar`() {
        show(enabled = false)
        field().assertIsNotEnabled()
    }

    @Test
    fun `las casillas se tocan bien y llenan el ancho`() {
        show()
        val first = compose.onNodeWithTag("casilla-0", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val last = compose.onNodeWithTag("casilla-7", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("Alto ${first.height}", first.height >= 48.dp)
        assertTrue("Ancho ${first.width}", first.width > 36.dp)
        assertEquals(0.dp, first.left)
        assertTrue("Termina en ${last.right}", last.right > 410.dp)
    }

    private companion object {
        const val LENGTH = 8
        const val LABEL = "Código de registro, 8 letras y números"
        const val RULE = "Escribe las 8 letras y números del código."
    }
}
