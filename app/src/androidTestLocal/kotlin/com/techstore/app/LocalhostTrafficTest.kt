package com.techstore.app

import android.security.NetworkSecurityPolicy
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalhostTrafficTest {
    @Test
    fun conTraficoSinCifrarALocalhost() =
        assertTrue(NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted("localhost"))
}
