package com.techstore.feature.session

import com.techstore.core.domain.session.MyProfile
import java.time.Instant

sealed interface SessionUiState {
    /** Todavía no se sabe si el equipo guarda una sesión. */
    data object Checking : SessionUiState

    data class Welcome(
        val notice: Notice? = null,
        /** Se está abriendo la página de ingreso o esperando a que la persona termine. */
        val opening: Boolean = false,
    ) : SessionUiState

    data class Home(
        val content: HomeContent,
    ) : SessionUiState
}

/** Por qué no pudo entrar. */
enum class Notice { NoConnection, Unavailable, Failed, NoAccess, Expired }

sealed interface HomeContent {
    data object Loading : HomeContent

    /** @param stale null si los datos están al día. */
    data class Ready(
        val profile: MyProfile,
        val stale: Stale? = null,
    ) : HomeContent

    /** No hay datos guardados que mostrar. */
    data class Missing(
        val problem: Problem,
    ) : HomeContent
}

/** Los datos son los guardados en [updatedAt] y no se pudieron actualizar. */
data class Stale(
    val updatedAt: Instant,
    val problem: Problem,
)

sealed interface Problem {
    data object Offline : Problem

    /** El servidor tarda en responder. */
    data object Slow : Problem

    /** Hay conexión, pero el servidor no responde. */
    data object Unreachable : Problem

    /** @param code el que la persona da al equipo (H1-E25). */
    data class Failed(
        val code: String?,
    ) : Problem
}

/** Lo que la persona puede hacer en Inicio. */
internal class HomeActions(
    val onRetry: () -> Unit,
    val onAccount: () -> Unit,
    val onSignOut: () -> Unit,
)
