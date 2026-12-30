package com.techstore.feature.session

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.techstore.core.designsystem.component.StepScreen
import com.techstore.core.designsystem.component.TechstoreButton
import com.techstore.core.designsystem.theme.TechstoreTheme

/** Pantalla inicial (`app-acceso.html`): qué hacer o qué pasó arriba, y el botón al pie. */
@Composable
internal fun WelcomeScreen(
    state: SessionUiState.Welcome,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = textsOf(state.notice)
    StepScreen(
        heading = stringResource(texts.heading),
        message = stringResource(texts.message),
        modifier = modifier,
        footer = {
            TechstoreButton(
                text = stringResource(if (state.opening) R.string.sign_in_opening else texts.action),
                onClick = onSignIn,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.opening,
            )
        },
    )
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
