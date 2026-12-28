package com.techstore.core.designsystem.component

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.view.WindowCompat
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme

/**
 * Pantalla de un módulo: la barra de estado y el título son un solo bloque grafito.
 *
 * El título se desplaza con el contenido, porque un nombre largo con la letra al doble taparía lo demás.
 *
 * @param banner lo que va pegado al encabezado, de lado a lado, como [OfflineBanner].
 * @param footer lo que queda siempre a la vista, al pie.
 */
@Composable
fun HeaderScreen(
    title: String,
    modifier: Modifier = Modifier,
    banner: @Composable () -> Unit = {},
    footer: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val (container, onContainer) = TechstoreColors.Header
    val insets = WindowInsets.safeDrawing
    val sides = Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal))
    WhiteStatusBarIcons()
    Column(modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxWidth().background(container).windowInsetsTopHeight(insets))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                text = title,
                modifier =
                    Modifier
                        .semantics { heading() }
                        .fillMaxWidth()
                        .background(container)
                        .then(sides)
                        .padding(horizontal = Spacing.Xl, vertical = Spacing.Lg),
                color = onContainer,
                style = MaterialTheme.typography.headlineLarge,
            )
            banner()
            Column(sides.padding(top = Spacing.Lg), content = content)
        }
        Box(Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
            footer()
        }
    }
}

/** La hora y la batería, en blanco mientras tengan el encabezado detrás. El resto de la app va con fondo claro. */
@Composable
private fun WhiteStatusBarIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        // Sin ventana en la vista previa
        val bars = (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        bars?.isAppearanceLightStatusBars = false
        onDispose { bars?.isAppearanceLightStatusBars = true }
    }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun HeaderScreenPreview() {
    TechstoreTheme {
        HeaderScreen("Inventario", banner = { OfflineBanner(detail = "Datos de las 10:16") }) {
            DrawingRow(TechstoreIcon.Store, "Miraflores")
        }
    }
}
