package com.techstore.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import com.techstore.core.domain.connection.Connection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/** La red que Android usa por defecto en este equipo. */
internal class DeviceConnection
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : Connection {
        private val manager get() = context.getSystemService(ConnectivityManager::class.java)

        val isOnline get() = manager.activeNetwork != null

        override val online =
            callbackFlow {
                val callback =
                    object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(network: Network) {
                            trySend(true)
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
