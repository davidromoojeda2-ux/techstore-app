package com.techstore.feature.session

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techstore.core.designsystem.component.LoadingState
import com.techstore.core.designsystem.theme.Spacing

/** Entrada de la feature: ingreso o Inicio, según la sesión de este equipo. */
@Composable
fun SessionRoute(viewModel: SessionViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, viewModel) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.whileVisible() }
    }
    SessionScreen(state, HomeActions(viewModel::retry, viewModel::signOut), onSignIn = viewModel::signIn)
}

@Composable
internal fun SessionScreen(
    state: SessionUiState,
    home: HomeActions,
    onSignIn: () -> Unit,
) {
    // Inicio llega hasta los bordes: su encabezado pasa por detrás de la barra de estado
    val modifier = Modifier.fillMaxSize().safeDrawingPadding()
    when (state) {
        SessionUiState.Checking -> {
            LoadingState(stringResource(R.string.session_checking), modifier.padding(top = Spacing.Xxxl))
        }

        is SessionUiState.Welcome -> {
            WelcomeScreen(state, onSignIn, modifier)
        }

        is SessionUiState.Home -> {
            HomeScreen(state.content, home)
        }
    }
}
