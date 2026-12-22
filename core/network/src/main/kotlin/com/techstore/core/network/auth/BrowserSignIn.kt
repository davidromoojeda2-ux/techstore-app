package com.techstore.core.network.auth

import android.content.Context
import android.content.Intent
import com.techstore.core.domain.session.SignInResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import javax.inject.Inject
import javax.inject.Singleton

/** Abre el ingreso y espera su resultado. */
@Singleton
class BrowserSignIn
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        @Volatile
        private var waiting: CompletableDeferred<SignInResult>? = null

        suspend fun start(): SignInResult {
            val result = CompletableDeferred<SignInResult>().also { waiting = it }
            context.startActivity(Intent(context, SignInActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return result.await()
        }

        internal fun finish(result: SignInResult) {
            waiting?.complete(result)
        }
    }
