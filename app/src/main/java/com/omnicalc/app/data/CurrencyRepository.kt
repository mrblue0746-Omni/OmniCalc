package com.omnicalc.app.data

import android.content.Context
import com.omnicalc.app.engine.CurrencyEngine
import com.omnicalc.app.engine.RateSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL

data class CurrencySnapshot(
    val usdRates: Map<String, BigDecimal>,
    val updatedLabel: String,
    val source: RateSource,
    val fetchedAtMillis: Long = 0L
)

/**
 * Fetches free, zero-API-key exchange rates from open.er-api.com and caches them locally.
 * Always falls back gracefully to cached rates or built-in offline reference rates.
 */
class CurrencyRepository(private val cacheFile: File) {
    constructor(context: Context) : this(File(context.filesDir, "currency_rates.json"))

    fun loadInitial(): CurrencySnapshot {
        return loadCached() ?: CurrencySnapshot(
            usdRates = CurrencyEngine.offlineUsdRates,
            updatedLabel = CurrencyEngine.offlineUpdatedUtc,
            source = RateSource.OFFLINE
        )
    }

    fun loadCached(): CurrencySnapshot? {
        if (!cacheFile.exists()) return null
        return runCatching {
            val root = JSONObject(cacheFile.readText())
            val ratesObj = root.optJSONObject("rates") ?: return null
            val parsed = parseRatesObject(ratesObj)
            if (parsed.size < 10) return null
            val updated = root.optString("time_last_update_utc", "Cached")
            val fetchedAt = root.optLong("fetched_at_ms", cacheFile.lastModified())
            CurrencySnapshot(
                usdRates = parsed,
                updatedLabel = shortenUtcLabel(updated),
                source = RateSource.CACHED,
                fetchedAtMillis = fetchedAt
            )
        }.getOrNull()
    }

    suspend fun fetchLiveRates(): Result<CurrencySnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Server returned HTTP $code")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                if (root.optString("result") != "success") {
                    error("API returned non-success response")
                }
                val ratesObj = root.getJSONObject("rates")
                val parsed = parseRatesObject(ratesObj)
                if (!parsed.containsKey("USD") || parsed.size < 20) {
                    error("Incomplete rate table received")
                }
                val updated = root.optString("time_last_update_utc", "Live")
                val now = System.currentTimeMillis()
                root.put("fetched_at_ms", now)
                runCatching { StorageManager.writeAtomically(cacheFile, root.toString()) }
                CurrencySnapshot(
                    usdRates = parsed,
                    updatedLabel = shortenUtcLabel(updated),
                    source = RateSource.LIVE,
                    fetchedAtMillis = now
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    fun clearCache() {
        runCatching { if (cacheFile.exists()) cacheFile.delete() }
    }

    internal fun parseRatesObject(ratesObj: JSONObject): Map<String, BigDecimal> {
        val map = linkedMapOf<String, BigDecimal>()
        val keys = ratesObj.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val value = ratesObj.optDouble(rawKey, Double.NaN)
            if (value.isFinite() && value > 0.0) {
                map[rawKey.uppercase()] = BigDecimal.valueOf(value)
            }
        }
        return map
    }

    internal fun shortenUtcLabel(raw: String): String {
        // Turn "Fri, 25 Dec 2026 00:02:31 +0000" -> "25 Dec 2026, 00:02 UTC"
        val match = Regex("""\b(\d{1,2}\s+[A-Za-z]{3}\s+\d{4})\s+(\d{2}:\d{2})""").find(raw)
        return if (match != null) "${match.groupValues[1]}, ${match.groupValues[2]} UTC" else raw
    }

    companion object {
        private const val ENDPOINT = "https://open.er-api.com/v6/latest/USD"
    }
}
