package com.techstore.core.designsystem.component

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier

/** Al aparecer, o cuando cambia [content], la pantalla se desliza hasta mostrarlo entero. */
@Composable
internal fun Modifier.scrollIntoView(content: Any): Modifier {
    val place = remember { BringIntoViewRequester() }
    LaunchedEffect(content) {
        // Recién en el siguiente cuadro tiene su lugar en la pantalla
        withFrameNanos {}
        place.bringIntoView()
    }
    return bringIntoViewRequester(place)
}
