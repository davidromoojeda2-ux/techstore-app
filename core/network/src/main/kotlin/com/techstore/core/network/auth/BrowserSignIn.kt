package com.techstore.core.network.auth

import android.content.Context
import android.content.Intent
import com.techstore.core.domain.session.SignInResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/** Abre la página de ingreso, para entrar o para cambiar la contraseña, y espera el resultado. */
@Singleton
class BrowserSignIn
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val waiting = ConcurrentHashMap<Int, CompletableDeferred<SignInResult>>()
        private val attempts = AtomicInteger()

        suspend fun start() = open(password = false)

        suspend fun changePassword() = open(password = true)

        private suspend fun open(password: Boolean): SignInResult {
            val attempt = attempts.incrementAndGet()
            val result = CompletableDeferred<SignInResult>().also { waiting[attempt] = it }
            val screen =
                Intent(
                    context,
                    SignInActivity::class.java,
                ).putExtra(ATTEMPT, attempt).putExtra(PASSWORD, password)
            context.startActivity(screen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return result.await()
        }

        /** Entrega el resultado a quien abrió [screen]. Si se cierra tarde, no toca el intento siguiente. */
        internal fun finish(
            screen: Intent,
            result: SignInResult,
        ) {
            waiting.remove(screen.getIntExtra(ATTEMPT, 0))?.complete(result)
        }

        internal companion object {
            private const val ATTEMPT = "intento"
            private const val PASSWORD = "contrasena"

            fun changesPassword(screen: Intent) = screen.getBooleanExtra(PASSWORD, false)
        }
    }
