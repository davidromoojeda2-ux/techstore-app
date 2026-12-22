package com.techstore.core.security

import com.techstore.core.domain.session.SessionMarks
import java.io.File
import java.nio.ByteBuffer
import java.time.Duration
import java.time.Instant

/** Marcas de la sesión, cifradas en un archivo. Usa el disco: no llamarla en el hilo principal. */
class SessionClockStore(
    file: File,
    key: SessionKey,
) {
    private val content = EncryptedFile(file, key)

    internal fun read(): SessionMarks? =
        content.read()?.takeIf { it.size == BYTES }?.let(ByteBuffer::wrap)?.run {
            SessionMarks(
                loginAt = Instant.ofEpochMilli(getLong()),
                elapsedAtLogin = Duration.ofMillis(getLong()),
                bootCount = getInt(),
                lastSeenAt = Instant.ofEpochMilli(getLong()),
            )
        }

    /** Lanza [java.io.IOException] si el equipo no puede guardarlas. */
    internal fun write(marks: SessionMarks) =
        content.write(
            ByteBuffer
                .allocate(BYTES)
                .putLong(marks.loginAt.toEpochMilli())
                .putLong(marks.elapsedAtLogin.toMillis())
                .putInt(marks.bootCount)
                .putLong(marks.lastSeenAt.toEpochMilli())
                .array(),
        )

    internal fun delete() = content.delete()

    private companion object {
        const val BYTES = 3 * Long.SIZE_BYTES + Int.SIZE_BYTES
    }
}
