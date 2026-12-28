package com.techstore.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.core.designsystem.theme.Tone
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StatusBadgeTest {
    @get:Rule
    val compose = createComposeRule()

    private fun check(
        status: Status,
        text: String,
        tone: Tone,
    ) {
        compose.setContent { TechstoreTheme { StatusBadge(text, status, Modifier.testTag("estado")) } }
        compose.onNodeWithText(text).assertIsDisplayed()
        assertEquals(tone.container, compose.onNodeWithTag("estado").drawing().at(x = 6.dp, y = 18.dp))
    }

    @Test
    fun `lo que ya pasó va en rojo con su palabra`() = check(Status.Past, "Vencida", TechstoreColors.Past)

    @Test
    fun `lo que está por pasar va en ámbar con su palabra`() =
        check(Status.Upcoming, "Vence hoy", TechstoreColors.Upcoming)

    @Test
    fun `lo terminado va en verde con su palabra`() = check(Status.Done, "Pagado", TechstoreColors.Settled)

    @Test
    fun `lo normal va en gris con su palabra`() = check(Status.Normal, "Vigente", TechstoreColors.Normal)
}
