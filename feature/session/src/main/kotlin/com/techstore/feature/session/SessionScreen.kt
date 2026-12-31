package com.techstore.feature.session

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techstore.core.designsystem.component.LoadingState
import com.techstore.core.designsystem.theme.Spacing
import kotlinx.coroutines.flow.first

/**
 * Entrada de la feature: ingreso o Inicio, según la sesión de este equipo.
 *
 * @param account Mi cuenta, que es de otra feature: recibe cómo volver a Inicio y cómo cerrar la sesión.
 * @param open abre el ingreso sin otro toque: ya tocaron «Iniciar sesión» en la pantalla anterior.
 */
@Composable
fun SessionRoute(
    account: @Composable (onBack: () -> Unit, onSignOut: () -> Unit) -> Unit,
    viewModel: SessionViewModel = viewModel(),
    open: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, viewModel) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.whileVisible() }
    }
    var opening by rememberSaveable { mutableStateOf(open) }
    LaunchedEffect(viewModel) {
        if (opening) {
            // Hasta saber si hay sesión no se puede abrir; si la hay, no hace falta
            viewModel.state.first { it != SessionUiState.Checking }
            opening = false
            viewModel.signIn()
        }
    }
    var inAccount by rememberSaveable { mutableStateOf(false) }
    // La próxima persona que entre empieza en Inicio
    if (state is SessionUiState.Welcome) LaunchedEffect(Unit) { inAccount = false }
    if (inAccount && state is SessionUiState.Home) {
        account({ inAccount = false }, viewModel::signOut)
    } else {
        val home = HomeActions(viewModel::retry, onAccount = { inAccount = true }, viewModel::signOut)
        SessionScreen(state, home, onSignIn = viewModel::signIn)
    }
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
