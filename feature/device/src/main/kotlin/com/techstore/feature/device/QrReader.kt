package com.techstore.feature.device

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

/** Lee el cuadro QR que muestra la web (CU-08, FR-003). */
interface QrReader {
    suspend fun read(): QrResult
}

sealed interface QrResult {
    data class Read(
        val text: String,
    ) : QrResult

    data object Cancelled : QrResult

    /** El equipo no tiene Google Play o el lector no se terminó de descargar: queda escribir el código. */
    data object Unavailable : QrResult
}

/** Lector de Google: abre su propia pantalla y la app no necesita permiso de cámara (research R13). */
internal class GoogleQrReader
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : QrReader {
        override suspend fun read(): QrResult =
            suspendCancellableCoroutine { waiting ->
                val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
                GmsBarcodeScanning
                    .getClient(context, options)
                    .startScan()
                    .addOnCompleteListener { scan ->
                        val result =
                            when {
                                scan.isCanceled -> QrResult.Cancelled
                                scan.isSuccessful -> QrResult.Read(scan.result.rawValue.orEmpty())
                                else -> QrResult.Unavailable
                            }
                        if (waiting.isActive) waiting.resume(result)
                    }
            }
    }

@Module
@InstallIn(ViewModelComponent::class)
internal interface QrModule {
    @Binds
    fun reader(google: GoogleQrReader): QrReader
}
