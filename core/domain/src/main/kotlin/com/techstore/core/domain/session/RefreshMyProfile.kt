package com.techstore.core.domain.session

/** Lee el perfil. Si la persona ya no puede verlo, borra su sesión del equipo. */
class LoadMyProfile(
    private val profiles: ProfileRepository,
    private val sessions: SessionRepository,
) {
    suspend operator fun invoke(): ProfileResult {
        val result = profiles.load()
        if (result == ProfileResult.NoAccess || result == ProfileResult.SignedOut) sessions.forget()
        return result
    }
}
