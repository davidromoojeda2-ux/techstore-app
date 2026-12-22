package com.techstore.feature.session

import com.techstore.core.domain.session.MyProfile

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
enum class Notice { NoConnection, Unavailable, Failed, NoAccess }

sealed interface HomeContent {
    data object Loading : HomeContent

    data class Ready(
        val profile: MyProfile,
    ) : HomeContent

    data object Unreachable : HomeContent

    data class Failed(
        val code: String?,
    ) : HomeContent
}
