package com.omnicalc.app.data

import com.omnicalc.app.engine.AngleUnit
import com.omnicalc.app.engine.CalcFormatOptions
import com.omnicalc.app.engine.GroupingStyle
import com.omnicalc.app.engine.NumberFormatMode

enum class AppMode(val title: String, val shortTitle: String, val subtitle: String) {
    CALCULATOR("Scientific", "Calc", "Arbitrary precision, complex & fractions"),
    GRAPH("Graphing", "Graph", "Cartesian, polar, parametric & sliders"),
    PROGRAMMER("Programmer", "Prog", "Unlimited-bit, bit grid & bases 2–62"),
    MATRIX("Matrix & Vec", "Matrix", "Any M×N, inverse, RREF, solve & 3D vec"),
    STATS("Statistics", "Stats", "Describe, regressions & distributions"),
    CONVERTER("Converter", "Units", "14 categories & 28 physical constants"),
    CURRENCY("Currency", "Currency", "Live & offline rates for 160+ currencies"),
    FINANCE("Finance & Date", "Finance", "Compound, loan schedule, CAGR & dates"),
    NUMBER_THEORY("Number Theory", "Theory", "Primes, factors, CRT, modular & base-N"),
    CONSOLE("REPL Console", "Console", "Notebook, calculus, CAS & custom funcs")
}

enum class ThemePreset(val label: String) {
    OBSIDIAN("Obsidian"),
    AMOLED("AMOLED"),
    MIDNIGHT("Indigo"),
    DYNAMIC("Dynamic"),
    PAPER("Light")
}

data class AppSettings(
    val themePreset: ThemePreset = ThemePreset.OBSIDIAN,
    val precision: Int = 50,
    val displayDigits: Int = 16,
    val fixedPlaces: Int = 4,
    val formatMode: NumberFormatMode = NumberFormatMode.AUTO,
    val groupingStyle: GroupingStyle = GroupingStyle.INDIAN,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val fractionPreferred: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val scientificExpanded: Boolean = true,
    val autoCloseParens: Boolean = true,
    val currencyFrom: String = "USD",
    val currencyTo: String = "INR"
) {
    fun toFormatOptions() = CalcFormatOptions(
        precision = precision,
        displayDigits = displayDigits,
        fixedPlaces = fixedPlaces,
        formatMode = formatMode,
        groupingStyle = groupingStyle,
        angleUnit = angleUnit,
        fractionPreferred = fractionPreferred
    )
}

data class HistoryEntry(
    val id: Long,
    val expression: String,
    val result: String,
    val fullResult: String,
    val altFraction: String? = null,
    val timestamp: Long,
    val pinned: Boolean = false,
    val mode: String = "CALC"
)

data class MemorySlot(
    val name: String,
    val value: String
)

enum class GraphPlotType(val label: String) {
    CARTESIAN("y = f(x)"),
    CARTESIAN_Y("x = f(y)"),
    POLAR("r = f(θ)"),
    PARAMETRIC("x(t), y(t)")
}

data class GraphEquation(
    val id: Long,
    val expr: String,
    val exprY: String = "",
    val colorHex: Long,
    val visible: Boolean = true,
    val type: GraphPlotType = GraphPlotType.CARTESIAN
)

data class GraphSlider(
    val name: String,
    val value: Double,
    val min: Double = -10.0,
    val max: Double = 10.0
)

data class ConsoleEntry(
    val id: Long,
    val input: String,
    val output: String,
    val isError: Boolean = false,
    val altInfo: String? = null
)

data class ProgrammerState(
    val value: String = "3405691582",
    val bitWidthName: String = "DWORD",
    val signed: Boolean = false,
    val base: Int = 16
)
