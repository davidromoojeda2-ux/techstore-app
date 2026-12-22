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

    /** El servidor tarda: ya hay que decir de cuándo son los datos que se ven. */
    fun slow() = copy(problem = problem ?: Problem.Slow)

    // Si el servidor respondió, lo que diga Android sobre la conexión ya no importa
    fun finished(result: RefreshResult) =
        copy(
            refreshing = false,
            problem =
                when (result) {
                    is RefreshResult.Failed -> Problem.Failed(result.code)
                    RefreshResult.Unreachable -> if (online) Problem.Unreachable else Problem.Offline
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
