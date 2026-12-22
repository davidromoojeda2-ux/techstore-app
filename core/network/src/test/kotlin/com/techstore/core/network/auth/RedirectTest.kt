package com.techstore.core.network.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.openid.appauth.RedirectUriReceiverActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RedirectTest {
    @Test
    fun `H1_E7 volver del navegador no cierra la app`() {
        val back = Intent(Intent.ACTION_VIEW, Uri.parse("com.techstore.app:/oauth2redirect?state=1"))
        back.setClass(ApplicationProvider.getApplicationContext<Context>(), RedirectUriReceiverActivity::class.java)
        ActivityScenario.launch<RedirectUriReceiverActivity>(back).use {
            assertEquals(Lifecycle.State.DESTROYED, it.state)
        }
    }
}
