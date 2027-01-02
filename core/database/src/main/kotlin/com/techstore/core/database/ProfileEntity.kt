package com.techstore.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Quien ingresó en este equipo. Hay una sola fila. */
@Entity(tableName = "profile")
data class ProfileEntity(
    /** `sub` de Keycloak: el dueño de los datos guardados. */
    @PrimaryKey val sub: String,
    val userId: String,
    val displayName: String,
    /** Cuándo los envió el servidor, en milisegundos UTC. */
    val updatedAt: Long,
    /** Sus perfiles y dónde valen, como los guarda `:core:data`. Null hasta que el servidor los envíe. */
    val access: String? = null,
)

/** Sucursal de quien ingresó. */
@Entity(tableName = "branch")
data class BranchEntity(
    @PrimaryKey val id: String,
    val name: String,
)
