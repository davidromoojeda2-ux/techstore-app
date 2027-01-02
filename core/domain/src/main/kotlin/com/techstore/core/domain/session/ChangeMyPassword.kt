package com.techstore.core.domain.session

/** Lo que la persona cambia de su propia cuenta desde la app (CU-08, FR-020). */
interface AccountRepository {
    /** Abre la página donde escribe la contraseña actual y la nueva, y pregunta al servidor si cambió. */
    suspend fun changePassword(): PasswordChange

    /** Vuelve a preguntar, si la primera vez no se pudo. */
    suspend fun confirm(): PasswordChange
}

enum class PasswordChange {
    Saved,

    /** Salió sin guardar otra. */
    Cancelled,

    /** En el navegador estaba la cuenta de otra persona: la sesión de la app no se toca. */
    OtherPerson,
    NoConnection,

    /** El servicio de ingreso no responde. */
    Unavailable,
    Failed,

    /** Volvió del navegador, pero el servidor todavía no dice si cambió. */
    Unconfirmed,

    /** La sesión terminó: hay que ingresar otra vez. */
    SignedOut,
}

/** Cambia la contraseña. Si la sesión ya no vale, la termina. */
class ChangeMyPassword(
    private val accounts: AccountRepository,
    private val sessions: SessionRepository,
) {
    suspend operator fun invoke() = accounts.changePassword().orLeave()

    suspend fun confirm() = accounts.confirm().orLeave()

    private suspend fun PasswordChange.orLeave() = also { if (it == PasswordChange.SignedOut) sessions.forget() }
}
