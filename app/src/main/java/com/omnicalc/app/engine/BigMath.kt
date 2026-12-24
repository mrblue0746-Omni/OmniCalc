package com.omnicalc.app.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs as dAbs
import kotlin.math.ln as dLn
import kotlin.math.pow as dPow

class CalculationException(message: String) : RuntimeException(message)

enum class AngleUnit(val label: String) {
    DEG("DEG"),
    RAD("RAD"),
    GRAD("GRAD")
}

object BigMath {
    const val MIN_PRECISION = 10
    const val MAX_PRECISION = 5000
    const val MAX_EXACT_INT_DIGITS = 50000
    private val TWO_BI = BigInteger.valueOf(2)
    private val THREE_BI = BigInteger.valueOf(3)
    private val FOUR_BI = BigInteger.valueOf(4)
    val TWO: BigDecimal = BigDecimal.valueOf(2)
    val THREE: BigDecimal = BigDecimal.valueOf(3)
    val FOUR: BigDecimal = BigDecimal.valueOf(4)
    val HALF: BigDecimal = BigDecimal("0.5")

    private val piCache = ConcurrentHashMap<Int, BigDecimal>()
    private val eCache = ConcurrentHashMap<Int, BigDecimal>()
    private val ln2Cache = ConcurrentHashMap<Int, BigDecimal>()
    private val ln10Cache = ConcurrentHashMap<Int, BigDecimal>()
    private val phiCache = ConcurrentHashMap<Int, BigDecimal>()

    fun mc(precision: Int): MathContext {
        val p = precision.coerceIn(MIN_PRECISION, MAX_PRECISION + 100)
        return MathContext(p, RoundingMode.HALF_UP)
    }

    private fun workDigits(precision: Int): Int = (precision.coerceIn(MIN_PRECISION, MAX_PRECISION) + 28)

    fun roundTo(x: BigDecimal, precision: Int): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ZERO
        val rounded = x.round(mc(precision))
        return stripTrailingZerosClean(rounded)
    }

    fun stripTrailingZerosClean(x: BigDecimal): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ZERO
        val s = x.stripTrailingZeros()
        // Avoid exponent notation for small normal decimals if unwanted; keep scale cleanly.
        return if (s.signum() == 0) BigDecimal.ZERO else s
    }

    /**
     * Exact Machin-like Stormer formula using BigInteger fixed-point:
     * pi/4 = 44*atan(1/57) + 7*atan(1/239) - 12*atan(1/682) + 24*atan(1/12943)
     */
    fun pi(precision: Int): BigDecimal {
        val target = precision.coerceIn(MIN_PRECISION, MAX_PRECISION) + 20
        val cached = piCache.entries.firstOrNull { it.key >= target }?.value
        if (cached != null) return cached.round(mc(target))

        val scaleDigits = target + 16
        val one = BigInteger.TEN.pow(scaleDigits)
        val quarterPi = atanRecip(57, one).multiply(BigInteger.valueOf(44))
            .add(atanRecip(239, one).multiply(BigInteger.valueOf(7)))
            .subtract(atanRecip(682, one).multiply(BigInteger.valueOf(12)))
            .add(atanRecip(12943, one).multiply(BigInteger.valueOf(24)))
        val piInt = quarterPi.multiply(FOUR_BI)
        val result = BigDecimal(piInt, scaleDigits).round(mc(target))
        piCache[target] = result
        return result
    }

    private fun atanRecip(k: Long, one: BigInteger): BigInteger {
        val kBi = BigInteger.valueOf(k)
        val kSq = kBi.multiply(kBi)
        var term = one.divide(kBi)
        var sum = term
        var n = 1L
        while (term.signum() != 0) {
            term = term.divide(kSq)
            val denom = BigInteger.valueOf(2 * n + 1)
            val contrib = term.divide(denom)
            if (contrib.signum() == 0) break
            sum = if (n % 2L == 1L) sum.subtract(contrib) else sum.add(contrib)
            n++
        }
        return sum
    }

    fun tau(precision: Int): BigDecimal = pi(precision + 4).multiply(TWO, mc(precision + 4))

    fun e(precision: Int): BigDecimal {
        val target = precision.coerceIn(MIN_PRECISION, MAX_PRECISION) + 20
        val cached = eCache.entries.firstOrNull { it.key >= target }?.value
        if (cached != null) return cached.round(mc(target))

        val scaleDigits = target + 12
        val one = BigInteger.TEN.pow(scaleDigits)
        var sum = one
        var term = one
        var n = 1L
        while (term.signum() != 0) {
            term = term.divide(BigInteger.valueOf(n))
            sum = sum.add(term)
            n++
        }
        val result = BigDecimal(sum, scaleDigits).round(mc(target))
        eCache[target] = result
        return result
    }

    fun phi(precision: Int): BigDecimal {
        val target = precision.coerceIn(MIN_PRECISION, MAX_PRECISION) + 20
        val cached = phiCache.entries.firstOrNull { it.key >= target }?.value
        if (cached != null) return cached.round(mc(target))

        val result = BigDecimal.ONE.add(sqrt(BigDecimal.valueOf(5), target + 8))
            .divide(TWO, mc(target))
        phiCache[target] = result
        return result
    }

    fun ln2(precision: Int): BigDecimal {
        val target = precision.coerceIn(MIN_PRECISION, MAX_PRECISION) + 20
        val cached = ln2Cache.entries.firstOrNull { it.key >= target }?.value
        if (cached != null) return cached.round(mc(target))
        // Machin-like identity: ln(2) = 18*atanh(1/26) - 2*atanh(1/4801) + 8*atanh(1/8749)
        val scaleDigits = target + 14
        val one = BigInteger.TEN.pow(scaleDigits)
        val valInt = atanhRecip(26, one).multiply(BigInteger.valueOf(18))
            .subtract(atanhRecip(4801, one).multiply(TWO_BI))
            .add(atanhRecip(8749, one).multiply(BigInteger.valueOf(8)))
        val result = BigDecimal(valInt, scaleDigits).round(mc(target))
        ln2Cache[target] = result
        return result
    }

    fun ln10(precision: Int): BigDecimal {
        val target = precision.coerceIn(MIN_PRECISION, MAX_PRECISION) + 20
        val cached = ln10Cache.entries.firstOrNull { it.key >= target }?.value
        if (cached != null) return cached.round(mc(target))
        // ln(10) = 46*atanh(1/31) + 34*atanh(1/49) + 20*atanh(1/161) ... wait, let's use exact:
        // ln(10) = 3*ln(2) + ln(1.25), and atanh((1.25-1)/(1.25+1)) = atanh(1/9)
        // Or standard formula: ln(10) = 2*(23*atanh(1/47)... wait: 10 = 2^3 * 5/4 -> 3*ln2 + 2*atanh(1/9)
        val scaleDigits = target + 14
        val one = BigInteger.TEN.pow(scaleDigits)
        val ln2Int = ln2(target + 14).movePointRight(scaleDigits).toBigInteger()
        val ln5over4 = atanhRecip(9, one).multiply(TWO_BI)
        val valInt = ln2Int.multiply(THREE_BI).add(ln5over4)
        val result = BigDecimal(valInt, scaleDigits).round(mc(target))
        ln10Cache[target] = result
        return result
    }

    private fun atanhRecip(k: Long, one: BigInteger): BigInteger {
        val kBi = BigInteger.valueOf(k)
        val kSq = kBi.multiply(kBi)
        var term = one.divide(kBi)
        var sum = term
        var n = 1L
        while (term.signum() != 0) {
            term = term.divide(kSq)
            val contrib = term.divide(BigInteger.valueOf(2 * n + 1))
            if (contrib.signum() == 0) break
            sum = sum.add(contrib)
            n++
        }
        return sum
    }

    /**
     * Arbitrary-precision square root using Newton-Raphson with exponent scaling.
     */
    fun sqrt(x: BigDecimal, precision: Int): BigDecimal {
        if (x.signum() < 0) throw CalculationException("Square root of a negative number (use Complex mode or 'i')")
        if (x.signum() == 0) return BigDecimal.ZERO

        val work = workDigits(precision)
        val ctx = mc(work)
        // Scale x into [1, 100) by factoring out 10^(2k)
        val sci = x.round(mc(work))
        val exp10 = sci.precision() - sci.scale() - 1
        val shiftEven = if (exp10 % 2 == 0) exp10 else exp10 - 1
        val mantissa = sci.movePointLeft(shiftEven)

        val d = mantissa.toDouble()
        var guess = if (d.isFinite() && d > 0.0) {
            BigDecimal.valueOf(kotlin.math.sqrt(d))
        } else {
            BigDecimal.ONE
        }

        // Quadratic convergence: double digits each iteration
        var curPrec = 15
        while (curPrec < work + 4) {
            curPrec = (curPrec * 2).coerceAtMost(work + 4)
            val iterCtx = mc(curPrec)
            guess = guess.add(mantissa.divide(guess, iterCtx), iterCtx).multiply(HALF, iterCtx)
        }
        // One final polish
        guess = guess.add(mantissa.divide(guess, ctx), ctx).multiply(HALF, ctx)
        return guess.movePointRight(shiftEven / 2).round(mc(work))
    }

    fun cbrt(x: BigDecimal, precision: Int): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ZERO
        val neg = x.signum() < 0
        val res = nthRootPositive(3, x.abs(), precision)
        return if (neg) res.negate() else res
    }

    fun nthRoot(n: Int, x: BigDecimal, precision: Int): BigDecimal {
        if (n == 0) throw CalculationException("0th root is undefined")
        if (n < 0) return BigDecimal.ONE.divide(nthRoot(-n, x, precision + 8), mc(workDigits(precision)))
        if (x.signum() == 0) return BigDecimal.ZERO
        if (x.signum() < 0) {
            if (n % 2 == 0) throw CalculationException("Even root of a negative number (use complex 'i')")
            return nthRootPositive(n, x.abs(), precision).negate()
        }
        return nthRootPositive(n, x, precision)
    }

    private fun nthRootPositive(n: Int, x: BigDecimal, precision: Int): BigDecimal {
        if (n == 1) return x
        if (n == 2) return sqrt(x, precision)
        val work = workDigits(precision)
        val ctx = mc(work)
        val nBd = BigDecimal.valueOf(n.toLong())
        val nMinus1 = BigDecimal.valueOf((n - 1).toLong())
        val exp10 = x.precision() - x.scale() - 1
        val shift = Math.floorDiv(exp10, n) * n
        val mantissa = x.movePointLeft(shift)

        var guess = BigDecimal.valueOf(mantissa.toDouble().dPow(1.0 / n))
        if (guess.signum() == 0) guess = BigDecimal.ONE
        var curPrec = 15
        while (curPrec < work + 8) {
            curPrec = (curPrec * 2).coerceAtMost(work + 8)
            val iterCtx = mc(curPrec)
            val gPow = intPow(guess, BigInteger.valueOf((n - 1).toLong()), iterCtx)
            val next = nMinus1.multiply(guess, iterCtx)
                .add(mantissa.divide(gPow, iterCtx), iterCtx)
                .divide(nBd, iterCtx)
            guess = next
        }
        return guess.movePointRight(shift / n).round(ctx)
    }

    /**
     * Arbitrary-precision natural logarithm ln(x) for x > 0.
     */
    fun ln(x: BigDecimal, precision: Int): BigDecimal {
        if (x.signum() <= 0) throw CalculationException("Natural logarithm is only defined for positive real numbers")
        if (x.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO

        val work = workDigits(precision) + 12
        val ctx = mc(work)

        // Step 1: reduce by power of 10 so m in [1, 10)
        val exp10 = x.precision() - x.scale() - 1
        var m = x.movePointLeft(exp10)

        // Step 2: reduce by sqrt repeatedly until |m - 1| < 0.05 (fast atanh series!)
        var sqrtCount = 0
        val lower = BigDecimal("0.95")
        val upper = BigDecimal("1.05")
        while (m < lower || m > upper) {
            m = sqrt(m, work)
            sqrtCount++
        }

        // atanh series: ln(m) = 2 * sum_{k=0..} (t^(2k+1)/(2k+1)), t = (m-1)/(m+1)
        val t = m.subtract(BigDecimal.ONE, ctx).divide(m.add(BigDecimal.ONE, ctx), ctx)
        val tSq = t.multiply(t, ctx)
        val eps = BigDecimal.ONE.movePointLeft(work + 4)
        var term = t
        var sum = t
        var k = 1L
        while (true) {
            term = term.multiply(tSq, ctx)
            val contrib = term.divide(BigDecimal.valueOf(2 * k + 1), ctx)
            sum = sum.add(contrib, ctx)
            if (contrib.abs() < eps) break
            k++
        }
        var lnM = sum.multiply(TWO, ctx)
        repeat(sqrtCount) {
            lnM = lnM.multiply(TWO, ctx)
        }
        return if (exp10 != 0) {
            lnM.add(ln10(work).multiply(BigDecimal.valueOf(exp10.toLong()), ctx), ctx).round(mc(work))
        } else {
            lnM.round(mc(work))
        }
    }

    fun log10(x: BigDecimal, precision: Int): BigDecimal {
        val work = workDigits(precision)
        val ctx = mc(work)
        // Fast path for exact powers of 10
        val stripped = x.stripTrailingZeros()
        if (stripped.signum() > 0 && stripped.unscaledValue() == BigInteger.ONE) {
            return BigDecimal.valueOf((-stripped.scale()).toLong())
        }
        return ln(x, work).divide(ln10(work), ctx)
    }

    fun log2(x: BigDecimal, precision: Int): BigDecimal {
        val work = workDigits(precision)
        val ctx = mc(work)
        return ln(x, work).divide(ln2(work), ctx)
    }

    fun logBase(base: BigDecimal, x: BigDecimal, precision: Int): BigDecimal {
        if (base.signum() <= 0 || base.compareTo(BigDecimal.ONE) == 0) {
            throw CalculationException("Logarithm base must be positive and not equal to 1")
        }
        val work = workDigits(precision)
        val ctx = mc(work)
        return ln(x, work).divide(ln(base, work), ctx)
    }

    /**
     * Arbitrary-precision exponential e^x using argument reduction x = k*ln(2) + r, |r| <= 0.5*ln(2).
     */
    fun exp(x: BigDecimal, precision: Int): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ONE
        // Prevent absurd integer magnitude overflow inside BigDecimal scale (int range)
        val approx = x.toDouble()
        if (approx > 2.3e9) throw CalculationException("Exponent overflow (result exceeds 10^(10^9))")
        if (approx < -2.3e9) return BigDecimal.ZERO

        val work = workDigits(precision) + 10
        val ctx = mc(work)
        val ln2Val = ln2(work + 8)
        val kBd = x.divide(ln2Val, mc(work + 8)).setScale(0, RoundingMode.HALF_EVEN)
        val r = x.subtract(kBd.multiply(ln2Val, ctx), ctx)

        // Further halve r a few times for super-fast Taylor convergence
        var halves = 0
        var rSmall = r
        val bound = BigDecimal("0.0625")
        while (rSmall.abs() > bound && halves < 24) {
            rSmall = rSmall.multiply(HALF, ctx)
            halves++
        }

        val eps = BigDecimal.ONE.movePointLeft(work + 4)
        var sum = BigDecimal.ONE
        var term = BigDecimal.ONE
        var n = 1L
        while (true) {
            term = term.multiply(rSmall, ctx).divide(BigDecimal.valueOf(n), ctx)
            sum = sum.add(term, ctx)
            if (term.abs() < eps) break
            n++
        }
        repeat(halves) {
            sum = sum.multiply(sum, ctx)
        }

        val kLong = try {
            kBd.longValueExact()
        } catch (e: ArithmeticException) {
            throw CalculationException("Exponent result too large to represent directly")
        }
        if (kLong == 0L) return sum.round(mc(work))

        val pow2 = intPow(TWO, BigInteger.valueOf(kotlin.math.abs(kLong)), ctx)
        return if (kLong > 0L) {
            sum.multiply(pow2, ctx)
        } else {
            sum.divide(pow2, ctx)
        }
    }

    /**
     * Exact integer exponentiation when result fits safely, otherwise MathContext rounded.
     */
    fun intPowExactOrRounded(base: BigDecimal, exponent: BigInteger, precision: Int): BigDecimal {
        if (exponent.signum() == 0) {
            if (base.signum() == 0) return BigDecimal.ONE // 0^0 convention = 1
            return BigDecimal.ONE
        }
        if (base.signum() == 0) {
            if (exponent.signum() < 0) throw CalculationException("Division by zero (0 raised to negative power)")
            return BigDecimal.ZERO
        }
        if (base.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ONE
        if (base.compareTo(BigDecimal.ONE.negate()) == 0) {
            return if (exponent.abs().testBit(0)) BigDecimal.ONE.negate() else BigDecimal.ONE
        }
        // Check if exact integer power is compact enough
        val stripped = base.stripTrailingZeros()
        val isInt = stripped.scale() <= 0
        if (isInt && exponent.signum() > 0 && exponent <= BigInteger.valueOf(100_000)) {
            val baseBi = stripped.toBigInteger()
            val estDigits = (baseBi.abs().bitLength() * 0.30103 * exponent.toDouble())
            if (estDigits <= MAX_EXACT_INT_DIGITS) {
                return BigDecimal(baseBi.pow(exponent.toInt()))
            }
        }
        if (exponent.signum() < 0) {
            val pos = intPow(base, exponent.negate(), mc(workDigits(precision) + 8))
            return BigDecimal.ONE.divide(pos, mc(workDigits(precision)))
        }
        return intPow(base, exponent, mc(workDigits(precision)))
    }

    fun intPow(base: BigDecimal, exponent: BigInteger, ctx: MathContext): BigDecimal {
        if (exponent.signum() == 0) return BigDecimal.ONE
        var exp = exponent
        var b = base
        if (exp.signum() < 0) {
            exp = exp.negate()
            b = BigDecimal.ONE.divide(b, ctx)
        }
        var result = BigDecimal.ONE
        val bits = exp.bitLength()
        for (i in 0 until bits) {
            if (exp.testBit(i)) {
                result = result.multiply(b, ctx)
            }
            if (i + 1 < bits) {
                b = b.multiply(b, ctx)
            }
        }
        return result
    }

    fun pow(base: BigDecimal, exp: BigDecimal, precision: Int): BigDecimal {
        if (exp.signum() == 0) return BigDecimal.ONE
        val expStripped = exp.stripTrailingZeros()
        if (expStripped.scale() <= 0) {
            // Exact integer exponent
            val expBi = try {
                expStripped.toBigIntegerExact()
            } catch (_: ArithmeticException) {
                null
            }
            if (expBi != null) {
                return intPowExactOrRounded(base, expBi, precision)
            }
        }
        if (base.signum() == 0) {
            if (exp.signum() < 0) throw CalculationException("Division by zero (0 raised to negative power)")
            return BigDecimal.ZERO
        }
        if (base.signum() < 0) {
            // Check if exponent is a rational fraction p/q with odd denominator (e.g. (-8)^(1/3) = -2)
            val frac = Fraction.fromBigDecimalExactOrApprox(exp, BigInteger.valueOf(1000))
            if (frac != null && frac.den.testBit(0) && frac.den < BigInteger.valueOf(1000)) {
                val root = nthRootPositive(frac.den.toInt(), base.abs(), precision + 8)
                val powered = intPowExactOrRounded(root, frac.num, precision)
                return if (frac.num.abs().testBit(0)) powered.negate() else powered
            }
            throw CalculationException("Negative base with non-integer exponent (use complex 'i')")
        }
        val work = workDigits(precision) + 8
        return exp(exp.multiply(ln(base, work), mc(work)), work).round(mc(work))
    }

    fun toRadians(x: BigDecimal, unit: AngleUnit, precision: Int): BigDecimal {
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        return when (unit) {
            AngleUnit.RAD -> x
            AngleUnit.DEG -> x.multiply(pi(work), ctx).divide(BigDecimal.valueOf(180), ctx)
            AngleUnit.GRAD -> x.multiply(pi(work), ctx).divide(BigDecimal.valueOf(200), ctx)
        }
    }

    fun fromRadians(rad: BigDecimal, unit: AngleUnit, precision: Int): BigDecimal {
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        return when (unit) {
            AngleUnit.RAD -> rad
            AngleUnit.DEG -> rad.multiply(BigDecimal.valueOf(180), ctx).divide(pi(work), ctx)
            AngleUnit.GRAD -> rad.multiply(BigDecimal.valueOf(200), ctx).divide(pi(work), ctx)
        }
    }

    private fun reduceRadians(x: BigDecimal, work: Int): BigDecimal {
        val ctx = mc(work + 16)
        val extra = if (x.precision() - x.scale() > 0) (x.precision() - x.scale()).coerceAtMost(2000) else 0
        val piVal = pi(work + extra + 16)
        val twoPi = piVal.multiply(TWO, mc(work + extra + 20))
        val q = x.divideToIntegralValue(twoPi, mc(work + extra + 20))
        var r = x.subtract(q.multiply(twoPi, mc(work + extra + 20)), mc(work + extra + 20))
        if (r > piVal) r = r.subtract(twoPi, ctx)
        if (r < piVal.negate()) r = r.add(twoPi, ctx)
        return r
    }

    private fun sinCosRad(rad: BigDecimal, precision: Int): Pair<BigDecimal, BigDecimal> {
        val work = workDigits(precision) + 12
        val ctx = mc(work)
        var r = reduceRadians(rad, work)
        // Use sin(r) = 3*sin(r/3) - 4*sin^3(r/3) or halving cos(2x) = 2cos^2(x) - 1
        var halvings = 0
        val bound = BigDecimal("0.1")
        while (r.abs() > bound && halvings < 20) {
            r = r.multiply(HALF, ctx)
            halvings++
        }
        val eps = BigDecimal.ONE.movePointLeft(work + 4)
        val rSq = r.multiply(r, ctx)
        // sin series
        var sinSum = r
        var sinTerm = r
        var k = 1L
        while (true) {
            sinTerm = sinTerm.multiply(rSq, ctx).negate()
                .divide(BigDecimal.valueOf((2 * k) * (2 * k + 1)), ctx)
            sinSum = sinSum.add(sinTerm, ctx)
            if (sinTerm.abs() < eps) break
            k++
        }
        // cos series
        var cosSum = BigDecimal.ONE
        var cosTerm = BigDecimal.ONE
        k = 1L
        while (true) {
            cosTerm = cosTerm.multiply(rSq, ctx).negate()
                .divide(BigDecimal.valueOf((2 * k - 1) * (2 * k)), ctx)
            cosSum = cosSum.add(cosTerm, ctx)
            if (cosTerm.abs() < eps) break
            k++
        }
        repeat(halvings) {
            val newSin = TWO.multiply(sinSum, ctx).multiply(cosSum, ctx)
            val newCos = cosSum.multiply(cosSum, ctx).subtract(sinSum.multiply(sinSum, ctx), ctx)
            sinSum = newSin
            cosSum = newCos
        }
        return sinSum to cosSum
    }

    private fun isExactMultipleOf(x: BigDecimal, step: Int): Boolean {
        val rem = x.remainder(BigDecimal.valueOf(step.toLong()))
        return rem.signum() == 0
    }

    fun sin(x: BigDecimal, unit: AngleUnit, precision: Int): BigDecimal {
        if (unit == AngleUnit.DEG && isExactMultipleOf(x, 180)) return BigDecimal.ZERO
        if (unit == AngleUnit.GRAD && isExactMultipleOf(x, 200)) return BigDecimal.ZERO
        if (unit == AngleUnit.DEG) {
            val mod = x.remainder(BigDecimal.valueOf(360)).toDouble()
            if (mod == 30.0 || mod == 150.0 || mod == -210.0 || mod == -330.0) return HALF
            if (mod == -30.0 || mod == -150.0 || mod == 210.0 || mod == 330.0) return HALF.negate()
            if (mod == 90.0 || mod == -270.0) return BigDecimal.ONE
            if (mod == -90.0 || mod == 270.0) return BigDecimal.ONE.negate()
        }
        return sinCosRad(toRadians(x, unit, precision + 8), precision).first
    }

    fun cos(x: BigDecimal, unit: AngleUnit, precision: Int): BigDecimal {
        if (unit == AngleUnit.DEG) {
            val mod = x.remainder(BigDecimal.valueOf(360)).toDouble()
            if (mod == 0.0) return BigDecimal.ONE
            if (mod == 90.0 || mod == -90.0 || mod == 270.0 || mod == -270.0) return BigDecimal.ZERO
            if (mod == 180.0 || mod == -180.0) return BigDecimal.ONE.negate()
            if (mod == 60.0 || mod == -60.0 || mod == 300.0 || mod == -300.0) return HALF
            if (mod == 120.0 || mod == -120.0 || mod == 240.0 || mod == -240.0) return HALF.negate()
        }
        if (unit == AngleUnit.GRAD) {
            val rem = x.remainder(BigDecimal.valueOf(400))
            if (rem.compareTo(BigDecimal.valueOf(100)) == 0 || rem.compareTo(BigDecimal.valueOf(-100)) == 0 ||
                rem.compareTo(BigDecimal.valueOf(300)) == 0 || rem.compareTo(BigDecimal.valueOf(-300)) == 0
            ) return BigDecimal.ZERO
        }
        return sinCosRad(toRadians(x, unit, precision + 8), precision).second
    }

    fun tan(x: BigDecimal, unit: AngleUnit, precision: Int): BigDecimal {
        if (unit == AngleUnit.DEG) {
            val rem = x.remainder(BigDecimal.valueOf(180))
            if (rem.signum() == 0) return BigDecimal.ZERO
            if (rem.compareTo(BigDecimal.valueOf(90)) == 0 || rem.compareTo(BigDecimal.valueOf(-90)) == 0) {
                throw CalculationException("Tangent is undefined at ${x.toPlainString()}°")
            }
            if (rem.compareTo(BigDecimal.valueOf(45)) == 0 || rem.compareTo(BigDecimal.valueOf(-135)) == 0) {
                return BigDecimal.ONE
            }
            if (rem.compareTo(BigDecimal.valueOf(-45)) == 0 || rem.compareTo(BigDecimal.valueOf(135)) == 0) {
                return BigDecimal.ONE.negate()
            }
        }
        val (s, c) = sinCosRad(toRadians(x, unit, precision + 8), precision)
        val tol = BigDecimal.ONE.movePointLeft(precision + 10)
        if (c.abs() <= tol) throw CalculationException("Tangent asymptote (division by zero)")
        return s.divide(c, mc(workDigits(precision)))
    }

    fun atanRad(x: BigDecimal, precision: Int): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ZERO
        val work = workDigits(precision) + 12
        val ctx = mc(work)
        val neg = x.signum() < 0
        var v = x.abs()
        var complement = false
        if (v > BigDecimal.ONE) {
            v = BigDecimal.ONE.divide(v, ctx)
            complement = true
        }
        // Apply half-angle reduction: atan(v) = 2*atan(v / (1 + sqrt(1 + v^2)))
        var doublings = 0
        val threshold = BigDecimal("0.1")
        while (v > threshold && doublings < 10) {
            val denom = BigDecimal.ONE.add(sqrt(BigDecimal.ONE.add(v.multiply(v, ctx), ctx), work), ctx)
            v = v.divide(denom, ctx)
            doublings++
        }
        val eps = BigDecimal.ONE.movePointLeft(work + 4)
        val vSq = v.multiply(v, ctx)
        var term = v
        var sum = v
        var k = 1L
        while (true) {
            term = term.multiply(vSq, ctx).negate()
            val contrib = term.divide(BigDecimal.valueOf(2 * k + 1), ctx)
            sum = sum.add(contrib, ctx)
            if (contrib.abs() < eps) break
            k++
        }
        repeat(doublings) {
            sum = sum.multiply(TWO, ctx)
        }
        if (complement) {
            sum = pi(work).multiply(HALF, ctx).subtract(sum, ctx)
        }
        return if (neg) sum.negate() else sum
    }

    fun atan(x: BigDecimal, unit: AngleUnit, precision: Int): BigDecimal =
        fromRadians(atanRad(x, precision + 8), unit, precision)

    fun atan2(y: BigDecimal, x: BigDecimal, unit: AngleUnit, precision: Int): BigDecimal {
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        val piVal = pi(work)
        val rad = when {
            x.signum() > 0 -> atanRad(y.divide(x, ctx), work)
            x.signum() < 0 && y.signum() >= 0 -> atanRad(y.divide(x, ctx), work).add(piVal, ctx)
            x.signum() < 0 && y.signum() < 0 -> atanRad(y.divide(x, ctx), work).subtract(piVal, ctx)
            x.signum() == 0 && y.signum() > 0 -> piVal.multiply(HALF, ctx)
            x.signum() == 0 && y.signum() < 0 -> piVal.multiply(HALF, ctx).negate()
            else -> BigDecimal.ZERO
        }
        return fromRadians(rad, unit, precision)
    }

    fun asin(x: BigDecimal, unit: AngleUnit, precision: Int): BigDecimal {
        if (x.abs() > BigDecimal.ONE) throw CalculationException("asin domain is [-1, 1]")
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        if (x.compareTo(BigDecimal.ONE) == 0) return fromRadians(pi(work).multiply(HALF, ctx), unit, precision)
        if (x.compareTo(BigDecimal.ONE.negate()) == 0) return fromRadians(pi(work).multiply(HALF, ctx).negate(), unit, precision)
        val denom = sqrt(BigDecimal.ONE.subtract(x.multiply(x, ctx), ctx), work)
        return fromRadians(atanRad(x.divide(denom, ctx), work), unit, precision)
    }

    fun acos(x: BigDecimal, unit: AngleUnit, precision: Int): BigDecimal {
        if (x.abs() > BigDecimal.ONE) throw CalculationException("acos domain is [-1, 1]")
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        val halfPi = pi(work).multiply(HALF, ctx)
        val a = fromRadians(halfPi, unit, precision)
        return a.subtract(asin(x, unit, precision + 8), ctx)
    }

    fun sinh(x: BigDecimal, precision: Int): BigDecimal {
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        val ex = exp(x, work)
        val emx = BigDecimal.ONE.divide(ex, ctx)
        return ex.subtract(emx, ctx).multiply(HALF, ctx)
    }

    fun cosh(x: BigDecimal, precision: Int): BigDecimal {
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        val ex = exp(x, work)
        val emx = BigDecimal.ONE.divide(ex, ctx)
        return ex.add(emx, ctx).multiply(HALF, ctx)
    }

    fun tanh(x: BigDecimal, precision: Int): BigDecimal {
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        if (x.toDouble() > 2000.0) return BigDecimal.ONE
        if (x.toDouble() < -2000.0) return BigDecimal.ONE.negate()
        val e2x = exp(x.multiply(TWO, ctx), work)
        return e2x.subtract(BigDecimal.ONE, ctx).divide(e2x.add(BigDecimal.ONE, ctx), ctx)
    }

    fun asinh(x: BigDecimal, precision: Int): BigDecimal {
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        val absX = x.abs()
        val res = ln(absX.add(sqrt(absX.multiply(absX, ctx).add(BigDecimal.ONE, ctx), work), ctx), work)
        return if (x.signum() < 0) res.negate() else res
    }

    fun acosh(x: BigDecimal, precision: Int): BigDecimal {
        if (x < BigDecimal.ONE) throw CalculationException("acosh domain is [1, ∞)")
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        return ln(x.add(sqrt(x.multiply(x, ctx).subtract(BigDecimal.ONE, ctx), work), ctx), work)
    }

    fun atanh(x: BigDecimal, precision: Int): BigDecimal {
        if (x.abs() >= BigDecimal.ONE) throw CalculationException("atanh domain is (-1, 1)")
        val work = workDigits(precision) + 8
        val ctx = mc(work)
        return HALF.multiply(ln(BigDecimal.ONE.add(x, ctx).divide(BigDecimal.ONE.subtract(x, ctx), ctx), work), ctx)
    }

    /**
     * Exact BigInteger factorial using binary splitting product tree for fast computation.
     */
    fun factorialExact(n: Int): BigInteger {
        if (n < 0) throw CalculationException("Factorial of a negative integer is undefined")
        if (n <= 1) return BigInteger.ONE
        // Estimate digits via Stirling: n*log10(n/e)
        if (n > 20_000) throw CalculationException("Exact factorial > 20,000! exceeds safe memory limit; try gamma(n+1) or lngamma(n+1)")
        return productRange(2, n)
    }

    private fun productRange(lo: Int, hi: Int): BigInteger {
        if (lo > hi) return BigInteger.ONE
        if (lo == hi) return BigInteger.valueOf(lo.toLong())
        if (hi - lo == 1) return BigInteger.valueOf(lo.toLong()).multiply(BigInteger.valueOf(hi.toLong()))
        val mid = (lo + hi) ushr 1
        return productRange(lo, mid).multiply(productRange(mid + 1, hi))
    }

    fun doubleFactorial(n: Int): BigInteger {
        if (n < 0) throw CalculationException("Double factorial of negative integer is undefined")
        if (n <= 1) return BigInteger.ONE
        if (n > 35_000) throw CalculationException("Double factorial limit exceeded (> 35,000!!)")
        var res = BigInteger.ONE
        var i = n
        while (i > 1) {
            res = res.multiply(BigInteger.valueOf(i.toLong()))
            i -= 2
        }
        return res
    }

    /**
     * Gamma function Γ(x): exact for positive integers, Lanczos high-accuracy approximation for real values.
     */
    fun gamma(x: BigDecimal, precision: Int): BigDecimal {
        val stripped = x.stripTrailingZeros()
        if (stripped.scale() <= 0) {
            val n = try { stripped.intValueExact() } catch (_: ArithmeticException) { Int.MAX_VALUE }
            if (n <= 0) throw CalculationException("Gamma function has a pole at non-positive integer $n")
            if (n <= 20_001) return BigDecimal(factorialExact(n - 1))
        }
        val d = x.toDouble()
        if (!d.isFinite()) throw CalculationException("Gamma argument out of double range for non-integer input")
        val res = gammaDouble(d)
        if (!res.isFinite()) throw CalculationException("Gamma overflow for x = ${x.toPlainString()}")
        return BigDecimal.valueOf(res).round(mc(precision.coerceAtMost(15)))
    }

    fun gammaDouble(z: Double): Double {
        if (z < 0.5) {
            val sinPiZ = kotlin.math.sin(Math.PI * z)
            if (dAbs(sinPiZ) < 1e-15) return Double.NaN
            return Math.PI / (sinPiZ * gammaDouble(1.0 - z))
        }
        val p = doubleArrayOf(
            676.5203681218851, -1259.1392167224028, 771.32342877765313,
            -176.61502916214059, 12.507343278686905, -0.13857109526572012,
            9.9843695780195716e-6, 1.5056327351493116e-7
        )
        var x = 0.99999999999980993
        val zm1 = z - 1.0
        for (i in p.indices) x += p[i] / (zm1 + i + 1)
        val t = zm1 + p.size - 0.5
        return kotlin.math.sqrt(2.0 * Math.PI) * t.dPow(zm1 + 0.5) * kotlin.math.exp(-t) * x
    }

    fun lnGammaDouble(z: Double): Double {
        if (z <= 0.0) return Double.NaN
        val p = doubleArrayOf(
            676.5203681218851, -1259.1392167224028, 771.32342877765313,
            -176.61502916214059, 12.507343278686905, -0.13857109526572012,
            9.9843695780195716e-6, 1.5056327351493116e-7
        )
        var x = 0.99999999999980993
        val zm1 = z - 1.0
        for (i in p.indices) x += p[i] / (zm1 + i + 1)
        val t = zm1 + p.size - 0.5
        return 0.5 * dLn(2.0 * Math.PI) + (zm1 + 0.5) * dLn(t) - t + dLn(x)
    }

    fun nCr(n: BigInteger, r: BigInteger): BigInteger {
        if (n.signum() < 0 || r.signum() < 0 || r > n) return BigInteger.ZERO
        val k = if (r.multiply(TWO_BI) > n) n.subtract(r) else r
        if (k > BigInteger.valueOf(50_000)) throw CalculationException("Combination parameter r too large for exact expansion")
        val kInt = k.toInt()
        var res = BigInteger.ONE
        for (i in 1..kInt) {
            res = res.multiply(n.subtract(BigInteger.valueOf((kInt - i).toLong())))
                .divide(BigInteger.valueOf(i.toLong()))
        }
        return res
    }

    fun nPr(n: BigInteger, r: BigInteger): BigInteger {
        if (n.signum() < 0 || r.signum() < 0 || r > n) return BigInteger.ZERO
        if (r > BigInteger.valueOf(20_000)) throw CalculationException("Permutation parameter r too large for exact expansion")
        val rInt = r.toInt()
        var res = BigInteger.ONE
        for (i in 0 until rInt) {
            res = res.multiply(n.subtract(BigInteger.valueOf(i.toLong())))
        }
        return res
    }

    fun gcd(a: BigInteger, b: BigInteger): BigInteger = a.abs().gcd(b.abs())

    fun lcm(a: BigInteger, b: BigInteger): BigInteger {
        if (a.signum() == 0 || b.signum() == 0) return BigInteger.ZERO
        return a.abs().divide(gcd(a, b)).multiply(b.abs())
    }

    /**
     * Fast-doubling exact Fibonacci F(n). Handles negative indices too!
     */
    fun fibonacci(n: Int): BigInteger {
        if (kotlin.math.abs(n) > 100_000) throw CalculationException("Fibonacci index limit is ±100,000")
        if (n == 0) return BigInteger.ZERO
        val neg = n < 0
        val k = kotlin.math.abs(n)
        val (fk, _) = fibPair(k)
        return if (neg && k % 2 == 0) fk.negate() else fk
    }

    private fun fibPair(n: Int): Pair<BigInteger, BigInteger> {
        if (n == 0) return BigInteger.ZERO to BigInteger.ONE
        val (a, b) = fibPair(n ushr 1)
        val c = a.multiply(TWO_BI.multiply(b).subtract(a))
        val d = a.multiply(a).add(b.multiply(b))
        return if ((n and 1) == 0) c to d else d to c.add(d)
    }

    fun floor(x: BigDecimal): BigDecimal = x.setScale(0, RoundingMode.FLOOR)
    fun ceil(x: BigDecimal): BigDecimal = x.setScale(0, RoundingMode.CEILING)
    fun trunc(x: BigDecimal): BigDecimal = x.setScale(0, RoundingMode.DOWN)
    fun roundInt(x: BigDecimal): BigDecimal = x.setScale(0, RoundingMode.HALF_UP)
    fun fracPart(x: BigDecimal): BigDecimal = x.subtract(trunc(x))
    fun mod(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (b.signum() == 0) throw CalculationException("Modulo by zero")
        val q = a.divide(b, 0, RoundingMode.FLOOR)
        return a.subtract(q.multiply(b))
    }
}
