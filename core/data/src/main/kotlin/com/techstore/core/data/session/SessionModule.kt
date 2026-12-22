package com.techstore.core.data.session

import android.content.Context
import com.techstore.core.domain.session.LoadMyProfile
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.security.EncryptedTokenStore
import com.techstore.core.security.TokenStore
import com.techstore.core.security.keystoreKey
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface SessionModule {
    @Binds
    fun sessions(repository: DeviceSessionRepository): SessionRepository

    @Binds
    fun profiles(repository: MobileProfileRepository): ProfileRepository

    companion object {
        // Una sola instancia: es la que avisa cuando la sesión empieza o termina
        @Provides
        @Singleton
        fun tokens(
            @ApplicationContext context: Context,
        ): TokenStore = EncryptedTokenStore(File(context.noBackupFilesDir, "sesion")) { keystoreKey("sesion") }

        @Provides
        fun loadMyProfile(
            profiles: ProfileRepository,
            sessions: SessionRepository,
        ) = LoadMyProfile(profiles, sessions)
    }
}
