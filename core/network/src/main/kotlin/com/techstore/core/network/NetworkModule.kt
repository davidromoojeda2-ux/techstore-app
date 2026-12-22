package com.techstore.core.network

import android.content.Context
import com.techstore.core.domain.connection.Connection
import com.techstore.core.network.auth.AccessTokens
import com.techstore.core.network.auth.IdentityService
import com.techstore.core.network.auth.SessionInterceptor
import com.techstore.core.network.auth.SignInFlow
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.infrastructure.ApiClient
import com.techstore.core.security.SessionClock
import com.techstore.core.security.TokenStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/** Direcciones de cada variante. Las pone `:app`. */
data class ServerAddresses(
    val api: String,
    /** Realm de Keycloak, sin barra al final. */
    val identity: String,
)

@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {
    private const val TIMEOUT_SECONDS = 15L

    @Provides
    @Singleton
    fun http(): OkHttpClient = OkHttpClient.Builder().callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS).build()

    @Provides
    @Singleton
    fun meApi(
        addresses: ServerAddresses,
        http: OkHttpClient,
        store: TokenStore,
    ): MeApi {
        val withSession = http.newBuilder().addInterceptor(SessionInterceptor(AccessTokens(store, http)))
        return ApiClient(addresses.api, withSession).createService(MeApi::class.java)
    }

    @Provides
    fun signInFlow(
        @ApplicationContext context: Context,
        addresses: ServerAddresses,
        http: OkHttpClient,
        store: TokenStore,
        clock: SessionClock,
        connection: DeviceConnection,
    ) = SignInFlow(IdentityService(context, addresses.identity, http), store, clock) { connection.isOnline }

    @Provides
    fun connection(device: DeviceConnection): Connection = device
}
