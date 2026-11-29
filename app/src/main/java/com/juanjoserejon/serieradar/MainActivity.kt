package com.juanjoserejon.serieradar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.juanjoserejon.serieradar.presentation.navigation.AppNavHost
import com.juanjoserejon.serieradar.presentation.theme.SerieRadarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(
        savedInstanceState: Bundle?,
    ) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SerieRadarTheme {
                AppNavHost()
            }
        }
    }
}
