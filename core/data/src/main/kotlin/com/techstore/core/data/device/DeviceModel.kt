package com.techstore.core.data.device

private const val MAX_LENGTH = 80
private const val UNKNOWN = "Android"

/** «Motorola moto g84», con la forma que pide el contrato. */
internal fun deviceModel(
    manufacturer: String,
    model: String,
): String {
    val brand = manufacturer.trim().replaceFirstChar(Char::uppercase)
    val full = if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model"
    return full
        .filterNot(Char::isISOControl)
        .trim()
        .take(MAX_LENGTH)
        .ifBlank { UNKNOWN }
}
