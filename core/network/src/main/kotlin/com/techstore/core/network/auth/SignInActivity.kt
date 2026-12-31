package com.techstore.core.network.auth

import android.content.ActivityNotFoundException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.lifecycle.lifecycleScope
import com.techstore.core.domain.session.SignInResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import net.openid.appauth.AuthorizationService
import javax.inject.Inject

/** Pantalla transparente que lleva a la persona al navegador y la trae de vuelta. */
@AndroidEntryPoint
class SignInActivity : ComponentActivity() {
    @Inject
    internal lateinit var entry: SignInFlow

    @Inject
    internal lateinit var passwordChange: AccountChangeFlow

    @Inject
    internal lateinit var signIn: BrowserSignIn

    private val flow: BrowserFlow get() = if (BrowserSignIn.changesPassword(intent)) passwordChange else entry
    private val browser by lazy { AuthorizationService(this) }
    private var inBrowser = false

    private val closing =
        registerForActivityResult(StartActivityForResult()) { follow(entry.afterClosing(it.data)) }

    private val authorizing =
        registerForActivityResult(StartActivityForResult()) {
            inBrowser = false
            lifecycleScope.launch { finishWith(flow.afterAuthorizing(it.data)) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inBrowser = savedInstanceState?.getBoolean(IN_BROWSER) ?: false
        when {
            // Android recreó la pantalla: el resultado del navegador está por llegar
            inBrowser -> Unit

            // La cerró a mitad de una llamada: se empieza de nuevo desde el botón
            savedInstanceState != null -> finishWith(SignInResult.Cancelled)

            else -> lifecycleScope.launch { follow(flow.begin()) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(IN_BROWSER, inBrowser)
    }

    override fun onDestroy() {
        browser.dispose()
        // Si alguien la cerró sin terminar, el botón vuelve a servir
        if (isFinishing) signIn.finish(intent, SignInResult.Cancelled)
        super.onDestroy()
    }

    private fun follow(step: SignInStep) {
        when (step) {
            is SignInStep.ClosePrevious -> open { closing.launch(browser.getEndSessionRequestIntent(step.request)) }
            is SignInStep.Authorize -> open { authorizing.launch(browser.getAuthorizationRequestIntent(step.request)) }
            is SignInStep.Finish -> finishWith(step.result)
        }
    }

    /** Falla si el equipo no tiene ningún navegador. */
    private fun open(launch: () -> Unit) =
        try {
            launch()
            inBrowser = true
        } catch (_: ActivityNotFoundException) {
            finishWith(SignInResult.Failed)
        }

    private fun finishWith(result: SignInResult) {
        signIn.finish(intent, result)
        finish()
    }

    private companion object {
        const val IN_BROWSER = "enNavegador"
    }
}
