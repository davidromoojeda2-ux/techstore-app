package com.techstore.core.data.device

import android.content.Context
import android.os.Build
import com.techstore.core.domain.device.DeviceRepository
import com.techstore.core.network.generated.apis.DevicesApi
import com.techstore.core.security.DeviceKey
import com.techstore.core.security.EncryptedFile
import com.techstore.core.security.KeystoreDeviceKey
import com.techstore.core.security.KeystoreKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.time.Clock
import java.time.Instant
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DeviceModule {
    @Provides
    @Singleton
    fun key(): DeviceKey = KeystoreDeviceKey("equipo")

    @Provides
    @Singleton
    fun devices(
        @ApplicationContext context: Context,
        api: DevicesApi,
        key: DeviceKey,
    ): DeviceRepository =
        DeviceRegistrationRepository(
            api = api,
            key = key,
            // «equipo» en Android Keystore es la identidad; el archivo se cifra con otra clave
            file = EncryptedFile(File(context.noBackupFilesDir, "equipo"), KeystoreKey("registro")),
            model = deviceModel(Build.MANUFACTURER, Build.MODEL),
            now = Instant::now,
        )

    @Provides
    fun clock(): Clock = Clock.systemUTC()
}
