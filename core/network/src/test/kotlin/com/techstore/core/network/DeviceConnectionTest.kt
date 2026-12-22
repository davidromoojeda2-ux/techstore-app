package com.techstore.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DeviceConnectionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val shadow = shadowOf(manager)

    private val network = manager.activeNetwork!!

    private fun capabilities(internet: Boolean) =
        ShadowNetworkCapabilities.newInstance().also {
            if (internet) shadowOf(it).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

    private fun change(internet: Boolean) =
        shadow.networkCallbacks.forEach { it.onCapabilitiesChanged(network, capabilities(internet)) }

    @Test
    fun `H1_E11 avisa cuando la conexión se va y cuando vuelve`() =
        runTest(UnconfinedTestDispatcher()) {
            shadow.setNetworkCapabilities(network, capabilities(internet = true))
            val seen = mutableListOf<Boolean>()
            val job = launch { DeviceConnection(context).online.toList(seen) }
            shadow.networkCallbacks.forEach { it.onLost(network) }
            change(internet = true)
            change(internet = true)
            assertEquals(listOf(true, false, true), seen)

            job.cancel()
            assertTrue(shadow.networkCallbacks.isEmpty())
        }

    @Test
    fun `un wifi sin internet no es conexión`() =
        runTest(UnconfinedTestDispatcher()) {
            shadow.setNetworkCapabilities(network, capabilities(internet = false))
            val seen = mutableListOf<Boolean>()
            val job = launch { DeviceConnection(context).online.toList(seen) }
            change(internet = true)
            change(internet = false)
            assertEquals(listOf(false, true, false), seen)
            job.cancel()
        }

    @Test
    fun `si se abre sin red lo sabe desde el inicio`() =
        runTest(UnconfinedTestDispatcher()) {
            shadow.setActiveNetworkInfo(null)
            val seen = mutableListOf<Boolean>()
            val job = launch { DeviceConnection(context).online.toList(seen) }
            assertEquals(listOf(false), seen)
            job.cancel()
        }
}
