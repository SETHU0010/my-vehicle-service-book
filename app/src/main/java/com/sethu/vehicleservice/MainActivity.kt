package com.sethu.vehicleservice

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sethu.vehicleservice.data.SettingsRepository
import com.sethu.vehicleservice.data.ThemeMode
import com.sethu.vehicleservice.reminders.NotificationHelper
import com.sethu.vehicleservice.ui.navigation.AppNavHost
import com.sethu.vehicleservice.ui.theme.VehicleServiceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as VehicleServiceApp).container
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle()
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            VehicleServiceTheme(darkTheme = dark) {
                AskNotificationPermissionOnce(container.settings)
                AppNavHost(container)
            }
        }
    }
}

@Composable
private fun AskNotificationPermissionOnce(settings: SettingsRepository) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (!NotificationHelper.hasPermission(context) && !settings.notificationAsked) {
            settings.notificationAsked = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
