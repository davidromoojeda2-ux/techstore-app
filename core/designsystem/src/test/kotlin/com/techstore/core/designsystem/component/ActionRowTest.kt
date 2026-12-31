package com.techstore.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
class ActionRowTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(content: @Composable () -> Unit) = compose.setContent { TechstoreTheme(content) }

    @Test
    fun `toda la fila se toca y TalkBack la lee como botón`() {
        var clicks = 0
        show { ActionRow("Cambiar contraseña", onClick = { clicks++ }) }
        compose
            .onNodeWithText("Cambiar contraseña")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `apagada dice por qué y no hace nada`() {
        var clicks = 0
        show { ActionRow("Cambiar contraseña", { clicks++ }, detail = "Necesitas internet", enabled = false) }
        compose
            .onNode(hasText("Cambiar contraseña").and(hasText("Necesitas internet")))
            .assertIsNotEnabled()
            .performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun `el aviso de algo hecho se anuncia y va en grafito profundo`() {
        show { DoneNotice("Contraseña guardada.", Modifier.testTag("aviso")) }
        compose
            .onNodeWithText("Contraseña guardada.")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        val drawing = compose.onNodeWithTag("aviso").drawing()
        assertEquals(TechstoreColors.Done.container, drawing.at(300.dp, 30.dp))
    }
}
