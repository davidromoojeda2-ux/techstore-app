package com.techstore.core.database

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * La base del equipo. Se abre al usarla y se borra entera al cerrar sesión.
 *
 * Usa el disco: no llamarla en el hilo principal.
 */
class LocalDatabase(
    private val open: () -> TechstoreDatabase,
    private val delete: () -> Unit,
) {
    // Borrar y guardar nunca a la vez: lo que se estaba guardando no puede quedar en una base nueva
    private val turn = Mutex()
    private var current: TechstoreDatabase? = null

    /** [action] recibe cómo abrirla, para no crear una vacía si al final no hacía falta. */
    suspend fun <T> use(action: suspend (profiles: () -> ProfileDao) -> T): T =
        turn.withLock { action { (current ?: open().also { current = it }).profiles() } }

    suspend fun erase() =
        turn.withLock {
            try {
                current?.close()
            } finally {
                current = null
                delete()
            }
        }
}
