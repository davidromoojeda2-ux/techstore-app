package com.techstore.core.data.session

import android.content.Context
import com.techstore.core.data.profile.ProfileServer
import com.techstore.core.data.profile.SavedProfileRepository
import com.techstore.core.database.TechstoreDatabase
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.RefreshMyProfile
import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.security.DatabaseKeyStore
import com.techstore.core.security.EncryptedTokenStore
import com.techstore.core.security.KeystoreKey
import com.techstore.core.security.TokenStore
import dagger.Binds
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.time.Instant
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface SessionModule {
    @Binds
    fun sessions(repository: DeviceSessionRepository): SessionRepository

    companion object {
        // Una sola instancia: es la que avisa cuando la sesión empieza o termina
        @Provides
        @Singleton
        fun tokens(
            @ApplicationContext context: Context,
        ): TokenStore = EncryptedTokenStore(File(context.noBackupFilesDir, "sesion"), KeystoreKey("sesion"))

        @Provides
        @Singleton
        fun database(
            @ApplicationContext context: Context,
        ): TechstoreDatabase =
            TechstoreDatabase.open(
                context,
                DatabaseKeyStore(File(context.noBackupFilesDir, "clave"), KeystoreKey("base")),
            )

        @Provides
        fun profiles(
            server: ProfileServer,
            tokens: TokenStore,
            database: Lazy<TechstoreDatabase>,
        ): ProfileRepository = SavedProfileRepository(server, tokens, database, Instant::now)

        @Provides
        fun refreshMyProfile(
            profiles: ProfileRepository,
            sessions: SessionRepository,
        ) = RefreshMyProfile(profiles, sessions)
    }
}
