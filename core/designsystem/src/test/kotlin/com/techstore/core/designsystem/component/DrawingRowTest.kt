package com.techstore.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DrawingRowTest {
    @get:Rule
    val compose = createComposeRule()

    private val row get() = compose.onNodeWithTag("fila")

    // El cuadro empieza a 24 dp del borde
    private val inDrawing = 28.dp
    private val middle = 42.dp

    private fun show(selected: Boolean) =
        compose.setContent {
            TechstoreTheme { DrawingRow(TechstoreIcon.Store, "Miraflores", Modifier.testTag("fila"), selected) }
        }

    @Test
    fun `una fila muestra su nombre y su dibujo sobre gris claro`() {
        show(selected = false)
        compose.onNodeWithText("Miraflores").assertIsDisplayed()
        assertEquals(TechstoreColors.RowDrawing.container, row.drawing().at(inDrawing, middle))
    }

    @Test
    fun `solo la fila elegida lleva amarillo`() {
        show(selected = true)
        val drawing = row.drawing()
        assertEquals(TechstoreColors.SelectedDrawing.container, drawing.at(inDrawing, middle))
        assertEquals(TechstoreColors.Selected.container, drawing.at(4.dp, middle))
    }

    @Test
    fun `TalkBack dice cuál es la elegida`() {
        show(selected = true)
        row.assertIsSelected()
    }

    @Test
    fun `una fila que no se elige no anuncia nada de más`() {
        show(selected = false)
        row.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }
}
