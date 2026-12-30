package com.techstore.core.designsystem.component

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThreeWordsTest {
    @get:Rule
    val compose = createComposeRule()

    private val words = listOf("carreta", "lente", "arte")

    @Test
    fun `TalkBack las lee juntas y en su orden`() {
        compose.setContent { TechstoreTheme { ThreeWords(words) } }
        compose.onNode(hasText("carreta").and(hasText("lente")).and(hasText("arte"))).assertIsDisplayed()
        val tops =
            words.map {
                compose
                    .onNodeWithText(it, useUnmergedTree = true)
                    .getUnclippedBoundsInRoot()
                    .top.value
            }
        assertTrue("Orden $tops", tops == tops.sorted() && tops.toSet().size == words.size)
    }

    @Test
    fun `con la letra al doble siguen completas`() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                TechstoreTheme { ThreeWords(words) }
            }
        }
        words.forEach { compose.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed() }
    }
}
