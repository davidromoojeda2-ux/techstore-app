package com.techstore.core.domain.connection

import kotlinx.coroutines.flow.Flow

/** Si el equipo tiene conexión. Dice cómo está al empezar y avisa en cada cambio. */
interface Connection {
    val online: Flow<Boolean>
}
