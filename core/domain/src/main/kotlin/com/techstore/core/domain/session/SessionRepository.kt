package com.techstore.core.domain.session

import kotlinx.coroutines.flow.Flow

/** La sesión de este equipo. Sobrevive al cierre de la app (H1-E9). */
interface SessionRepository {
    val state: Flow<SessionState>

    /** Abre la página de ingreso y espera a que la persona termine o la cierre. */
    suspend fun signIn(): SignInResult

    /** Si ya pasaron las 12 h o alguien atrasó el reloj (H1-E17). Responde al instante. */
    fun isOver(): Boolean

    /** Termina la sesión en este equipo. Los datos quedan guardados y ocultos hasta que ingrese la misma persona. */
    suspend fun forget()

    /** Borra del equipo la sesión y los datos, con o sin conexión (H1-E14, H1-E15). */
    suspend fun signOut()
}

enum class SessionState {
    SignedOut,
    SignedIn,

    /** Había una sesión, pero ya venció. */
    Expired,
}

enum class SignInResult {
    /** Ingresó. Al cambiar la contraseña, terminó y falta que el servidor diga si cambió. */
    SignedIn,

    /** La persona cerró la página de ingreso (H1-E8). */
    Cancelled,

    /** El equipo no tiene conexión (H1-E12). */
    NoConnection,

    /** Hay conexión, pero el servicio de ingreso no responde. */
    Unavailable,
    Failed,

    /** Solo al cambiar la contraseña: en el navegador estaba la cuenta de otra persona. */
    OtherPerson,
}
