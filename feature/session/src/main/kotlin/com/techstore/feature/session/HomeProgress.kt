package com.techstore.feature.session

import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SavedProfile

/** Cómo va la actualización de los datos de Inicio. */
internal data class HomeProgress(
    private val online: Boolean = true,
    private val refreshing: Boolean = true,
    private val problem: Problem? = null,
) {
    // Al volver la conexión el aviso sigue hasta tener datos nuevos (H1-E11)
    fun connection(online: Boolean) = copy(online = online, problem = if (online) problem else Problem.Offline)

    fun started() = copy(refreshing = true)

    fun finished(result: RefreshResult) =
        copy(
            refreshing = false,
            problem =
                when {
                    !online -> Problem.Offline
                    result is RefreshResult.Failed -> Problem.Failed(result.code)
                    result == RefreshResult.Unreachable -> Problem.Unreachable
                    else -> null
                },
        )

    fun contentOf(saved: SavedProfile?): HomeContent =
        when {
            saved != null -> HomeContent.Ready(saved.profile, problem?.let { Stale(saved.updatedAt, it) })
            problem == null || (refreshing && problem != Problem.Offline) -> HomeContent.Loading
            else -> HomeContent.Missing(problem)
        }
}
