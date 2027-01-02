package com.techstore.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.techstore.core.designsystem.theme.TechstoreTheme
import com.techstore.feature.account.AccountRoute
import com.techstore.feature.device.DeviceRoute
import com.techstore.feature.session.SessionRoute
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Íconos oscuros en las barras: la app va con fondo claro también en modo oscuro
        val bars = SystemBarStyle.light(scrim = 0, darkScrim = 0)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            TechstoreTheme {
                Surface(Modifier.fillMaxSize()) {
                    // Primero el equipo y después la persona (CU-08)
                    DeviceRoute { open -> SessionRoute(account = ::AccountRoute, open = open) }
                }
            }
        }
    }
}
