package com.techstore.core.network.auth

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.domain.session.SignInResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class BrowserSignInTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val signIn = BrowserSignIn(context)

    private fun opened(): Intent = shadowOf(context as android.app.Application).nextStartedActivity

    @Test
    fun `el cierre tardío de un intento no cancela el siguiente`() =
        runTest {
            val first = async { signIn.start() }
            runCurrent()
            val firstScreen = opened()
            signIn.finish(firstScreen, SignInResult.NoConnection)
            assertEquals(SignInResult.NoConnection, first.await())

            val second = async { signIn.start() }
            runCurrent()
            val secondScreen = opened()
            signIn.finish(firstScreen, SignInResult.Cancelled)
            runCurrent()
            assertFalse(second.isCompleted)

            signIn.finish(secondScreen, SignInResult.SignedIn)
            assertEquals(SignInResult.SignedIn, second.await())
        }
}
