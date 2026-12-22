package com.techstore.core.domain.session

fun interface ProfileRepository {
    suspend fun load(): ProfileResult
}

sealed interface ProfileResult {
    data class Loaded(
        val profile: MyProfile,
    ) : ProfileResult

    /** La persona no está en el ERP o está desactivada. */
    data object NoAccess : ProfileResult

    /** La sesión venció o el servidor la cerró: hay que ingresar otra vez. */
    data object SignedOut : ProfileResult

    data object Unreachable : ProfileResult

    /** @param code el que la persona da al equipo (H1-E25). */
    data class Failed(
        val code: String?,
    ) : ProfileResult
}
