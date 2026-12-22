package com.techstore.core.domain.session

/** Actualiza el perfil. Si la persona ya no puede verlo, borra su sesión del equipo. */
class RefreshMyProfile(
    private val profiles: ProfileRepository,
    private val sessions: SessionRepository,
) {
    suspend operator fun invoke(): RefreshResult {
        val result = profiles.refresh()
        if (result == RefreshResult.NoAccess || result == RefreshResult.SignedOut) sessions.forget()
        return result
    }
}
