package com.techstore.core.network

import android.content.Context
import android.net.ConnectivityManager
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DeviceConnectionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val shadow = shadowOf(manager)

    @Test
    fun `H1_E11 avisa cuando la conexión se va y cuando vuelve`() =
        runTest(UnconfinedTestDispatcher()) {
            val seen = mutableListOf<Boolean>()
            val network = manager.activeNetwork!!
            val job = launch { DeviceConnection(context).online.toList(seen) }
            shadow.networkCallbacks.forEach { it.onLost(network) }
            shadow.networkCallbacks.forEach { it.onAvailable(network) }
            shadow.networkCallbacks.forEach { it.onAvailable(network) }
            assertEquals(listOf(true, false, true), seen)

            job.cancel()
            assertTrue(shadow.networkCallbacks.isEmpty())
        }

    @Test
    fun `si se abre sin conexión lo sabe desde el inicio`() =
        runTest(UnconfinedTestDispatcher()) {
            shadow.setDefaultNetworkActive(false)
            shadow.setActiveNetworkInfo(null)
            val seen = mutableListOf<Boolean>()
            val job = launch { DeviceConnection(context).online.toList(seen) }
            assertEquals(listOf(false), seen)
            job.cancel()
        }
}
