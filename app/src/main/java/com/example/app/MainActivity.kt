package com.example.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.app.ui.theme.AppTheme
import com.google.firebase.messaging.FirebaseMessaging
import android.util.Log
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import android.os.Handler
import android.os.Looper


class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Handler(Looper.getMainLooper()).postDelayed({

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    requestPermissions(
                        arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                        1
                    )
                }
            }

        }, 1500)

        FirebaseMessaging.getInstance().deleteToken().addOnCompleteListener {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("FCM_TOKEN", task.result)
                }
            }
        }

        setContent {
            val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)

            ThemeState.isDarkMode.value = prefs.getBoolean("dark_mode", false)

            AppTheme(
                darkTheme = ThemeState.isDarkMode.value
            ) {
                AppRoot()
            }
        }
    }
}
