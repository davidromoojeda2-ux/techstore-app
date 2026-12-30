package com.techstore.core.domain.device

/**
 * Cómo quedó registrado este equipo (CU-08).
 *
 * @param words las que comparan la tienda y el administrador. Vacía cuando ya está aprobado.
 */
data class DeviceRegistration(
    val id: String,
    val name: String,
    val branchName: String,
    val use: DeviceUse,
    val status: DeviceStatus,
    val words: List<String>,
) {
    /** Sin aprobar no se puede ingresar desde este equipo (FR-005). */
    val canSignIn get() = status == DeviceStatus.Approved
}

enum class DeviceStatus { Pending, Approved }

enum class DeviceUse { Till, Warehouse, Personal }
