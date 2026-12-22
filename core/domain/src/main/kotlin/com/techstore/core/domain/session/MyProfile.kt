package com.techstore.core.domain.session

/** Quien ingresó y sus sucursales activas (FR-003). Puede no tener ninguna. */
data class MyProfile(
    val displayName: String,
    val branches: List<Branch>,
)

data class Branch(
    val id: String,
    val name: String,
)
