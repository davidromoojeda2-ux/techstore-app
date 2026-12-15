package techstore

private val featureDependencies = setOf(":core:domain", ":core:designsystem")
private val androidGroups = listOf("androidx.", "com.android.", "com.google.android.")

/** Motivo por el que [from] no puede depender del módulo [to], o null si puede (docs/02 §8). */
fun moduleViolation(from: String, to: String): String? {
    val allowed = when {
        // Las pruebas de un módulo dependen del propio módulo
        from == to || from == ":app" -> true
        from == ":feature:pos" -> to in featureDependencies + ":core:voice"
        from.startsWith(":feature:") -> to in featureDependencies
        from == ":core:domain" -> false
        from == ":core:designsystem" -> to == ":core:domain"
        else -> to.startsWith(":core:")
    }
    return if (allowed) null else "$from no puede depender de $to (docs/02 §8)"
}

/** Motivo por el que [from] no puede usar una librería del grupo [group], o null si puede. */
fun libraryViolation(from: String, group: String): String? =
    if (from == ":core:domain" && androidGroups.any { "$group.".startsWith(it) }) {
        "$from es Kotlin puro y no puede usar $group (docs/02 §8)"
    } else {
        null
    }
