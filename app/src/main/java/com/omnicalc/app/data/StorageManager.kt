package com.omnicalc.app.data

import android.content.Context
import com.omnicalc.app.engine.AngleUnit
import com.omnicalc.app.engine.GroupingStyle
import com.omnicalc.app.engine.NumberFormatMode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class StorageManager(context: Context) {
    private val file = File(context.filesDir, "omnicalc_state.json")

    data class PersistedData(
        val settings: AppSettings,
        val history: List<HistoryEntry>,
        val memory: List<MemorySlot>
    )

    fun load(): PersistedData {
        if (!file.exists()) return PersistedData(AppSettings(), emptyList(), emptyList())
        return try {
            val root = JSONObject(file.readText())
            val sObj = root.optJSONObject("settings") ?: JSONObject()
            val settings = AppSettings(
                themePreset = runCatching { ThemePreset.valueOf(sObj.optString("themePreset", "OBSIDIAN")) }.getOrDefault(ThemePreset.OBSIDIAN),
                precision = sObj.optInt("precision", 50).coerceIn(10, 5000),
                displayDigits = sObj.optInt("displayDigits", 16).coerceIn(6, 100),
                fixedPlaces = sObj.optInt("fixedPlaces", 4).coerceIn(0, 30),
                formatMode = runCatching { NumberFormatMode.valueOf(sObj.optString("formatMode", "AUTO")) }.getOrDefault(NumberFormatMode.AUTO),
                groupingStyle = runCatching { GroupingStyle.valueOf(sObj.optString("groupingStyle", "WESTERN")) }.getOrDefault(GroupingStyle.WESTERN),
                angleUnit = runCatching { AngleUnit.valueOf(sObj.optString("angleUnit", "DEG")) }.getOrDefault(AngleUnit.DEG),
                fractionPreferred = sObj.optBoolean("fractionPreferred", false),
                hapticsEnabled = sObj.optBoolean("hapticsEnabled", true),
                scientificExpanded = sObj.optBoolean("scientificExpanded", true),
                autoCloseParens = sObj.optBoolean("autoCloseParens", true),
                currencyFrom = sObj.optString("currencyFrom", "USD"),
                currencyTo = sObj.optString("currencyTo", "INR")
            )
            val hArr = root.optJSONArray("history") ?: JSONArray()
            val history = mutableListOf<HistoryEntry>()
            for (i in 0 until hArr.length()) {
                val o = hArr.getJSONObject(i)
                history.add(
                    HistoryEntry(
                        id = o.optLong("id", i.toLong()),
                        expression = o.optString("expression"),
                        result = o.optString("result"),
                        fullResult = o.optString("fullResult", o.optString("result")),
                        altFraction = if (o.has("altFraction") && !o.isNull("altFraction")) o.getString("altFraction") else null,
                        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                        pinned = o.optBoolean("pinned", false),
                        mode = o.optString("mode", "CALC")
                    )
                )
            }
            val mArr = root.optJSONArray("memory") ?: JSONArray()
            val memory = mutableListOf<MemorySlot>()
            for (i in 0 until mArr.length()) {
                val o = mArr.getJSONObject(i)
                memory.add(MemorySlot(o.optString("name", "M"), o.optString("value", "0")))
            }
            PersistedData(settings, history, memory)
        } catch (_: Exception) {
            PersistedData(AppSettings(), emptyList(), emptyList())
        }
    }

    fun save(settings: AppSettings, history: List<HistoryEntry>, memory: List<MemorySlot>) {
        runCatching {
            val root = JSONObject()
            val sObj = JSONObject().apply {
                put("themePreset", settings.themePreset.name)
                put("precision", settings.precision)
                put("displayDigits", settings.displayDigits)
                put("fixedPlaces", settings.fixedPlaces)
                put("formatMode", settings.formatMode.name)
                put("groupingStyle", settings.groupingStyle.name)
                put("angleUnit", settings.angleUnit.name)
                put("fractionPreferred", settings.fractionPreferred)
                put("hapticsEnabled", settings.hapticsEnabled)
                put("scientificExpanded", settings.scientificExpanded)
                put("autoCloseParens", settings.autoCloseParens)
                put("currencyFrom", settings.currencyFrom)
                put("currencyTo", settings.currencyTo)
            }
            root.put("settings", sObj)
            val hArr = JSONArray()
            history.take(500).forEach { h ->
                hArr.put(JSONObject().apply {
                    put("id", h.id)
                    put("expression", h.expression)
                    put("result", h.result)
                    put("fullResult", h.fullResult.take(20_000))
                    put("altFraction", h.altFraction)
                    put("timestamp", h.timestamp)
                    put("pinned", h.pinned)
                    put("mode", h.mode)
                })
            }
            root.put("history", hArr)
            val mArr = JSONArray()
            memory.forEach { m ->
                mArr.put(JSONObject().apply {
                    put("name", m.name)
                    put("value", m.value)
                })
            }
            root.put("memory", mArr)
            file.writeText(root.toString())
        }
    }
}
