package com.omnicalc.app.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

enum class NumberFormatMode(val label: String) {
    AUTO("AUTO"),
    NORMAL("DEC"),
    SCIENTIFIC("SCI"),
    ENGINEERING("ENG"),
    FRACTION("FRAC"),
    FIXED("FIX")
}

enum class GroupingStyle(val label: String) {
    INDIAN("12,34,567"),
    WESTERN("1,234,567"),
    SPACE("1 234 567"),
    NONE("1234567")
}

data class CalcFormatOptions(
    val precision: Int = 50,
    val displayDigits: Int = 16,
    val fixedPlaces: Int = 4,
    val formatMode: NumberFormatMode = NumberFormatMode.AUTO,
    val groupingStyle: GroupingStyle = GroupingStyle.INDIAN,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val fractionPreferred: Boolean = false
)

sealed class CalcValue {
    data class Real(val value: BigDecimal, val exactFraction: Fraction? = null) : CalcValue()
    data class Complex(val value: ComplexBig) : CalcValue()
    data class Text(val text: String) : CalcValue()
    data class Bool(val value: Boolean) : CalcValue()
    data class Vec(val elements: List<BigDecimal>) : CalcValue()
    data class Mat(val rows: List<List<BigDecimal>>) : CalcValue()

    fun asReal(): BigDecimal = when (this) {
        is Real -> value
        is Complex -> {
            if (value.im.signum() == 0) value.re
            else throw CalculationException("Expected real number, got complex number")
        }
        is Bool -> if (value) BigDecimal.ONE else BigDecimal.ZERO
        else -> throw CalculationException("Expected a real number")
    }

    fun asComplex(): ComplexBig = when (this) {
        is Real -> ComplexBig.ofReal(value)
        is Complex -> value
        is Bool -> ComplexBig.ofReal(if (value) BigDecimal.ONE else BigDecimal.ZERO)
        else -> throw CalculationException("Expected a numeric value")
    }

    fun asBigInteger(): BigInteger {
        val r = asReal().stripTrailingZeros()
        if (r.scale() > 0) throw CalculationException("Expected an integer, got ${r.toPlainString()}")
        return r.toBigIntegerExact()
    }

    fun format(options: CalcFormatOptions, fullPrecision: Boolean = false): String {
        val digits = if (fullPrecision) options.precision else options.displayDigits
        return when (this) {
            is Real -> {
                if ((options.formatMode == NumberFormatMode.FRACTION || options.fractionPreferred) && !fullPrecision) {
                    val f = exactFraction ?: Fraction.fromBigDecimal(value)
                    if (f.den != BigInteger.ONE && f.den.toString().length <= 12) {
                        val err = f.toBigDecimal(30).subtract(value).abs()
                        if (err <= BigDecimal("1e-12").multiply(value.abs().max(BigDecimal.ONE))) {
                            return f.toPrettyString()
                        }
                    }
                }
                NumberFormatter.formatDecimal(
                    value = value,
                    mode = if (fullPrecision) NumberFormatMode.NORMAL else options.formatMode,
                    digits = digits,
                    fixedPlaces = options.fixedPlaces,
                    grouping = options.groupingStyle
                )
            }
            is Complex -> {
                val tol = BigDecimal.ONE.movePointLeft((options.precision - 6).coerceAtLeast(10))
                val rClean = if (value.re.abs() <= tol.multiply(value.im.abs().max(BigDecimal.ONE))) BigDecimal.ZERO else value.re
                val iClean = if (value.im.abs() <= tol.multiply(value.re.abs().max(BigDecimal.ONE))) BigDecimal.ZERO else value.im
                if (iClean.signum() == 0) {
                    return Real(rClean).format(options, fullPrecision)
                }
                val iFmt = NumberFormatter.formatDecimal(
                    iClean.abs(),
                    if (fullPrecision) NumberFormatMode.NORMAL else options.formatMode,
                    digits,
                    options.fixedPlaces,
                    options.groupingStyle
                )
                val iPart = if (iFmt == "1") "i" else "${iFmt}i"
                if (rClean.signum() == 0) {
                    return if (iClean.signum() < 0) "-$iPart" else iPart
                }
                val rFmt = NumberFormatter.formatDecimal(
                    rClean,
                    if (fullPrecision) NumberFormatMode.NORMAL else options.formatMode,
                    digits,
                    options.fixedPlaces,
                    options.groupingStyle
                )
                val sign = if (iClean.signum() < 0) " − " else " + "
                "$rFmt$sign$iPart"
            }
            is Text -> text
            is Bool -> if (value) "true" else "false"
            is Vec -> "[" + elements.joinToString(", ") {
                NumberFormatter.formatDecimal(it, NumberFormatMode.AUTO, digits.coerceAtMost(10), options.fixedPlaces, GroupingStyle.NONE)
            } + "]"
            is Mat -> "[" + rows.joinToString("; ") { row ->
                row.joinToString(", ") {
                    NumberFormatter.formatDecimal(it, NumberFormatMode.AUTO, digits.coerceAtMost(8), options.fixedPlaces, GroupingStyle.NONE)
                }
            } + "]"
        }
    }
}

object NumberFormatter {
    fun formatDecimal(
        value: BigDecimal,
        mode: NumberFormatMode,
        digits: Int,
        fixedPlaces: Int,
        grouping: GroupingStyle
    ): String {
        if (value.signum() == 0) return if (mode == NumberFormatMode.FIXED) BigDecimal.ZERO.setScale(fixedPlaces).toPlainString() else "0"
        val neg = value.signum() < 0
        val rounded = BigMath.roundTo(value.abs(), digits.coerceIn(4, BigMath.MAX_PRECISION))
        val sign = if (neg) "-" else ""
        val plain = rounded.toPlainString()
        val sciExp = rounded.precision() - rounded.scale() - 1

        return when (mode) {
            NumberFormatMode.SCIENTIFIC -> sign + toSci(rounded, digits, 1)
            NumberFormatMode.ENGINEERING -> {
                val engShift = Math.floorMod(sciExp, 3)
                val mantShift = engShift + 1
                sign + toSci(rounded, digits, mantShift)
            }
            NumberFormatMode.FIXED -> {
                val fixed = value.abs().setScale(fixedPlaces.coerceIn(0, 30), RoundingMode.HALF_UP)
                val parts = fixed.toPlainString().split('.')
                val intPart = groupDigits(parts[0], grouping)
                val out = if (parts.size > 1) "$intPart.${parts[1]}" else intPart
                sign + out
            }
            NumberFormatMode.NORMAL -> {
                if (plain.length > 50_000) {
                    sign + toSci(rounded, digits.coerceAtMost(30), 1)
                } else {
                    val parts = plain.split('.')
                    val intPart = groupDigits(parts[0], grouping)
                    sign + if (parts.size > 1) "$intPart.${parts[1]}" else intPart
                }
            }
            NumberFormatMode.AUTO, NumberFormatMode.FRACTION -> {
                val intDigits = sciExp + 1
                if (sciExp >= digits.coerceAtLeast(12) || (sciExp < -6 && rounded.signum() != 0)) {
                    sign + toSci(rounded, digits.coerceAtMost(14), 1)
                } else {
                    val parts = plain.split('.')
                    val intPart = groupDigits(parts[0], grouping)
                    val out = if (parts.size > 1 && intDigits < digits + 4) {
                        "$intPart.${parts[1]}"
                    } else intPart
                    sign + out
                }
            }
        }
    }

    private fun toSci(absVal: BigDecimal, digits: Int, mantissaIntDigits: Int): String {
        val sciExp = absVal.precision() - absVal.scale() - 1
        val targetExp = sciExp - (mantissaIntDigits - 1)
        val mantissa = absVal.movePointLeft(targetExp).round(BigMath.mc(digits.coerceAtLeast(4))).stripTrailingZeros()
        val mStr = mantissa.toPlainString()
        return if (targetExp == 0) mStr else "${mStr}E${if (targetExp > 0) "+" else ""}$targetExp"
    }

    fun groupDigits(intStr: String, style: GroupingStyle): String {
        if (style == GroupingStyle.NONE || intStr.length <= 3) return intStr
        return when (style) {
            GroupingStyle.WESTERN -> intStr.reversed().chunked(3).joinToString(",").reversed()
            GroupingStyle.SPACE -> intStr.reversed().chunked(3).joinToString(" ").reversed()
            GroupingStyle.INDIAN -> {
                if (intStr.length <= 3) return intStr
                val last3 = intStr.takeLast(3)
                val rest = intStr.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
                "$rest,$last3"
            }
            GroupingStyle.NONE -> intStr
        }
    }

    fun groupSignedInt(raw: String, style: GroupingStyle): String {
        val trimmed = raw.trim()
        val neg = trimmed.startsWith("-")
        val body = if (neg) trimmed.substring(1) else trimmed
        if (body.isEmpty() || !body.all(Char::isDigit)) return raw
        val grouped = groupDigits(body, style)
        return if (neg) "-$grouped" else grouped
    }

    fun stripGrouping(raw: String): String =
        raw.replace(",", "").replace(" ", "").replace("\u00A0", "").trim()
}
