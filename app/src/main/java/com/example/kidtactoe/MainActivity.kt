package com.example.kidtactoe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Install Android 12+ / Android 16 Splash Screen before super.onCreate()
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Enable full edge-to-edge display required for Android 15/16
        enableEdgeToEdge()

        setContent {
            MaterialTheme {
                Surface {
                    TicTacToeScreen()
                }
            }
        }
    }
}
