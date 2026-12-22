package com.techstore.app

import com.techstore.core.network.ServerAddresses
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal object AppModule {
    @Provides
    fun addresses() = ServerAddresses(api = BuildConfig.API_URL, identity = BuildConfig.IDENTITY_URL)
}
