package com.techstore.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.techstore.core.designsystem.theme.TechstoreTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Íconos oscuros en las barras: la app va con fondo claro también en modo oscuro
        val bars = SystemBarStyle.light(scrim = 0, darkScrim = 0)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        // Las pantallas de ingreso e Inicio llegan en H1-14
        setContent {
            TechstoreTheme {
                Surface(Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) { Text(stringResource(R.string.app_name)) }
                }
            }
        }
    }
}
