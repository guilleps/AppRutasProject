package com.nuevacalifornia.rutas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nuevacalifornia.rutas.core.designsystem.theme.RutasTheme
import com.nuevacalifornia.rutas.core.navigation.AppRoot
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RutasTheme {
                AppRoot()
            }
        }
    }
}
