package com.ynx.tradingsignal.floating

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class FloatingService : Service() {
    companion object {
        const val ACTION_START = "com.ynx.tradingsignal.START"
        const val CHANNEL_ID = "ynx_trade_floating"
        private const val NOTIFICATION_ID = 71
    }

    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var panel: View? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_START) {
            startForeground(NOTIFICATION_ID, notification())
            showBubble()
        }
        return START_NOT_STICKY
    }

    private fun notification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("YNX Trade is active")
            .setContentText("Floating analysis panel is running")
            .setOngoing(true)
            .build()

    @Suppress("DEPRECATION")
    private fun params(width: Int, height: Int): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        return WindowManager.LayoutParams(
            width, height, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(18); y = dp(210) }
    }

    private fun showBubble() {
        if (bubble != null) return
        val b = Button(this).apply {
            text = "YNX"
            textSize = 12f
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(20, 145, 94), 60)
        }
        val lp = params(dp(62), dp(58))
        var downX = 0f; var downY = 0f; var originX = 0; var originY = 0; var dragged = false
        b.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    originX = lp.x; originY = lp.y; dragged = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - downX).toInt()
                    val dy = (e.rawY - downY).toInt()
                    if (abs(dx) > dp(5) || abs(dy) > dp(5)) dragged = true
                    lp.x = originX + dx; lp.y = originY + dy
                    try { wm.updateViewLayout(v, lp) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) togglePanel()
                    true
                }
                else -> false
            }
        }
        bubble = b
        wm.addView(b, lp)
    }

    private fun togglePanel() {
        if (panel != null) { removePanel(); return }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(Color.rgb(24, 28, 36), 18)
        }
        val title = TextView(this).apply {
            text = "YNX TRADE SIGNAL"
            textSize = 15f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        val meta = TextView(this).apply {
            text = "REAL FOREX  |  STRICT\nOTC: DATA NOT AVAILABLE"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, dp(10))
        }
        val output = TextView(this).apply {
            text = "Ready. Save your Twelve Data API key and pair in the main app."
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(8), 0, dp(8))
        }
        val get = Button(this).apply {
            text = "GET SIGNAL"
            setOnClickListener {
                isEnabled = false
                text = "ANALYZING..."
                output.text = "Fetching latest candles and checking EMA, RSI and MACD..."
                Thread {
                    val result = try { com.ynx.tradingsignal.SignalEngine.analyze(this@FloatingService) }
                    catch (e: Exception) { com.ynx.tradingsignal.SignalResult("DATA ERROR", e.message ?: "Could not fetch market data.") }
                    android.os.Handler(mainLooper).post {
                        output.text = result.text + "\n" + result.detail
                        text = "GET SIGNAL"
                        isEnabled = true
                    }
                }.start()
            }
        }
        val close = Button(this).apply {
            text = "CLOSE"
            setOnClickListener { removePanel() }
        }
        box.addView(title); box.addView(meta); box.addView(output); box.addView(get); box.addView(close)
        val lp = params(dp(278), WindowManager.LayoutParams.WRAP_CONTENT).apply {
            x = dp(12); y = dp(145)
        }
        panel = box
        wm.addView(box, lp)
    }

    private fun removePanel() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
    }

    private fun rounded(color: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        removePanel()
        bubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
