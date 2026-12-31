package com.techstore.core.data.session

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.techstore.core.data.profile.ProfileServer
import com.techstore.core.data.profile.SavedProfileRepository
import com.techstore.core.database.LocalDatabase
import com.techstore.core.database.TechstoreDatabase
import com.techstore.core.domain.session.ChangeMyPassword
import com.techstore.core.domain.session.DeviceTime
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.RefreshMyProfile
import com.techstore.core.domain.session.SessionRepository
import com.techstore.core.network.auth.BrowserSignIn
import com.techstore.core.network.auth.RemoteSignOut
import com.techstore.core.network.generated.apis.MyAccountApi
import com.techstore.core.security.DatabaseKeyStore
import com.techstore.core.security.EncryptedTokenStore
import com.techstore.core.security.KeystoreKey
import com.techstore.core.security.SessionClock
import com.techstore.core.security.SessionClockStore
import com.techstore.core.security.TokenStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.time.Duration
import java.time.Instant
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object SessionModule {
    // Una sola instancia: es la que avisa cuando la sesión empieza o termina
    @Provides
    @Singleton
    fun tokens(
        @ApplicationContext context: Context,
    ): TokenStore = EncryptedTokenStore(File(context.noBackupFilesDir, "sesion"), KeystoreKey("sesion"))

    @Provides
    @Singleton
    fun clock(
        @ApplicationContext context: Context,
    ): SessionClock {
        val store = SessionClockStore(File(context.noBackupFilesDir, "marcas"), KeystoreKey("marcas"))
        return SessionClock(store) {
            DeviceTime(
                wall = Instant.now(),
                sinceBoot = Duration.ofMillis(SystemClock.elapsedRealtime()),
                bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
            )
        }
    }

    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): LocalDatabase {
        val keys = DatabaseKeyStore(File(context.noBackupFilesDir, "clave"), KeystoreKey("base"))
        return LocalDatabase(
            open = { TechstoreDatabase.open(context, keys) },
            delete = { TechstoreDatabase.delete(context, keys) },
        )
    }

    @Provides
    @Singleton
    fun sessions(
        tokens: TokenStore,
        clock: SessionClock,
        database: LocalDatabase,
        browser: BrowserSignIn,
        remote: RemoteSignOut,
    ): SessionRepository =
        DeviceSessionRepository(
            tokens,
            clock,
            database,
            browser::start,
            remote::invoke,
            CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )

    @Provides
    fun profiles(
        server: ProfileServer,
        tokens: TokenStore,
        database: LocalDatabase,
    ): ProfileRepository = SavedProfileRepository(server, tokens, database, Instant::now)

    @Provides
    fun changeMyPassword(
        api: MyAccountApi,
        browser: BrowserSignIn,
        sessions: SessionRepository,
    ) = ChangeMyPassword(OwnAccountRepository(api, browser::changePassword), sessions)

    @Provides
    fun refreshMyProfile(
        profiles: ProfileRepository,
        sessions: SessionRepository,
    ) = RefreshMyProfile(profiles, sessions)
}
