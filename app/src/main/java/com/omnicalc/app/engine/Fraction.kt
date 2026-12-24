package com.omnicalc.app.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

/**
 * Exact rational number p/q kept in reduced lowest terms with positive denominator.
 */
data class Fraction(val num: BigInteger, val den: BigInteger) : Comparable<Fraction> {
    init {
        require(den.signum() != 0) { "Fraction denominator cannot be zero" }
    }

    val isInteger: Boolean get() = den == BigInteger.ONE

    operator fun plus(o: Fraction): Fraction =
        of(num.multiply(o.den).add(o.num.multiply(den)), den.multiply(o.den))

    operator fun minus(o: Fraction): Fraction =
        of(num.multiply(o.den).subtract(o.num.multiply(den)), den.multiply(o.den))

    operator fun times(o: Fraction): Fraction =
        of(num.multiply(o.num), den.multiply(o.den))

    operator fun div(o: Fraction): Fraction {
        if (o.num.signum() == 0) throw CalculationException("Division by zero")
        return of(num.multiply(o.den), den.multiply(o.num))
    }

    operator fun unaryMinus(): Fraction = Fraction(num.negate(), den)

    fun abs(): Fraction = Fraction(num.abs(), den)

    fun pow(exp: Int): Fraction {
        return when {
            exp == 0 -> ONE
            exp > 0 -> of(num.pow(exp), den.pow(exp))
            else -> {
                if (num.signum() == 0) throw CalculationException("Division by zero")
                val e = -exp
                of(den.pow(e), num.pow(e))
            }
        }
    }

    fun toBigDecimal(precision: Int = 50): BigDecimal =
        BigDecimal(num).divide(BigDecimal(den), BigMath.mc(precision))

    fun toPrettyString(): String {
        if (den == BigInteger.ONE) return num.toString()
        return "$num/$den"
    }

    fun toMixedString(): String {
        if (den == BigInteger.ONE || num.abs() < den) return toPrettyString()
        val (whole, rem) = num.divideAndRemainder(den)
        return if (rem.signum() == 0) whole.toString() else "$whole ${rem.abs()}/$den"
    }

    override fun compareTo(other: Fraction): Int =
        num.multiply(other.den).compareTo(other.num.multiply(den))

    companion object {
        val ZERO = Fraction(BigInteger.ZERO, BigInteger.ONE)
        val ONE = Fraction(BigInteger.ONE, BigInteger.ONE)

        fun of(num: BigInteger, den: BigInteger = BigInteger.ONE): Fraction {
            if (den.signum() == 0) throw CalculationException("Fraction denominator cannot be zero")
            if (num.signum() == 0) return ZERO
            val g = num.abs().gcd(den.abs())
            var n = num.divide(g)
            var d = den.divide(g)
            if (d.signum() < 0) {
                n = n.negate()
                d = d.negate()
            }
            return Fraction(n, d)
        }

        fun fromLong(n: Long, d: Long = 1L): Fraction =
            of(BigInteger.valueOf(n), BigInteger.valueOf(d))

        /**
         * Continued-fraction best rational approximation with bounded denominator.
         * Ideal for turning 0.333333333333 -> 1/3 or 0.142857142857 -> 1/7.
         */
        fun fromBigDecimal(
            value: BigDecimal,
            maxDenominator: BigInteger = BigInteger.valueOf(1_000_000_000L)
        ): Fraction {
            if (value.signum() == 0) return ZERO
            val neg = value.signum() < 0
            val x0 = value.abs()
            // Exact check for terminating short decimals
            val stripped = x0.stripTrailingZeros()
            if (stripped.scale() <= 0) {
                val n = stripped.toBigInteger()
                return Fraction(if (neg) n.negate() else n, BigInteger.ONE)
            }
            if (stripped.scale() <= 12) {
                val exactDen = BigInteger.TEN.pow(stripped.scale())
                if (exactDen <= maxDenominator) {
                    val exact = of(stripped.unscaledValue(), exactDen)
                    return if (neg) -exact else exact
                }
            }

            // Continued fractions expansion
            var x = x0
            var hPrev = BigInteger.ZERO
            var hCurr = BigInteger.ONE
            var kPrev = BigInteger.ONE
            var kCurr = BigInteger.ZERO
            val mc = MathContext(40)
            val eps = BigDecimal("1e-18")
            var best = Fraction(x0.toBigInteger(), BigInteger.ONE)

            for (i in 0 until 64) {
                val a = x.toBigInteger()
                val hNext = a.multiply(hCurr).add(hPrev)
                val kNext = a.multiply(kCurr).add(kPrev)
                if (kNext > maxDenominator) break
                hPrev = hCurr
                hCurr = hNext
                kPrev = kCurr
                kCurr = kNext
                best = of(hCurr, kCurr)
                val err = best.toBigDecimal(40).subtract(x0).abs()
                if (err <= eps.multiply(x0.max(BigDecimal.ONE))) break
                val frac = x.subtract(BigDecimal(a))
                if (frac.signum() == 0) break
                x = BigDecimal.ONE.divide(frac, mc)
            }
            return if (neg) -best else best
        }

        fun fromBigDecimalExactOrApprox(
            value: BigDecimal,
            maxDen: BigInteger = BigInteger.valueOf(1000L)
        ): Fraction? {
            val f = fromBigDecimal(value, maxDen)
            val diff = f.toBigDecimal(30).subtract(value).abs()
            return if (diff < BigDecimal("1e-12")) f else null
        }
    }
}
