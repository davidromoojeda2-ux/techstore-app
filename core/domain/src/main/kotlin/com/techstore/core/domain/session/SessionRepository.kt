package com.techstore.core.domain.session

import kotlinx.coroutines.flow.Flow

/** La sesión de este equipo. Sobrevive al cierre de la app (H1-E9). */
interface SessionRepository {
    val state: Flow<SessionState>

    /** Abre la página de ingreso y espera a que la persona termine o la cierre. */
    suspend fun signIn(): SignInResult

    /** Borra la sesión guardada en el equipo. */
    suspend fun forget()
}

enum class SessionState { SignedOut, SignedIn }

enum class SignInResult {
    SignedIn,

    /** La persona cerró la página de ingreso (H1-E8). */
    Cancelled,

    /** El equipo no tiene conexión (H1-E12). */
    NoConnection,

    /** Hay conexión, pero el servicio de ingreso no responde. */
    Unavailable,
    Failed,
}
