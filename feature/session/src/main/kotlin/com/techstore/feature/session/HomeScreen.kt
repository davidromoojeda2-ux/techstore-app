package com.techstore.feature.session

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.techstore.core.designsystem.component.ButtonVariant
import com.techstore.core.designsystem.component.DrawingRow
import com.techstore.core.designsystem.component.EmptyState
import com.techstore.core.designsystem.component.ErrorState
import com.techstore.core.designsystem.component.LoadingState
import com.techstore.core.designsystem.component.TechstoreButton
import com.techstore.core.designsystem.component.TechstoreIcon
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.core.domain.session.Branch
import com.techstore.core.domain.session.MyProfile
import java.time.Instant

@Composable
internal fun HomeScreen(
    content: HomeContent,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            (content as? HomeContent.Ready)?.stale?.let { StaleNotice(it, actions.onRetry) }
            val title =
                if (content is HomeContent.Ready) {
                    stringResource(R.string.home_greeting, content.profile.displayName)
                } else {
                    stringResource(R.string.home_title)
                }
            Heading(title, MaterialTheme.typography.headlineLarge)
            when (content) {
                HomeContent.Loading -> {
                    LoadingState(stringResource(R.string.home_loading))
                }

                is HomeContent.Ready -> {
                    Branches(content.profile.branches)
                }

                is HomeContent.Missing -> {
                    Missing(content.problem, actions.onRetry)
                }
            }
        }
        TechstoreButton(
            text = stringResource(R.string.sign_out_action),
            onClick = actions.onSignOut,
            modifier = Modifier.fillMaxWidth().padding(Spacing.Xl),
            variant = ButtonVariant.Secondary,
        )
    }
}

@Composable
private fun Missing(
    problem: Problem,
    onRetry: () -> Unit,
) {
    val code = (problem as? Problem.Failed)?.code
    val message =
        when (problem) {
            Problem.Offline -> R.string.offline_message
            Problem.Unreachable, Problem.Slow -> R.string.unreachable_message
            is Problem.Failed -> if (code != null) R.string.unexpected_code_message else R.string.unexpected_message
        }
    ErrorState(headingOf(problem), stringResource(message), onRetry, code = code)
}

@Composable
private fun Branches(branches: List<Branch>) {
    if (branches.isEmpty()) {
        EmptyState(
            icon = TechstoreIcon.Store,
            heading = stringResource(R.string.no_branches_heading),
            message = stringResource(R.string.no_branches_message),
        )
        return
    }
    Heading(stringResource(R.string.home_branches), MaterialTheme.typography.titleMedium)
    branches.forEach { branch ->
        HorizontalDivider()
        DrawingRow(TechstoreIcon.Store, branch.name)
    }
}

@Composable
private fun Heading(
    text: String,
    style: TextStyle,
) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = Spacing.Xl, vertical = Spacing.Lg).semantics { heading() },
        style = style,
    )
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    val profile = MyProfile("Ana Torres", listOf(Branch("1", "Miraflores"), Branch("2", "San Isidro")))
    val stale = Stale(Instant.parse("2027-01-20T15:16:00Z"), Problem.Offline)
    TechstoreTheme { HomeScreen(HomeContent.Ready(profile, stale), HomeActions({}, {})) }
}
