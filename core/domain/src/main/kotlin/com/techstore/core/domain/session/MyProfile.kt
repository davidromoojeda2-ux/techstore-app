package com.techstore.core.domain.session

/** Quien ingresó y sus sucursales activas (FR-003). Puede no tener ninguna. */
data class MyProfile(
    val displayName: String,
    val branches: List<Branch>,
    /** Null si el servidor todavía no los envió a este equipo. */
    val profiles: List<AssignedProfile>? = null,
)

/** Un perfil que tiene y dónde vale (CU-08-E42). */
data class AssignedProfile(
    val name: String,
    val allBranches: Boolean,
    val branches: List<String>,
)

data class Branch(
    val id: String,
    val name: String,
)
