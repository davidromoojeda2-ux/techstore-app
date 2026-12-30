package com.techstore.feature.device

import com.techstore.core.domain.connection.Connection
import com.techstore.core.domain.device.DeviceAnswer
import com.techstore.core.domain.device.DeviceRegistration
import com.techstore.core.domain.device.DeviceRepository
import com.techstore.core.domain.device.DeviceStatus
import com.techstore.core.domain.device.DeviceUse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

internal val PENDING =
    DeviceRegistration(
        id = "01940000-0000-7000-8000-000000000901",
        name = "Caja 3",
        branchName = "Centro",
        use = DeviceUse.Till,
        status = DeviceStatus.Pending,
        words = listOf("mate", "esbelto", "quinoa"),
    )
internal val APPROVED = PENDING.copy(status = DeviceStatus.Approved, words = emptyList())

/** El equipo, su servidor, su lector y su reloj. */
internal class FakeDevices(
    private var stored: DeviceRegistration? = null,
) : DeviceRepository,
    QrReader,
    Connection {
    override val model = "Motorola moto g84"
    override val online = MutableStateFlow(true)
    val codes = mutableListOf<String>()
    var checks = 0
    var scans = 0
    var answer = CompletableDeferred<DeviceAnswer>()

    /** Lo que dice el servidor al abrir la app sin nada guardado. */
    var opening = CompletableDeferred<DeviceAnswer>(DeviceAnswer.Unknown)
    var scanned = CompletableDeferred<QrResult>(QrResult.Cancelled)
    var now: Instant = Instant.parse("2027-02-22T15:12:00Z")

    fun answers(value: DeviceAnswer) {
        answer = CompletableDeferred(value)
    }

    fun reads(value: QrResult) {
        scanned = CompletableDeferred(value)
    }

    fun viewModel() = DeviceViewModel(this, this, this, clock)

    override suspend fun saved() = stored

    override suspend fun register(code: String): DeviceAnswer {
        codes += code
        return answer.await()
    }

    override suspend fun check(): DeviceAnswer {
        checks++
        return (if (stored == null && codes.isEmpty()) opening else answer).await()
    }

    override suspend fun read(): QrResult {
        scans++
        return scanned.await()
    }

    private val clock =
        object : Clock() {
            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId) = this

            override fun instant() = now
        }
}
