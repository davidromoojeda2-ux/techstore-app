package com.techstore.core.network

import android.content.Context
import com.techstore.core.domain.connection.Connection
import com.techstore.core.network.auth.AccessTokens
import com.techstore.core.network.auth.AccountChangeFlow
import com.techstore.core.network.auth.DeviceSigner
import com.techstore.core.network.auth.IdentityService
import com.techstore.core.network.auth.SessionInterceptor
import com.techstore.core.network.auth.SignInFlow
import com.techstore.core.network.generated.apis.DevicesApi
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.apis.MyAccountApi
import com.techstore.core.network.generated.infrastructure.ApiClient
import com.techstore.core.security.DeviceKey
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

    // Una sola: dos renovaciones a la vez cerrarían la sesión
    @Provides
    @Singleton
    fun accessTokens(
        http: OkHttpClient,
        store: TokenStore,
    ) = AccessTokens(store, http)

    @Provides
    @Singleton
    fun meApi(
        addresses: ServerAddresses,
        http: OkHttpClient,
        tokens: AccessTokens,
    ): MeApi = withSession(addresses, http, tokens).createService(MeApi::class.java)

    @Provides
    @Singleton
    fun myAccountApi(
        addresses: ServerAddresses,
        http: OkHttpClient,
        tokens: AccessTokens,
    ): MyAccountApi = withSession(addresses, http, tokens).createService(MyAccountApi::class.java)

    private fun withSession(
        addresses: ServerAddresses,
        http: OkHttpClient,
        tokens: AccessTokens,
    ) = ApiClient(addresses.api, http.newBuilder().addInterceptor(SessionInterceptor(tokens)))

    /** Sin token: el equipo se registra antes de que alguien ingrese (CU-08, research R4). */
    @Provides
    @Singleton
    fun devicesApi(
        addresses: ServerAddresses,
        http: OkHttpClient,
        key: DeviceKey,
    ): DevicesApi {
        // Una redirección haría firmar para otro servidor, y le daría el código de registro
        val signed =
            http
                .newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .addNetworkInterceptor(DeviceSigner(key))
        return ApiClient(addresses.api, signed).createService(DevicesApi::class.java)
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
    fun accountChangeFlow(
        @ApplicationContext context: Context,
        addresses: ServerAddresses,
        http: OkHttpClient,
        store: TokenStore,
        connection: DeviceConnection,
    ) = AccountChangeFlow(IdentityService(context, addresses.identity, http), store) { connection.isOnline }

    @Provides
    fun connection(device: DeviceConnection): Connection = device
}
