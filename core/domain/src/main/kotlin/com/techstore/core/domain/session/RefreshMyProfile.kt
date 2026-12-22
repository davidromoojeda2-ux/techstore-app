package com.techstore.core.domain.session

/** Actualiza el perfil. Si la persona ya no tiene acceso, borra todo; si su sesión venció, solo la termina. */
class RefreshMyProfile(
    private val profiles: ProfileRepository,
    private val sessions: SessionRepository,
) {
    suspend operator fun invoke(): RefreshResult {
        val result = profiles.refresh()
        when (result) {
            RefreshResult.NoAccess -> sessions.signOut()
            RefreshResult.SignedOut -> sessions.forget()
            else -> Unit
        }
        return result
    }
}
