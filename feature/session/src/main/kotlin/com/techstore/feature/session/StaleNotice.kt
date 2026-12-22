package com.techstore.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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

/** De cuándo son los datos que se ven y por qué no son los últimos. */
@Composable
internal fun StaleNotice(
    stale: Stale,
    onRetry: () -> Unit,
) {
    val time = stringResource(R.string.saved_at, limaTime.format(stale.updatedAt))
    val modifier = Modifier.padding(start = Spacing.Xl, top = Spacing.Lg, end = Spacing.Xl)
    if (stale.problem == Problem.Slow) {
        Text(
            text = stringResource(R.string.updating, time),
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
        return
    }
    val code = (stale.problem as? Problem.Failed)?.code
    val detail = if (code == null) time else stringResource(R.string.saved_at_with_code, time, code)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.Md),
    ) {
        OfflineBanner(heading = headingOf(stale.problem), detail = detail)
        // Sin conexión también: Android puede no reconocer una red que sí llega al servidor
        TechstoreButton(stringResource(R.string.retry_action), onRetry)
    }
}

@Composable
internal fun headingOf(problem: Problem): String =
    stringResource(
        when (problem) {
            Problem.Offline -> R.string.offline_heading
            Problem.Unreachable, Problem.Slow -> R.string.unreachable_heading
            is Problem.Failed -> R.string.unexpected_heading
        },
    )
