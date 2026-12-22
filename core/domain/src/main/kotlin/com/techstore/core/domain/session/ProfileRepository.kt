package com.techstore.core.domain.session

import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Los datos de quien ingresó. Se leen siempre del equipo; el servidor solo los actualiza (ADR-005). */
interface ProfileRepository {
    /** Los últimos guardados de la persona que tiene la sesión, o null si todavía no hay. */
    val saved: Flow<SavedProfile?>

    /** Pide los datos al servidor y los guarda. */
    suspend fun refresh(): RefreshResult
}

data class SavedProfile(
    val profile: MyProfile,
    val updatedAt: Instant,
)

sealed interface RefreshResult {
    data object Updated : RefreshResult

    /** La persona no está en el ERP o está desactivada. */
    data object NoAccess : RefreshResult

    /** La sesión venció o el servidor la cerró: hay que ingresar otra vez. */
    data object SignedOut : RefreshResult

    data object Unreachable : RefreshResult

    /** @param code el que la persona da al equipo (H1-E25). */
    data class Failed(
        val code: String?,
    ) : RefreshResult
}
