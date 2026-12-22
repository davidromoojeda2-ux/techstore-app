package com.techstore.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.techstore.core.domain.connection.Connection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/** Hay conexión si Android comprobó que la red llega a internet: un wifi con el internet caído no cuenta. */
internal class DeviceConnection
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : Connection {
        private val manager get() = context.getSystemService(ConnectivityManager::class.java)

        val isOnline get() = manager.getNetworkCapabilities(manager.activeNetwork).reachInternet()

        private fun NetworkCapabilities?.reachInternet() =
            this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

        override val online =
            callbackFlow {
                val callback =
                    object : ConnectivityManager.NetworkCallback() {
                        // Android la llama también justo después de conectarse
                        override fun onCapabilitiesChanged(
                            network: Network,
                            networkCapabilities: NetworkCapabilities,
                        ) {
                            trySend(networkCapabilities.reachInternet())
                        }

                        override fun onLost(network: Network) {
                            trySend(false)
                        }
                    }
                // Sin red, Android no llama a nadie al registrarse
                trySend(isOnline)
                manager.registerDefaultNetworkCallback(callback)
                awaitClose { manager.unregisterNetworkCallback(callback) }
            }.conflate().distinctUntilChanged()
    }
