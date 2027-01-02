package com.techstore.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.techstore.core.designsystem.component.ButtonVariant
import com.techstore.core.designsystem.component.DrawingRow
import com.techstore.core.designsystem.component.EmptyState
import com.techstore.core.designsystem.component.ErrorState
import com.techstore.core.designsystem.component.HeaderScreen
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
    val stale = (content as? HomeContent.Ready)?.stale
    HeaderScreen(
        title =
            if (content is HomeContent.Ready) {
                stringResource(R.string.home_greeting, content.profile.displayName)
            } else {
                stringResource(R.string.home_title)
            },
        modifier = modifier,
        banner = { if (stale != null) StaleBanner(stale) },
        footer = {
            Column(Modifier.padding(Spacing.Xl), Arrangement.spacedBy(Spacing.Md)) {
                listOf(
                    R.string.account_action to actions.onAccount,
                    R.string.sign_out_action to actions.onSignOut,
                ).forEach { (text, onClick) ->
                    TechstoreButton(stringResource(text), onClick, Modifier.fillMaxWidth(), ButtonVariant.Secondary)
                }
            }
        },
    ) {
        if (stale != null) StaleAction(stale, actions.onRetry)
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
    Text(
        text = stringResource(R.string.home_branches),
        modifier = Modifier.padding(horizontal = Spacing.Xl, vertical = Spacing.Lg).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
    branches.forEach { branch ->
        HorizontalDivider()
        DrawingRow(TechstoreIcon.Store, branch.name)
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    val profile = MyProfile("Ana Torres", listOf(Branch("1", "Miraflores"), Branch("2", "San Isidro")))
    val stale = Stale(Instant.parse("2027-01-20T15:16:00Z"), Problem.Offline)
    TechstoreTheme { HomeScreen(HomeContent.Ready(profile, stale), HomeActions({}, {}, {})) }
}
