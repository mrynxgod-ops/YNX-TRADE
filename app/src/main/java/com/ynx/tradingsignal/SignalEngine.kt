package com.ynx.tradingsignal

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class SignalResult(val text: String, val detail: String)

object SignalEngine {
    fun analyze(context: Context): SignalResult {
        val prefs = context.getSharedPreferences("ynx_settings", Context.MODE_PRIVATE)
        val key = prefs.getString("td_key", "").orEmpty().trim()
        val symbol = prefs.getString("symbol", "EUR/USD").orEmpty()
        val tf = prefs.getString("timeframe", "1min").orEmpty()
        if (key.isBlank()) return SignalResult("SET API KEY", "Add a Twelve Data API key in the main app settings.")
        val interval = when (tf) { "5min" -> 5; "15min" -> 15; "30min" -> 30; "1h" -> 60; else -> 1 }
        val url = "https://api.twelvedata.com/time_series?symbol=${symbol.replace("/", "%2F")}&interval=1min&outputsize=500&timezone=UTC&apikey=$key"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000; readTimeout = 12000; requestMethod = "GET"
        }
        try {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            if (json.has("status") && json.optString("status") == "error")
                return SignalResult("DATA ERROR", json.optString("message", "Provider rejected request"))
            val values = json.optJSONArray("values") ?: return SignalResult("NO DATA", "No candle data returned for $symbol.")
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val raw = (0 until values.length()).mapNotNull { i ->
                val o = values.optJSONObject(i) ?: return@mapNotNull null
                val time = fmt.parse(o.optString("datetime"))?.time ?: return@mapNotNull null
                Candle(time, o.optDouble("open"), o.optDouble("high"), o.optDouble("low"), o.optDouble("close"))
            }.sortedBy { it.time }
            if (raw.size < 80) return SignalResult("NO TRADE", "Not enough candles for strict confirmation (${raw.size}/80).")
            val latestAge = (System.currentTimeMillis() - raw.last().time) / 1000
            if (latestAge > 180 || latestAge < -60)
                return SignalResult("STALE DATA", "Last candle age: ${latestAge}s. No signal generated.")
            val candles = if (interval == 1) raw else raw.groupBy { it.time / (interval * 60000L) }.values
                .map { group -> Candle(group.first().time, group.first().open, group.maxOf { it.high }, group.minOf { it.low }, group.last().close) }
                .sortedBy { it.time }
            val closes = candles.map { it.close }
            if (closes.size < 35) return SignalResult("NO TRADE", "Not enough completed $tf candles.")
            val fast = ema(closes, 9); val slow = ema(closes, 21)
            val rsi = rsi(closes, 14)
            val macdLine = emaSeries(closes, 12).zip(emaSeries(closes, 26)) { a, b -> a - b }
            val signalLine = ema(macdLine, 9)
            val hist = macdLine.last() - signalLine
            val bullish = fast > slow && rsi >= 55.0 && hist > 0
            val bearish = fast < slow && rsi <= 45.0 && hist < 0
            val last = closes.last()
            val detail = "$symbol • $tf • Price ${"%.5f".format(Locale.US, last)}\nEMA9 ${"%.5f".format(Locale.US, fast)} | EMA21 ${"%.5f".format(Locale.US, slow)}\nRSI14 ${"%.1f".format(Locale.US, rsi)} | MACD histogram ${"%.6f".format(Locale.US, hist)}\nFeed: Twelve Data FX • candle age ${latestAge}s"
            return when {
                bullish -> SignalResult("BUY", detail)
                bearish -> SignalResult("SELL", detail)
                else -> SignalResult("NO TRADE", detail + "\nStrict confirmations are not aligned.")
            }
        } finally { conn.disconnect() }
    }

    private data class Candle(val time: Long, val open: Double, val high: Double, val low: Double, val close: Double)
    private fun ema(values: List<Double>, period: Int): Double = emaSeries(values, period).last()
    private fun emaSeries(values: List<Double>, period: Int): List<Double> {
        val k = 2.0 / (period + 1)
        var e = values.first()
        return values.map { e = it * k + e * (1 - k); e }
    }
    private fun rsi(values: List<Double>, period: Int): Double {
        val changes = values.zipWithNext { a, b -> b - a }
        var gain = changes.take(period).sumOf { maxOf(it, 0.0) } / period
        var loss = changes.take(period).sumOf { maxOf(-it, 0.0) } / period
        for (d in changes.drop(period)) {
            gain = (gain * (period - 1) + maxOf(d, 0.0)) / period
            loss = (loss * (period - 1) + maxOf(-d, 0.0)) / period
        }
        return if (loss == 0.0) 100.0 else 100.0 - 100.0 / (1.0 + gain / loss)
    }
}