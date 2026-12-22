package com.techstore.feature.session

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.techstore.core.designsystem.component.TechstoreButton
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreTheme

/** Pantalla inicial (`app-acceso.html`): qué hacer o qué pasó arriba, y el botón al pie. */
@Composable
internal fun WelcomeScreen(
    state: SessionUiState.Welcome,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = textsOf(state.notice)
    Column(modifier.padding(Spacing.Xl)) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.Md),
        ) {
            Text(
                text = stringResource(R.string.session_brand),
                modifier = Modifier.padding(bottom = Spacing.Xxl),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(texts.heading),
                modifier =
                    Modifier.semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    },
                style = MaterialTheme.typography.displayMedium,
            )
            Text(
                text = stringResource(texts.message),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        TechstoreButton(
            text = stringResource(if (state.opening) R.string.sign_in_opening else texts.action),
            onClick = onSignIn,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.Lg),
            enabled = !state.opening,
        )
    }
}

private class WelcomeTexts(
    @param:StringRes val heading: Int,
    @param:StringRes val message: Int,
    @param:StringRes val action: Int,
)

private fun textsOf(notice: Notice?) =
    when (notice) {
        null -> {
            WelcomeTexts(R.string.sign_in_heading, R.string.sign_in_message, R.string.sign_in_action)
        }

        Notice.NoConnection -> {
            WelcomeTexts(R.string.no_connection_heading, R.string.no_connection_message, R.string.retry_action)
        }

        Notice.Unavailable -> {
            WelcomeTexts(R.string.unavailable_heading, R.string.unavailable_message, R.string.retry_action)
        }

        Notice.Failed -> {
            WelcomeTexts(R.string.failed_heading, R.string.failed_message, R.string.sign_in_again_action)
        }

        Notice.Expired -> {
            WelcomeTexts(R.string.expired_heading, R.string.expired_message, R.string.sign_in_again_action)
        }

        Notice.NoAccess -> {
            WelcomeTexts(R.string.no_access_heading, R.string.no_access_message, R.string.other_account_action)
        }
    }

@Preview(showBackground = true)
@Composable
private fun WelcomeScreenPreview() {
    TechstoreTheme { WelcomeScreen(SessionUiState.Welcome(), onSignIn = {}) }
}
