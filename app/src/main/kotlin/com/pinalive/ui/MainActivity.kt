package com.pinalive.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.pinalive.PinAliveApp
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.ui.theme.PinAliveTheme
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        Logger.i(LogTag.SHIZUKU, "izin sonucu: $grantResult")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Logger.d(LogTag.UI, "MainActivity açıldı")
        runCatching { Shizuku.addRequestPermissionResultListener(permissionListener) }

        val app = application as PinAliveApp
        setContent {
            PinAliveTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                        PinAliveNavHost(
                            app = app,
                            onRequestShizukuPermission = { requestShizukuPermission() },
                        )
                    }
                }
            }
        }
    }

    private fun requestShizukuPermission() {
        runCatching {
            if (Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
            }
        }.onFailure { Logger.e(LogTag.SHIZUKU, "izin istenemedi", it) }
    }

    override fun onDestroy() {
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionListener) }
        super.onDestroy()
    }

    companion object {
        private const val SHIZUKU_REQUEST_CODE = 4001
    }
}
