package com.techstore.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
    Column(
        modifier = Modifier.padding(start = Spacing.Xl, top = Spacing.Lg, end = Spacing.Xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.Md),
    ) {
        OfflineBanner(heading = headingOf(stale.problem), detail = detailOf(stale))
        // Sin conexión no hace falta: se actualiza solo cuando vuelve
        if (stale.problem != Problem.Offline) TechstoreButton(stringResource(R.string.retry_action), onRetry)
    }
}

@Composable
private fun detailOf(stale: Stale): String {
    val time = stringResource(R.string.saved_at, limaTime.format(stale.updatedAt))
    val code = (stale.problem as? Problem.Failed)?.code ?: return time
    return stringResource(R.string.saved_at_with_code, time, code)
}

@Composable
internal fun headingOf(problem: Problem): String =
    stringResource(
        when (problem) {
            Problem.Offline -> R.string.offline_heading
            Problem.Unreachable -> R.string.unreachable_heading
            is Problem.Failed -> R.string.unexpected_heading
        },
    )
