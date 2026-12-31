package com.techstore.core.data.profile

import com.techstore.core.domain.session.AssignedProfile
import com.techstore.core.network.generated.models.MyMobileAccount
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Un perfil y dónde vale, como queda en el equipo (CU-08, R29). Un campo nuevo necesita un valor por defecto. */
@Serializable
internal data class SavedAccess(
    val name: String,
    val allBranches: Boolean,
    val branches: List<String>,
)

private val json = Json { ignoreUnknownKeys = true }

internal fun MyMobileAccount.toSaved(): String =
    json.encodeToString(profiles.map { SavedAccess(it.name, it.allBranches, it.branches) })

/** Null si no hay o no se entiende: llegan otra vez con la próxima actualización. */
internal fun assignedProfiles(saved: String?): List<AssignedProfile>? =
    try {
        saved
            ?.let { json.decodeFromString<List<SavedAccess>>(it) }
            ?.map { AssignedProfile(it.name, it.allBranches, it.branches) }
    } catch (_: SerializationException) {
        null
    }
