package com.techstore.feature.session

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.techstore.core.designsystem.component.OfflineBanner
import com.techstore.core.designsystem.component.TechstoreButton
import com.techstore.core.designsystem.theme.Spacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Hora de la tienda, aunque el equipo esté en otra zona
private val limaTime =
    DateTimeFormatter
        .ofPattern(
            "d 'de' MMMM, HH:mm",
            Locale.forLanguageTag("es-PE"),
        ).withZone(ZoneId.of("America/Lima"))

/** De cuándo son los datos que se ven y por qué no son los últimos. Va pegado al encabezado. */
@Composable
internal fun StaleBanner(stale: Stale) {
    if (stale.problem == Problem.Slow) return
    val time = savedAt(stale)
    val code = (stale.problem as? Problem.Failed)?.code
    val detail = if (code == null) time else stringResource(R.string.saved_at_with_code, time, code)
    OfflineBanner(heading = headingOf(stale.problem), detail = detail)
}

/** Volver a intentarlo o, si el servidor tarda, la espera. */
@Composable
internal fun StaleAction(
    stale: Stale,
    onRetry: () -> Unit,
) {
    val modifier = Modifier.padding(horizontal = Spacing.Xl)
    if (stale.problem == Problem.Slow) {
        Text(
            text = stringResource(R.string.updating, savedAt(stale)),
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    } else {
        // Sin conexión también: Android puede no reconocer una red que sí llega al servidor
        TechstoreButton(stringResource(R.string.retry_action), onRetry, modifier)
    }
}

@Composable
private fun savedAt(stale: Stale) = stringResource(R.string.saved_at, limaTime.format(stale.updatedAt))

@Composable
internal fun headingOf(problem: Problem): String =
    stringResource(
        when (problem) {
            Problem.Offline -> R.string.offline_heading
            Problem.Unreachable, Problem.Slow -> R.string.unreachable_heading
            is Problem.Failed -> R.string.unexpected_heading
        },
    )
