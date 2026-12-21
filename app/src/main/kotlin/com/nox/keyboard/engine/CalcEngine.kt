package com.nox.keyboard.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Keyboard calculator (v1.2.0): + − × ÷ % ( ) with correct operator order, safe for any input.
 */
object CalcEngine {

    /** Evaluates [expr] ("12+3×(4−1)") → result text, or null if it is not a full expression. */
    fun evaluate(expr: String): String? {
        val clean = expr.replace('×', '*').replace('÷', '/').replace('−', '-').replace(",", "")
            .let { BanglaConverter.toEnglishDigits(it) }.trim()
        if (clean.isEmpty()) return null
        return runCatching {
            val p = Parser(clean)
            val v = p.parseExpression()
            if (p.pos != clean.length) return null
            format(v)
        }.getOrNull()
    }

    fun format(v: Double): String? {
        if (v.isNaN() || v.isInfinite()) return null
        if (v == Math.rint(v) && kotlin.math.abs(v) < 1e15) return v.toLong().toString()
        return String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
    }

    private class Parser(val s: String) {
        var pos = 0

        private fun peek(): Char? {
            while (pos < s.length && s[pos] == ' ') pos++
            return if (pos < s.length) s[pos] else null
        }

        fun parseExpression(): Double {
            var v = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; v += parseTerm() }
                    '-' -> { pos++; v -= parseTerm() }
                    else -> return v
                }
            }
        }

        private fun parseTerm(): Double {
            var v = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> { pos++; v *= parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) error("divide by zero")
                        v /= d
                    }
                    else -> return v
                }
            }
        }

        private fun parseFactor(): Double {
            val c = peek() ?: error("end")
            var v = when {
                c == '-' -> { pos++; -parseFactor() }
                c == '+' -> { pos++; parseFactor() }
                c == '(' -> {
                    pos++
                    val inner = parseExpression()
                    if (peek() == ')') pos++ // a missing ")" at the end is forgiven
                    inner
                }
                c.isDigit() || c == '.' -> {
                    val start = pos
                    while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                    s.substring(start, pos).toDouble()
                }
                else -> error("bad char")
            }
            // Percent: "200*10%" → 200*0.1
            while (peek() == '%') {
                pos++
                v /= 100.0
            }
            return v
        }
    }
}

/**
 * Currency converter rates. Fetched from a free public rates service (no key) at most twice a day,
 * cached for offline use. If nothing was ever downloaded, rough built-in rates are used and the
 * panel clearly says they are approximate.
 */
object CurrencyRates {

    data class Snapshot(val rates: Map<String, Double>, val updatedAtMs: Long, val isApprox: Boolean)

    val currencies: List<Pair<String, String>> = listOf(
        "BDT" to "৳ টাকা", "USD" to "$ Dollar", "EUR" to "€ Euro", "GBP" to "£ Pound",
        "INR" to "₹ Rupee", "SAR" to "﷼ Riyal", "AED" to "AED Dirham", "MYR" to "RM Ringgit",
        "SGD" to "S$ Dollar", "QAR" to "QR Riyal", "KWD" to "KD Dinar", "CAD" to "C$ Dollar",
        "AUD" to "A$ Dollar", "JPY" to "¥ Yen", "CNY" to "¥ Yuan"
    )

    private const val PREFS = "nox_currency_rates"
    private const val KEY_JSON = "rates_json"
    private const val KEY_TIME = "rates_time"
    private const val MAX_AGE_MS = 12 * 60 * 60 * 1000L

    // Rough fallback (USD based) — only used until the first successful download.
    private val approx = mapOf(
        "USD" to 1.0, "BDT" to 122.0, "EUR" to 0.9, "GBP" to 0.78, "INR" to 86.0, "SAR" to 3.75,
        "AED" to 3.6725, "MYR" to 4.4, "SGD" to 1.33, "QAR" to 3.64, "KWD" to 0.31, "CAD" to 1.38,
        "AUD" to 1.52, "JPY" to 150.0, "CNY" to 7.2
    )

    fun cached(context: Context): Snapshot {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_JSON, null)
        if (raw != null) {
            val parsed = runCatching {
                val o = JSONObject(raw)
                currencies.mapNotNull { (code, _) -> o.optDouble(code, Double.NaN).takeIf { !it.isNaN() }?.let { code to it } }.toMap()
            }.getOrNull()
            if (parsed != null && parsed.size >= 3) return Snapshot(parsed, prefs.getLong(KEY_TIME, 0L), false)
        }
        return Snapshot(approx, 0L, true)
    }

    fun isStale(context: Context): Boolean {
        val t = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_TIME, 0L)
        return System.currentTimeMillis() - t > MAX_AGE_MS
    }

    suspend fun refresh(context: Context): Result<Snapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("https://open.er-api.com/v6/latest/USD").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
            }
            val body = try {
                if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            val rates = JSONObject(body).getJSONObject("rates")
            val keep = JSONObject()
            currencies.forEach { (code, _) -> if (rates.has(code)) keep.put(code, rates.getDouble(code)) }
            if (keep.length() < 3) error("no rates")
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_JSON, keep.toString())
                .putLong(KEY_TIME, System.currentTimeMillis())
                .apply()
            cached(context)
        }
    }

    fun convert(amount: Double, from: String, to: String, snap: Snapshot): Double? {
        val f = snap.rates[from] ?: return null
        val t = snap.rates[to] ?: return null
        if (f == 0.0) return null
        return amount / f * t
    }
}
