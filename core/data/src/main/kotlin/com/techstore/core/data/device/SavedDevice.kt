package com.techstore.core.data.device

import com.techstore.core.domain.device.DeviceRegistration
import com.techstore.core.domain.device.DeviceStatus
import com.techstore.core.domain.device.DeviceUse
import kotlinx.serialization.Serializable
import com.techstore.core.network.generated.models.DeviceUse as DeviceUseDto
import com.techstore.core.network.generated.models.MyDevice as MyDeviceDto

/**
 * El registro como queda en el archivo. Es propio y no el del contrato: actualizar la app no puede perderlo (FR-011).
 *
 * Un campo nuevo necesita un valor por defecto, para leer los archivos anteriores.
 */
@Serializable
internal data class SavedDevice(
    val id: String,
    val name: String,
    val branchName: String,
    val use: DeviceUse,
    val status: DeviceStatus,
    val words: List<String>,
) {
    constructor(value: DeviceRegistration) :
        this(value.id, value.name, value.branchName, value.use, value.status, value.words)

    fun toDomain() = DeviceRegistration(id, name, branchName, use, status, words)
}

internal fun MyDeviceDto.toDomain() =
    DeviceRegistration(
        id = id.toString(),
        name = name,
        branchName = branchName,
        use =
            when (use) {
                DeviceUseDto.CAJA -> DeviceUse.Till
                DeviceUseDto.DEPOSITO -> DeviceUse.Warehouse
                DeviceUseDto.CELULAR -> DeviceUse.Personal
            },
        status =
            when (status) {
                MyDeviceDto.Status.PENDING -> DeviceStatus.Pending
                MyDeviceDto.Status.ACTIVE -> DeviceStatus.Approved
            },
        words = words.orEmpty(),
    )
