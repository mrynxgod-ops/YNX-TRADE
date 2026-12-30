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
        val prefs = getSharedPreferences("ynx_settings", MODE_PRIVATE)
        setContent {
            MaterialTheme {
                var status by remember { mutableStateOf("Configure data feed to enable real-market analysis.") }
                var apiKey by remember { mutableStateOf(prefs.getString("td_key", "").orEmpty()) }
                var symbol by remember { mutableStateOf(prefs.getString("symbol", "EUR/USD").orEmpty()) }
                var timeframe by remember { mutableStateOf(prefs.getString("timeframe", "1min").orEmpty()) }
                Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("YNX TRADE", style = MaterialTheme.typography.headlineLarge)
                    Text("Real-market signal analyzer", color = MaterialTheme.colorScheme.secondary)
                    OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Twelve Data API key") }, singleLine = true)
                    OutlinedTextField(value = symbol, onValueChange = { symbol = it.uppercase() }, modifier = Modifier.fillMaxWidth(), label = { Text("Forex pair (e.g. EUR/USD)") }, singleLine = true)
                    Text("Timeframe")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1min", "5min", "15min", "30min", "1h").forEach { tf ->
                            FilterChip(selected = timeframe == tf, onClick = { timeframe = tf }, label = { Text(tf) })
                        }
                    }
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        if (apiKey.isBlank()) status = "Enter your Twelve Data API key first."
                        else if (!symbol.matches(Regex("[A-Z0-9]{3,8}/[A-Z0-9]{3,8}"))) status = "Enter pair like EUR/USD."
                        else {
                            prefs.edit().putString("td_key", apiKey.trim()).putString("symbol", symbol).putString("timeframe", timeframe).apply()
                            status = "Settings saved on this device."
                        }
                    }) { Text("SAVE DATA SETTINGS") }
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        if (!Settings.canDrawOverlays(this@MainActivity)) {
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                            status = "Allow Display over other apps, then tap Start again"
                        } else {
                            ContextCompat.startForegroundService(this@MainActivity, Intent(this@MainActivity, FloatingService::class.java).setAction(FloatingService.ACTION_START))
                            status = "Floating panel started"
                        }
                    }) { Text("START FLOATING WINDOW") }
                    OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                        stopService(Intent(this@MainActivity, FloatingService::class.java)); status = "Floating panel stopped"
                    }) { Text("STOP FLOATING WINDOW") }
                    Text(status, color = MaterialTheme.colorScheme.secondary)
                    Text("Data source: Twelve Data real-time forex feed. Personal API key required. OTC is not supported by this feed and will remain unavailable. Signals are technical analysis, not guaranteed outcomes.")
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(FloatingService.CHANNEL_ID, "YNX Trade Floating Panel", android.app.NotificationManager.IMPORTANCE_LOW)
            getSystemService(android.app.NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
