package com.pinalive.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.ui.theme.PinAliveTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Logger.d(LogTag.UI, "MainActivity açıldı")
        setContent {
            PinAliveTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    DashboardPlaceholder(Modifier.padding(padding))
                }
            }
        }
    }
}

/** P0 iskelet: boş dashboard. Gerçek ekranlar P3/P4'te. */
@Composable
private fun DashboardPlaceholder(modifier: Modifier = Modifier) {
    Column(modifier) {
        Text("pinalive")
    }
}
