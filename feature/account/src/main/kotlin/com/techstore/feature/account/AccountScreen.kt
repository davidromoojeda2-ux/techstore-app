package com.techstore.feature.account

import android.icu.text.ListFormatter
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techstore.core.designsystem.component.ActionRow
import com.techstore.core.designsystem.component.ButtonVariant
import com.techstore.core.designsystem.component.DoneNotice
import com.techstore.core.designsystem.component.StepScreen
import com.techstore.core.designsystem.component.TechstoreButton
import com.techstore.core.designsystem.component.WarningNotice
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.core.domain.session.AssignedProfile
import com.techstore.core.domain.session.MyProfile
import java.util.Locale

/** Entrada de la feature. Quien la abre decide a dónde se vuelve y cómo se cierra la sesión. */
@Composable
fun AccountRoute(
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: AccountViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler {
        viewModel.dismiss()
        onBack()
    }
    AccountScreen(state, AccountActions(viewModel::changePassword, viewModel::confirm, onSignOut))
}

/** Mi cuenta (`app-acceso.html`). El PIN y la huella llegan con el ingreso por PIN. */
@Composable
internal fun AccountScreen(
    state: AccountUiState,
    actions: AccountActions,
) {
    StepScreen(
        heading = stringResource(R.string.account_heading),
        message = state.profile?.let { personOf(it) }.orEmpty(),
        footer = { Footer(state.notice, actions) },
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        device = state.device?.let { stringResource(R.string.account_device, it.name, it.branchName) },
    ) {
        ActionRow(
            text = stringResource(R.string.change_password),
            onClick = actions.onChangePassword,
            detail =
                when {
                    state.changing -> stringResource(R.string.changing_password)
                    !state.online -> stringResource(R.string.needs_internet)
                    else -> null
                },
            enabled = state.online && !state.changing,
        )
        if (state.notice != null && state.notice != Notice.Saved) WarningNotice(stringResource(textOf(state.notice)))
    }
}

@Composable
private fun ColumnScope.Footer(
    notice: Notice?,
    actions: AccountActions,
) {
    if (notice == Notice.Saved) DoneNotice(stringResource(textOf(notice)))
    if (notice == Notice.Unconfirmed) {
        TechstoreButton(stringResource(R.string.retry_action), actions.onConfirm, Modifier.fillMaxWidth())
    }
    TechstoreButton(
        text = stringResource(R.string.sign_out_action),
        onClick = actions.onSignOut,
        modifier = Modifier.fillMaxWidth(),
        variant = ButtonVariant.Secondary,
    )
}

@StringRes
private fun textOf(notice: Notice) =
    when (notice) {
        Notice.Saved -> R.string.password_saved
        Notice.OtherPerson -> R.string.other_person
        Notice.NoConnection -> R.string.no_connection
        Notice.Unavailable -> R.string.unavailable
        Notice.Failed -> R.string.failed
        Notice.Unconfirmed -> R.string.unconfirmed
    }

/** «Diego Ramos, cajero en Centro». Con varios perfiles, uno por línea debajo del nombre. */
@Composable
private fun personOf(person: MyProfile): String {
    val profiles = person.profiles.orEmpty().map { placeOf(it) }
    return when (profiles.size) {
        0 -> person.displayName
        1 -> stringResource(R.string.person_with_profile, person.displayName, lowerFirst(profiles.single()))
        else -> (listOf(person.displayName) + profiles).joinToString("\n")
    }
}

@Composable
private fun placeOf(profile: AssignedProfile): String =
    when {
        profile.allBranches -> stringResource(R.string.profile_everywhere, profile.name)
        profile.branches.isEmpty() -> profile.name
        else -> stringResource(R.string.profile_in, profile.name, Branches.format(profile.branches))
    }

/** «Centro y Miraflores», y «Centro e Ica». */
private val Branches = ListFormatter.getInstance(Locale.forLanguageTag("es-PE"))

/** A mitad de frase va en minúscula, salvo unas siglas. */
private fun lowerFirst(text: String) =
    if (text.getOrNull(1)?.isUpperCase() == true) text else text.replaceFirstChar { it.lowercaseChar() }

@Preview(showBackground = true)
@Composable
private fun AccountScreenPreview() {
    val cashier = AssignedProfile("Cajero", allBranches = false, branches = listOf("Centro"))
    val state = AccountUiState(MyProfile("Diego Ramos", emptyList(), listOf(cashier)), notice = Notice.Saved)
    TechstoreTheme { AccountScreen(state, AccountActions({}, {}, {})) }
}
