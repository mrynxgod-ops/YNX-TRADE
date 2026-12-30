package com.ynx.tradingsignal

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ynx.tradingsignal.floating.FloatingService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        setContent {
            MaterialTheme {
                var status by remember { mutableStateOf("Floating panel stopped") }
                Column(
                    modifier = Modifier.fillMaxSize().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("YNX TRADE", style = MaterialTheme.typography.headlineLarge)
                    Text("AI Trading Signal • Phase 1", color = MaterialTheme.colorScheme.secondary)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Selected configuration", style = MaterialTheme.typography.titleLarge)
                            Text("Markets: OTC + Real")
                            Text("Timeframes: 1m • 5m • 15m • 30m • 1h")
                            Text("Strategy: STRICT")
                        }
                    }
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (!Settings.canDrawOverlays(this@MainActivity)) {
                                startActivity(Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                ))
                                status = "Allow Display over other apps, then tap Start again"
                            } else {
                                ContextCompat.startForegroundService(
                                    this@MainActivity,
                                    Intent(this@MainActivity, FloatingService::class.java)
                                        .setAction(FloatingService.ACTION_START)
                                )
                                status = "Floating panel started"
                            }
                        }
                    ) { Text("START FLOATING WINDOW") }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            stopService(Intent(this@MainActivity, FloatingService::class.java))
                            status = "Floating panel stopped"
                        }
                    ) { Text("STOP FLOATING WINDOW") }
                    Text(status, color = MaterialTheme.colorScheme.secondary)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Signal integrity", style = MaterialTheme.typography.titleMedium)
                            Text("Live signals are disabled until a verified market feed and tested analysis engine are connected. Missing or stale data must return NO TRADE.")
                        }
                    }
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                FloatingService.CHANNEL_ID,
                "YNX Trade Floating Panel",
                android.app.NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(android.app.NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }
}
