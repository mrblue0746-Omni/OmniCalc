package com.omnicalc.app.data

import android.content.Context
import com.omnicalc.app.engine.AngleUnit
import com.omnicalc.app.engine.GroupingStyle
import com.omnicalc.app.engine.NumberFormatMode
import com.omnicalc.app.engine.UserFunction
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class StorageManager(private val file: File) {
    constructor(context: Context) : this(File(context.filesDir, "omnicalc_state.json"))

    private val writeLock = Any()

    data class PersistedData(
        val settings: AppSettings = AppSettings(),
        val history: List<HistoryEntry> = emptyList(),
        val memory: List<MemorySlot> = emptyList(),
        val equations: List<GraphEquation>? = null,
        val sliders: List<GraphSlider>? = null,
        val programmer: ProgrammerState? = null,
        val consoleEntries: List<ConsoleEntry>? = null,
        val userVars: Map<String, String> = emptyMap(),
        val userFunctions: List<UserFunction> = emptyList()
    )

    fun load(): PersistedData {
        if (!file.exists()) return PersistedData()
        return try {
            val root = JSONObject(file.readText())
            val sObj = root.optJSONObject("settings") ?: JSONObject()
            val settings = AppSettings(
                themePreset = runCatching { ThemePreset.valueOf(sObj.optString("themePreset", "OBSIDIAN")) }.getOrDefault(ThemePreset.OBSIDIAN),
                precision = sObj.optInt("precision", 50).coerceIn(10, 5000),
                displayDigits = sObj.optInt("displayDigits", 16).coerceIn(6, 100),
                fixedPlaces = sObj.optInt("fixedPlaces", 4).coerceIn(0, 30),
                formatMode = runCatching { NumberFormatMode.valueOf(sObj.optString("formatMode", "AUTO")) }.getOrDefault(NumberFormatMode.AUTO),
                groupingStyle = runCatching { GroupingStyle.valueOf(sObj.optString("groupingStyle", "INDIAN")) }.getOrDefault(GroupingStyle.INDIAN),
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
            val equations = if (root.has("equations")) {
                val eqArr = root.optJSONArray("equations") ?: JSONArray()
                buildList<GraphEquation> {
                    for (i in 0 until eqArr.length()) {
                        val o = eqArr.getJSONObject(i)
                        val plotType = runCatching { GraphPlotType.valueOf(o.optString("type", "CARTESIAN")) }
                            .getOrDefault(GraphPlotType.CARTESIAN)
                        add(
                            GraphEquation(
                                id = o.optLong("id", i.toLong() + 1L),
                                expr = o.optString("expr", ""),
                                exprY = o.optString("exprY", ""),
                                colorHex = o.optLong("colorHex", 0xFF38BDF8),
                                visible = o.optBoolean("visible", true),
                                type = plotType
                            )
                        )
                    }
                }
            } else null

            val sliders = if (root.has("sliders")) {
                val slArr = root.optJSONArray("sliders") ?: JSONArray()
                buildList<GraphSlider> {
                    for (i in 0 until slArr.length()) {
                        val o = slArr.getJSONObject(i)
                        val name = o.optString("name", "")
                        if (name.isNotBlank()) {
                            val min = o.optDouble("min", -10.0)
                            val max = o.optDouble("max", 10.0)
                            val value = o.optDouble("value", 1.0)
                            if (min.isFinite() && max.isFinite() && min < max && value.isFinite()) {
                                add(GraphSlider(name, value.coerceIn(min, max), min, max))
                            }
                        }
                    }
                }
            } else null

            val programmer = root.optJSONObject("programmer")?.let { o ->
                ProgrammerState(
                    value = o.optString("value", "3405691582"),
                    bitWidthName = o.optString("bitWidthName", "DWORD"),
                    signed = o.optBoolean("signed", false),
                    base = o.optInt("base", 16).coerceIn(2, 62)
                )
            }

            val consoleEntries = if (root.has("consoleEntries")) {
                val cArr = root.optJSONArray("consoleEntries") ?: JSONArray()
                buildList<ConsoleEntry> {
                    for (i in 0 until cArr.length()) {
                        val o = cArr.getJSONObject(i)
                        add(
                            ConsoleEntry(
                                id = o.optLong("id", i.toLong() + 1L),
                                input = o.optString("input", ""),
                                output = o.optString("output", ""),
                                isError = o.optBoolean("isError", false),
                                altInfo = if (o.has("altInfo") && !o.isNull("altInfo")) o.getString("altInfo") else null
                            )
                        )
                    }
                }
            } else null

            val userVars = linkedMapOf<String, String>()
            root.optJSONObject("userVars")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k, "")
                    if (k.isNotBlank() && v.isNotBlank()) userVars[k] = v
                }
            }

            val userFunctions = mutableListOf<UserFunction>()
            root.optJSONArray("userFunctions")?.let { fArr ->
                for (i in 0 until fArr.length()) {
                    val o = fArr.getJSONObject(i)
                    val name = o.optString("name", "")
                    val body = o.optString("body", "")
                    val paramsArr = o.optJSONArray("params") ?: JSONArray()
                    val params = buildList {
                        for (j in 0 until paramsArr.length()) add(paramsArr.getString(j))
                    }
                    if (name.isNotBlank() && body.isNotBlank()) {
                        userFunctions.add(UserFunction(name, params, body))
                    }
                }
            }

            PersistedData(settings, history, memory, equations, sliders, programmer, consoleEntries, userVars, userFunctions)
        } catch (_: Exception) {
            PersistedData()
        }
    }

    fun save(data: PersistedData) {
        synchronized(writeLock) {
            runCatching {
                val root = JSONObject()
                val sObj = JSONObject().apply {
                    put("themePreset", data.settings.themePreset.name)
                    put("precision", data.settings.precision)
                    put("displayDigits", data.settings.displayDigits)
                    put("fixedPlaces", data.settings.fixedPlaces)
                    put("formatMode", data.settings.formatMode.name)
                    put("groupingStyle", data.settings.groupingStyle.name)
                    put("angleUnit", data.settings.angleUnit.name)
                    put("fractionPreferred", data.settings.fractionPreferred)
                    put("hapticsEnabled", data.settings.hapticsEnabled)
                    put("scientificExpanded", data.settings.scientificExpanded)
                    put("autoCloseParens", data.settings.autoCloseParens)
                    put("currencyFrom", data.settings.currencyFrom)
                    put("currencyTo", data.settings.currencyTo)
                }
                root.put("settings", sObj)

                val hArr = JSONArray()
                data.history.take(500).forEach { h ->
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
                data.memory.forEach { m ->
                    mArr.put(JSONObject().apply {
                        put("name", m.name)
                        put("value", m.value)
                    })
                }
                root.put("memory", mArr)

                data.equations?.let { eqs ->
                    val eqArr = JSONArray()
                    eqs.forEach { eq ->
                        eqArr.put(JSONObject().apply {
                            put("id", eq.id)
                            put("expr", eq.expr)
                            put("exprY", eq.exprY)
                            put("colorHex", eq.colorHex)
                            put("visible", eq.visible)
                            put("type", eq.type.name)
                        })
                    }
                    root.put("equations", eqArr)
                }

                data.sliders?.let { sls ->
                    val slArr = JSONArray()
                    sls.forEach { sl ->
                        slArr.put(JSONObject().apply {
                            put("name", sl.name)
                            put("value", sl.value)
                            put("min", sl.min)
                            put("max", sl.max)
                        })
                    }
                    root.put("sliders", slArr)
                }

                data.programmer?.let { p ->
                    root.put("programmer", JSONObject().apply {
                        put("value", p.value)
                        put("bitWidthName", p.bitWidthName)
                        put("signed", p.signed)
                        put("base", p.base)
                    })
                }

                data.consoleEntries?.let { entries ->
                    val cArr = JSONArray()
                    entries.takeLast(120).forEach { c ->
                        cArr.put(JSONObject().apply {
                            put("id", c.id)
                            put("input", c.input)
                            put("output", c.output.take(20_000))
                            put("isError", c.isError)
                            put("altInfo", c.altInfo)
                        })
                    }
                    root.put("consoleEntries", cArr)
                }

                if (data.userVars.isNotEmpty()) {
                    val vObj = JSONObject()
                    data.userVars.forEach { (k, v) -> vObj.put(k, v.take(5_000)) }
                    root.put("userVars", vObj)
                }

                if (data.userFunctions.isNotEmpty()) {
                    val fArr = JSONArray()
                    data.userFunctions.forEach { fn ->
                        fArr.put(JSONObject().apply {
                            put("name", fn.name)
                            put("params", JSONArray(fn.params))
                            put("body", fn.body)
                        })
                    }
                    root.put("userFunctions", fArr)
                }

                writeAtomically(file, root.toString())
            }
        }
    }

    internal companion object {
        fun writeAtomically(target: File, content: String) {
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(content)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
    }
}
