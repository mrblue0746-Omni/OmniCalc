package com.omnicalc.app.engine

import java.math.BigInteger
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow

data class AmortizationRow(
    val period: Int,
    val payment: Double,
    val principal: Double,
    val interest: Double,
    val balance: Double
)

data class LoanSummary(
    val monthlyPayment: Double,
    val totalPayment: Double,
    val totalInterest: Double,
    val schedule: List<AmortizationRow>
)

object FinanceEngine {
    fun compoundInterest(
        principal: Double,
        annualRatePercent: Double,
        years: Double,
        compoundsPerYear: Int = 12,
        monthlyContribution: Double = 0.0
    ): Pair<Double, Double> {
        if (!principal.isFinite() || !annualRatePercent.isFinite() || !years.isFinite() || !monthlyContribution.isFinite()) {
            throw CalculationException("Enter valid finite numbers")
        }
        if (principal < 0.0 || annualRatePercent < 0.0 || years < 0.0) {
            throw CalculationException("Principal, rate, and years cannot be negative")
        }
        val r = annualRatePercent / 100.0
        val n = compoundsPerYear.coerceAtLeast(1).toDouble()
        val factor = (1.0 + r / n).pow(n * years)
        val fvPrincipal = principal * factor
        val months = years * 12.0
        val fvContrib = if (monthlyContribution != 0.0 && r != 0.0) {
            val rm = if (compoundsPerYear == 12) r / 12.0 else (1.0 + r / n).pow(n / 12.0) - 1.0
            if (rm == 0.0) monthlyContribution * months
            else monthlyContribution * (((1.0 + rm).pow(months) - 1.0) / rm)
        } else {
            monthlyContribution * months
        }
        val futureValue = fvPrincipal + fvContrib
        val totalContributed = principal + monthlyContribution * months
        return futureValue to (futureValue - totalContributed)
    }

    fun loanAmortization(principal: Double, annualRatePercent: Double, termMonths: Int): LoanSummary {
        if (!principal.isFinite() || !annualRatePercent.isFinite()) {
            throw CalculationException("Enter valid finite numbers")
        }
        if (termMonths <= 0 || principal <= 0.0) throw CalculationException("Principal and term must be positive")
        if (annualRatePercent < 0.0) throw CalculationException("APR cannot be negative")
        val r = (annualRatePercent / 100.0) / 12.0
        val payment = if (r == 0.0) {
            principal / termMonths
        } else {
            principal * (r * (1.0 + r).pow(termMonths)) / ((1.0 + r).pow(termMonths) - 1.0)
        }
        var balance = principal
        var totalInt = 0.0
        val schedule = mutableListOf<AmortizationRow>()
        for (m in 1..termMonths) {
            val interest = balance * r
            val prin = (payment - interest).coerceAtMost(balance)
            balance = (balance - prin).coerceAtLeast(0.0)
            totalInt += interest
            if (m <= 600) {
                schedule.add(AmortizationRow(m, payment, prin, interest, balance))
            }
        }
        return LoanSummary(payment, payment * termMonths, totalInt, schedule)
    }

    fun cagr(startValue: Double, endValue: Double, years: Double): Double {
        if (startValue <= 0.0 || endValue <= 0.0 || years <= 0.0) {
            throw CalculationException("Values and years must be positive for CAGR")
        }
        return ((endValue / startValue).pow(1.0 / years) - 1.0) * 100.0
    }

    fun percentChange(from: Double, to: Double): Double {
        if (from == 0.0) throw CalculationException("Initial value cannot be 0")
        return ((to - from) / from) * 100.0
    }
}

data class DateDiffResult(
    val totalDays: Long,
    val years: Long,
    val months: Long,
    val days: Long,
    val totalWeeks: Double,
    val businessDays: Long,
    val totalHours: Long,
    val totalSeconds: Long
)

object DateTimeEngine {
    fun diff(start: LocalDate, end: LocalDate): DateDiffResult {
        val (a, b) = if (start <= end) start to end else end to start
        val totalDays = ChronoUnit.DAYS.between(a, b)
        val period = a.until(b)
        var biz = 0L
        if (totalDays <= 100_000L) {
            var cur = a
            while (cur < b) {
                if (cur.dayOfWeek != DayOfWeek.SATURDAY && cur.dayOfWeek != DayOfWeek.SUNDAY) biz++
                cur = cur.plusDays(1)
            }
        } else {
            biz = (totalDays * 5L) / 7L
        }
        return DateDiffResult(
            totalDays = totalDays,
            years = period.years.toLong(),
            months = period.months.toLong(),
            days = period.days.toLong(),
            totalWeeks = totalDays / 7.0,
            businessDays = biz,
            totalHours = totalDays * 24L,
            totalSeconds = totalDays * 86_400L
        )
    }

    fun epochToIso(epochSeconds: Long): String = Instant.ofEpochSecond(epochSeconds).toString()
}

enum class BitWidth(val bits: Int?, val label: String) {
    BYTE(8, "8-bit"),
    WORD(16, "16-bit"),
    DWORD(32, "32-bit"),
    QWORD(64, "64-bit"),
    INT128(128, "128-bit"),
    INT256(256, "256-bit"),
    UNLIMITED(null, "∞-bit")
}

object ProgrammerEngine {
    fun maskFor(width: BitWidth, value: BigInteger, signed: Boolean): BigInteger {
        val bits = width.bits ?: return value
        val mask = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
        val unsigned = value.and(mask)
        if (!signed) return unsigned
        val signBit = BigInteger.ONE.shiftLeft(bits - 1)
        return if (unsigned.and(signBit).signum() != 0) {
            unsigned.subtract(BigInteger.ONE.shiftLeft(bits))
        } else {
            unsigned
        }
    }

    fun toUnsignedBits(width: BitWidth, value: BigInteger): BigInteger {
        val bits = width.bits ?: return if (value.signum() < 0) value.abs() else value
        val mask = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
        return value.and(mask)
    }

    fun not(width: BitWidth, value: BigInteger, signed: Boolean): BigInteger =
        maskFor(width, value.not(), signed)

    fun rotateLeft(width: BitWidth, value: BigInteger, shift: Int, signed: Boolean): BigInteger {
        val bits = width.bits ?: return value.shiftLeft(shift)
        val s = Math.floorMod(shift, bits)
        val mask = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
        val u = value.and(mask)
        val res = u.shiftLeft(s).or(u.shiftRight(bits - s)).and(mask)
        return maskFor(width, res, signed)
    }

    fun rotateRight(width: BitWidth, value: BigInteger, shift: Int, signed: Boolean): BigInteger {
        val bits = width.bits ?: return value.shiftRight(shift)
        val s = Math.floorMod(shift, bits)
        val mask = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
        val u = value.and(mask)
        val res = u.shiftRight(s).or(u.shiftLeft(bits - s)).and(mask)
        return maskFor(width, res, signed)
    }

    fun popCount(width: BitWidth, value: BigInteger): Int {
        val u = toUnsignedBits(width, value)
        return u.bitCount()
    }

    fun leadingZeros(width: BitWidth, value: BigInteger): Int {
        val bits = width.bits ?: return 0
        val u = toUnsignedBits(width, value)
        return (bits - u.bitLength()).coerceAtLeast(0)
    }

    fun trailingZeros(value: BigInteger): Int {
        if (value.signum() == 0) return 0
        return value.lowestSetBit
    }

    fun byteSwap(width: BitWidth, value: BigInteger, signed: Boolean): BigInteger {
        val bits = width.bits ?: ((value.bitLength() + 7) / 8 * 8).coerceAtLeast(8)
        val numBytes = bits / 8
        val mask = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
        var u = value.and(mask)
        var out = BigInteger.ZERO
        for (i in 0 until numBytes) {
            out = out.shiftLeft(8).or(u.and(BigInteger.valueOf(0xFF)))
            u = u.shiftRight(8)
        }
        return maskFor(width, out, signed)
    }

    fun formatGrouped(digits: String, groupSize: Int): String {
        if (digits.isEmpty()) return "0"
        val neg = digits.startsWith("-")
        val body = if (neg) digits.substring(1) else digits
        val grouped = body.reversed().chunked(groupSize).joinToString(" ").reversed()
        return if (neg) "-$grouped" else grouped
    }
}
