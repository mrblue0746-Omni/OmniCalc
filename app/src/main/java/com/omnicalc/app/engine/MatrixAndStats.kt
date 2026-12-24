package com.omnicalc.app.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.*

typealias Matrix = List<List<BigDecimal>>

object MatrixEngine {
    private val ctx = MathContext(40, RoundingMode.HALF_UP)

    fun rows(m: Matrix) = m.size
    fun cols(m: Matrix) = if (m.isEmpty()) 0 else m[0].size

    fun identity(n: Int): Matrix = List(n) { r ->
        List(n) { c -> if (r == c) BigDecimal.ONE else BigDecimal.ZERO }
    }

    fun add(a: Matrix, b: Matrix): Matrix {
        checkSameDims(a, b, "addition")
        return List(rows(a)) { r -> List(cols(a)) { c -> a[r][c].add(b[r][c], ctx) } }
    }

    fun sub(a: Matrix, b: Matrix): Matrix {
        checkSameDims(a, b, "subtraction")
        return List(rows(a)) { r -> List(cols(a)) { c -> a[r][c].subtract(b[r][c], ctx) } }
    }

    fun scalarMul(a: Matrix, k: BigDecimal): Matrix =
        a.map { row -> row.map { it.multiply(k, ctx) } }

    fun multiply(a: Matrix, b: Matrix): Matrix {
        if (cols(a) != rows(b)) {
            throw CalculationException("Cannot multiply ${rows(a)}×${cols(a)} with ${rows(b)}×${cols(b)}")
        }
        val m = rows(a)
        val n = cols(b)
        val kLen = cols(a)
        return List(m) { r ->
            List(n) { c ->
                var sum = BigDecimal.ZERO
                for (k in 0 until kLen) {
                    sum = sum.add(a[r][k].multiply(b[k][c], ctx), ctx)
                }
                cleanZero(sum)
            }
        }
    }

    fun transpose(a: Matrix): Matrix {
        if (a.isEmpty()) return emptyList()
        return List(cols(a)) { c -> List(rows(a)) { r -> a[r][c] } }
    }

    fun trace(a: Matrix): BigDecimal {
        checkSquare(a, "trace")
        var sum = BigDecimal.ZERO
        for (i in a.indices) sum = sum.add(a[i][i], ctx)
        return cleanZero(sum)
    }

    fun power(a: Matrix, exp: Int): Matrix {
        checkSquare(a, "power")
        if (exp == 0) return identity(rows(a))
        var e = exp
        var base = a
        if (e < 0) {
            base = inverse(a)
            e = -e
        }
        var res = identity(rows(a))
        while (e > 0) {
            if ((e and 1) == 1) res = multiply(res, base)
            e = e ushr 1
            if (e > 0) base = multiply(base, base)
        }
        return res
    }

    fun determinant(a: Matrix): BigDecimal {
        checkSquare(a, "determinant")
        val n = rows(a)
        if (n == 0) return BigDecimal.ONE
        if (n == 1) return a[0][0]
        if (n == 2) return cleanZero(a[0][0].multiply(a[1][1], ctx).subtract(a[0][1].multiply(a[1][0], ctx), ctx))
        val m = a.map { it.toMutableList() }.toMutableList()
        var det = BigDecimal.ONE
        var swaps = 0
        for (col in 0 until n) {
            var pivotRow = col
            var maxAbs = m[col][col].abs()
            for (r in col + 1 until n) {
                val cand = m[r][col].abs()
                if (cand > maxAbs) {
                    maxAbs = cand
                    pivotRow = r
                }
            }
            if (maxAbs < BigDecimal("1e-30")) return BigDecimal.ZERO
            if (pivotRow != col) {
                val tmp = m[col]; m[col] = m[pivotRow]; m[pivotRow] = tmp
                swaps++
            }
            val pivot = m[col][col]
            det = det.multiply(pivot, ctx)
            for (r in col + 1 until n) {
                val factor = m[r][col].divide(pivot, ctx)
                for (c in col until n) {
                    m[r][c] = m[r][c].subtract(factor.multiply(m[col][c], ctx), ctx)
                }
            }
        }
        if (swaps % 2 == 1) det = det.negate()
        return cleanZero(det)
    }

    fun inverse(a: Matrix): Matrix {
        checkSquare(a, "inverse")
        val n = rows(a)
        val aug = MutableList(n) { r ->
            MutableList(2 * n) { c ->
                when {
                    c < n -> a[r][c]
                    c - n == r -> BigDecimal.ONE
                    else -> BigDecimal.ZERO
                }
            }
        }
        for (col in 0 until n) {
            var pivotRow = col
            var maxAbs = aug[col][col].abs()
            for (r in col + 1 until n) {
                val cand = aug[r][col].abs()
                if (cand > maxAbs) {
                    maxAbs = cand
                    pivotRow = r
                }
            }
            if (maxAbs < BigDecimal("1e-28")) {
                throw CalculationException("Matrix is singular (determinant = 0) and has no inverse")
            }
            if (pivotRow != col) {
                val tmp = aug[col]; aug[col] = aug[pivotRow]; aug[pivotRow] = tmp
            }
            val pivot = aug[col][col]
            for (c in 0 until 2 * n) {
                aug[col][c] = aug[col][c].divide(pivot, ctx)
            }
            for (r in 0 until n) {
                if (r == col) continue
                val factor = aug[r][col]
                if (factor.signum() == 0) continue
                for (c in 0 until 2 * n) {
                    aug[r][c] = aug[r][c].subtract(factor.multiply(aug[col][c], ctx), ctx)
                }
            }
        }
        return aug.map { row -> row.subList(n, 2 * n).map { cleanZero(it) } }
    }

    fun rref(a: Matrix): Matrix {
        val m = rows(a)
        val n = cols(a)
        val mat = a.map { it.toMutableList() }.toMutableList()
        var lead = 0
        for (r in 0 until m) {
            if (lead >= n) break
            var i = r
            while (i < m && mat[i][lead].abs() < BigDecimal("1e-28")) {
                i++
            }
            if (i == m) {
                lead++
                if (lead < n) continue else break
            }
            val tmp = mat[i]; mat[i] = mat[r]; mat[r] = tmp
            val lv = mat[r][lead]
            for (j in 0 until n) mat[r][j] = mat[r][j].divide(lv, ctx)
            for (k in 0 until m) {
                if (k != r) {
                    val lv2 = mat[k][lead]
                    for (j in 0 until n) {
                        mat[k][j] = mat[k][j].subtract(lv2.multiply(mat[r][j], ctx), ctx)
                    }
                }
            }
            lead++
        }
        return mat.map { row -> row.map { cleanZero(it) } }
    }

    fun rank(a: Matrix): Int {
        val r = rref(a)
        return r.count { row -> row.any { it.abs() > BigDecimal("1e-20") } }
    }

    fun solveLinearSystem(a: Matrix, b: List<BigDecimal>): List<BigDecimal> {
        checkSquare(a, "linear system")
        val n = rows(a)
        if (b.size != n) throw CalculationException("RHS vector must have length $n")
        val aug = MutableList(n) { r ->
            (a[r] + b[r]).toMutableList()
        }
        for (col in 0 until n) {
            var pivotRow = col
            var maxAbs = aug[col][col].abs()
            for (r in col + 1 until n) {
                val cand = aug[r][col].abs()
                if (cand > maxAbs) { maxAbs = cand; pivotRow = r }
            }
            if (maxAbs < BigDecimal("1e-26")) {
                throw CalculationException("System is singular or has infinitely many solutions")
            }
            val tmp = aug[col]; aug[col] = aug[pivotRow]; aug[pivotRow] = tmp
            val pivot = aug[col][col]
            for (c in col..n) aug[col][c] = aug[col][c].divide(pivot, ctx)
            for (r in 0 until n) {
                if (r == col) continue
                val f = aug[r][col]
                for (c in col..n) aug[r][c] = aug[r][c].subtract(f.multiply(aug[col][c], ctx), ctx)
            }
        }
        return aug.map { cleanZero(it[n]) }
    }

    fun eigenvalues2x2(a: Matrix): Pair<ComplexBig, ComplexBig> {
        if (rows(a) != 2 || cols(a) != 2) throw CalculationException("Closed-form eigenvalues require a 2×2 matrix")
        val tr = trace(a)
        val det = determinant(a)
        val disc = tr.multiply(tr, ctx).subtract(BigDecimal.valueOf(4).multiply(det, ctx), ctx)
        val root = ComplexBig.ofReal(disc).sqrt(30)
        val two = ComplexBig.ofReal(BigMath.TWO)
        val trC = ComplexBig.ofReal(tr)
        return trC.add(root, 30).div(two, 30) to trC.sub(root, 30).div(two, 30)
    }

    fun dot(a: List<BigDecimal>, b: List<BigDecimal>): BigDecimal {
        if (a.size != b.size) throw CalculationException("Vectors must have equal length")
        return a.indices.fold(BigDecimal.ZERO) { acc, i -> acc.add(a[i].multiply(b[i], ctx), ctx) }
    }

    fun cross3(a: List<BigDecimal>, b: List<BigDecimal>): List<BigDecimal> {
        if (a.size != 3 || b.size != 3) throw CalculationException("Cross product requires 3D vectors")
        return listOf(
            a[1].multiply(b[2], ctx).subtract(a[2].multiply(b[1], ctx), ctx),
            a[2].multiply(b[0], ctx).subtract(a[0].multiply(b[2], ctx), ctx),
            a[0].multiply(b[1], ctx).subtract(a[1].multiply(b[0], ctx), ctx)
        ).map { cleanZero(it) }
    }

    fun magnitude(v: List<BigDecimal>): BigDecimal = BigMath.sqrt(dot(v, v), 30)

    fun angleBetween(a: List<BigDecimal>, b: List<BigDecimal>, unit: AngleUnit): BigDecimal {
        val m = magnitude(a).multiply(magnitude(b), ctx)
        if (m.signum() == 0) throw CalculationException("Angle with zero vector is undefined")
        val cosVal = dot(a, b).divide(m, ctx).coerceIn(BigDecimal.ONE.negate(), BigDecimal.ONE)
        return BigMath.acos(cosVal, unit, 24)
    }

    fun formatMatrix(m: Matrix, digits: Int = 8): String =
        m.joinToString("\n") { row ->
            "[ " + row.joinToString("  ") {
                NumberFormatter.formatDecimal(cleanZero(it), NumberFormatMode.AUTO, digits, 4, GroupingStyle.NONE)
            } + " ]"
        }

    private fun checkSameDims(a: Matrix, b: Matrix, op: String) {
        if (rows(a) != rows(b) || cols(a) != cols(b)) {
            throw CalculationException("Dimension mismatch for $op: ${rows(a)}×${cols(a)} vs ${rows(b)}×${cols(b)}")
        }
    }

    private fun checkSquare(a: Matrix, op: String) {
        if (a.isEmpty() || rows(a) != cols(a)) {
            throw CalculationException("Square matrix required for $op")
        }
    }

    private fun cleanZero(x: BigDecimal): BigDecimal =
        if (x.abs() < BigDecimal("1e-28")) BigDecimal.ZERO else BigMath.stripTrailingZerosClean(x)
}

data class DescriptiveStats(
    val count: Int,
    val sum: Double,
    val mean: Double,
    val geoMean: Double?,
    val harmonicMean: Double?,
    val median: Double,
    val mode: List<Double>,
    val min: Double,
    val max: Double,
    val range: Double,
    val q1: Double,
    val q3: Double,
    val iqr: Double,
    val varSample: Double,
    val varPop: Double,
    val stdSample: Double,
    val stdPop: Double,
    val skewness: Double,
    val kurtosis: Double
)

data class RegressionResult(
    val type: String,
    val equation: String,
    val r2: Double,
    val predict: (Double) -> Double
)

object StatsEngine {
    fun describe(data: List<Double>): DescriptiveStats {
        if (data.isEmpty()) throw CalculationException("Dataset is empty")
        val n = data.size
        val sorted = data.sorted()
        val sum = data.sum()
        val mean = sum / n
        val geo = if (data.all { it > 0.0 }) exp(data.sumOf { ln(it) } / n) else null
        val harm = if (data.all { it != 0.0 }) n / data.sumOf { 1.0 / it } else null
        val median = percentile(sorted, 50.0)
        val q1 = percentile(sorted, 25.0)
        val q3 = percentile(sorted, 75.0)
        val freq = data.groupingBy { it }.eachCount()
        val maxFreq = freq.values.maxOrNull() ?: 1
        val modes = if (maxFreq > 1) freq.filterValues { it == maxFreq }.keys.sorted() else emptyList()
        val m2 = data.sumOf { (it - mean).pow(2) }
        val varPop = m2 / n
        val varSample = if (n > 1) m2 / (n - 1) else 0.0
        val stdPop = sqrt(varPop)
        val stdSample = sqrt(varSample)
        val skew = if (stdPop > 0.0) data.sumOf { ((it - mean) / stdPop).pow(3) } / n else 0.0
        val kurt = if (stdPop > 0.0) data.sumOf { ((it - mean) / stdPop).pow(4) } / n - 3.0 else 0.0
        return DescriptiveStats(
            count = n, sum = sum, mean = mean, geoMean = geo, harmonicMean = harm,
            median = median, mode = modes, min = sorted.first(), max = sorted.last(),
            range = sorted.last() - sorted.first(), q1 = q1, q3 = q3, iqr = q3 - q1,
            varSample = varSample, varPop = varPop, stdSample = stdSample, stdPop = stdPop,
            skewness = skew, kurtosis = kurt
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.size == 1) return sorted[0]
        val idx = (p / 100.0) * (sorted.size - 1)
        val lo = floor(idx).toInt()
        val hi = ceil(idx).toInt()
        val frac = idx - lo
        return sorted[lo] * (1.0 - frac) + sorted[hi] * frac
    }

    fun linearRegression(xs: List<Double>, ys: List<Double>): RegressionResult {
        if (xs.size < 2 || xs.size != ys.size) throw CalculationException("Need at least 2 (x, y) pairs")
        val n = xs.size.toDouble()
        val sx = xs.sum()
        val sy = ys.sum()
        val sxy = xs.indices.sumOf { xs[it] * ys[it] }
        val sxx = xs.sumOf { it * it }
        val denom = n * sxx - sx * sx
        if (abs(denom) < 1e-15) throw CalculationException("All x values are identical")
        val slope = (n * sxy - sx * sy) / denom
        val intercept = (sy - slope * sx) / n
        val fn: (Double) -> Double = { x -> slope * x + intercept }
        val r2 = computeR2(ys, xs.map(fn))
        val sign = if (intercept >= 0) "+" else "−"
        return RegressionResult(
            type = "Linear",
            equation = "y = ${fmt(slope)}x $sign ${fmt(abs(intercept))}",
            r2 = r2,
            predict = fn
        )
    }

    fun quadraticRegression(xs: List<Double>, ys: List<Double>): RegressionResult {
        if (xs.size < 3 || xs.size != ys.size) throw CalculationException("Need at least 3 (x, y) pairs for quadratic fit")
        val sx = xs.sum()
        val sx2 = xs.sumOf { it * it }
        val sx3 = xs.sumOf { it.pow(3) }
        val sx4 = xs.sumOf { it.pow(4) }
        val sy = ys.sum()
        val sxy = xs.indices.sumOf { xs[it] * ys[it] }
        val sx2y = xs.indices.sumOf { xs[it] * xs[it] * ys[it] }
        val mat = listOf(
            listOf(BigDecimal.valueOf(xs.size.toDouble()), BigDecimal.valueOf(sx), BigDecimal.valueOf(sx2)),
            listOf(BigDecimal.valueOf(sx), BigDecimal.valueOf(sx2), BigDecimal.valueOf(sx3)),
            listOf(BigDecimal.valueOf(sx2), BigDecimal.valueOf(sx3), BigDecimal.valueOf(sx4))
        )
        val rhs = listOf(BigDecimal.valueOf(sy), BigDecimal.valueOf(sxy), BigDecimal.valueOf(sx2y))
        val sol = MatrixEngine.solveLinearSystem(mat, rhs)
        val c = sol[0].toDouble()
        val b = sol[1].toDouble()
        val a = sol[2].toDouble()
        val fn: (Double) -> Double = { x -> a * x * x + b * x + c }
        return RegressionResult(
            type = "Quadratic",
            equation = "y = ${fmt(a)}x² + ${fmt(b)}x + ${fmt(c)}",
            r2 = computeR2(ys, xs.map(fn)),
            predict = fn
        )
    }

    fun exponentialRegression(xs: List<Double>, ys: List<Double>): RegressionResult {
        if (xs.size < 2 || ys.any { it <= 0.0 }) throw CalculationException("Exponential regression requires all y > 0")
        val lin = linearRegression(xs, ys.map { ln(it) })
        // Re-extract params cleanly
        val n = xs.size.toDouble()
        val lny = ys.map { ln(it) }
        val sx = xs.sum(); val sy = lny.sum()
        val sxy = xs.indices.sumOf { xs[it] * lny[it] }
        val sxx = xs.sumOf { it * it }
        val b = (n * sxy - sx * sy) / (n * sxx - sx * sx)
        val a = exp((sy - b * sx) / n)
        val fn: (Double) -> Double = { x -> a * exp(b * x) }
        return RegressionResult("Exponential", "y = ${fmt(a)}·e^(${fmt(b)}x)", computeR2(ys, xs.map(fn)), fn)
    }

    fun logarithmicRegression(xs: List<Double>, ys: List<Double>): RegressionResult {
        if (xs.size < 2 || xs.any { it <= 0.0 }) throw CalculationException("Logarithmic regression requires all x > 0")
        val lnx = xs.map { ln(it) }
        val n = xs.size.toDouble()
        val sx = lnx.sum(); val sy = ys.sum()
        val sxy = lnx.indices.sumOf { lnx[it] * ys[it] }
        val sxx = lnx.sumOf { it * it }
        val b = (n * sxy - sx * sy) / (n * sxx - sx * sx)
        val a = (sy - b * sx) / n
        val fn: (Double) -> Double = { x -> a + b * ln(x) }
        return RegressionResult("Logarithmic", "y = ${fmt(a)} + ${fmt(b)}·ln(x)", computeR2(ys, xs.map(fn)), fn)
    }

    private fun computeR2(actual: List<Double>, pred: List<Double>): Double {
        val meanY = actual.average()
        val ssTot = actual.sumOf { (it - meanY).pow(2) }
        val ssRes = actual.indices.sumOf { (actual[it] - pred[it]).pow(2) }
        return if (ssTot == 0.0) 1.0 else (1.0 - ssRes / ssTot).coerceIn(-1.0, 1.0)
    }

    private fun fmt(v: Double): String = if (abs(v) < 1e-10) "0" else String.format(java.util.Locale.US, "%.4g", v)

    // --- Probability Distributions ---
    fun normalPdf(x: Double, mean: Double = 0.0, sd: Double = 1.0): Double {
        if (sd <= 0.0) throw CalculationException("Standard deviation must be > 0")
        val z = (x - mean) / sd
        return exp(-0.5 * z * z) / (sd * sqrt(2.0 * PI))
    }

    fun normalCdf(x: Double, mean: Double = 0.0, sd: Double = 1.0): Double {
        if (sd <= 0.0) throw CalculationException("Standard deviation must be > 0")
        return 0.5 * (1.0 + erf((x - mean) / (sd * sqrt(2.0))))
    }

    fun erf(x: Double): Double {
        // Abramowitz & Stegun formula 7.1.26 (max error ~1.5e-7)
        val sign = if (x < 0) -1.0 else 1.0
        val ax = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * ax)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-ax * ax)
        return sign * y
    }

    /**
     * Peter J. Acklam inverse standard normal CDF approximation (error < 1.15e-9).
     */
    fun normalInv(p: Double, mean: Double = 0.0, sd: Double = 1.0): Double {
        if (p <= 0.0 || p >= 1.0) throw CalculationException("Probability p must be strictly in (0, 1)")
        val a = doubleArrayOf(-3.969683028665376e1, 2.209460984245205e2, -2.759285104469687e2, 1.383577518672690e2, -3.066479806614716e1, 2.506628277459239)
        val b = doubleArrayOf(-5.447609879822406e1, 1.615858368580409e2, -1.556989798598866e2, 6.680131188771972e1, -1.328068155288572e1)
        val c = doubleArrayOf(-7.784894002430293e-3, -3.223964580411365e-1, -2.400758277161838, -2.549732539343734, 4.374664141464968, 2.938163982698783)
        val d = doubleArrayOf(7.784695709041462e-3, 3.224671290700398e-1, 2.445134137142996, 3.754408661907416)
        val pLow = 0.02425
        val pHigh = 1.0 - pLow
        val z = when {
            p < pLow -> {
                val q = sqrt(-2.0 * ln(p))
                (((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5]) /
                    ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1.0)
            }
            p <= pHigh -> {
                val q = p - 0.5
                val r = q * q
                (((((a[0] * r + a[1]) * r + a[2]) * r + a[3]) * r + a[4]) * r + a[5]) * q /
                    (((((b[0] * r + b[1]) * r + b[2]) * r + b[3]) * r + b[4]) * r + 1.0)
            }
            else -> {
                val q = sqrt(-2.0 * ln(1.0 - p))
                -(((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5]) /
                    ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1.0)
            }
        }
        return mean + sd * z
    }

    fun binomialPmf(k: Int, n: Int, p: Double): Double {
        if (n < 0 || k < 0 || k > n || p < 0.0 || p > 1.0) throw CalculationException("Invalid binomial parameters")
        if (p == 0.0) return if (k == 0) 1.0 else 0.0
        if (p == 1.0) return if (k == n) 1.0 else 0.0
        val logComb = BigMath.lnGammaDouble(n + 1.0) - BigMath.lnGammaDouble(k + 1.0) - BigMath.lnGammaDouble(n - k + 1.0)
        return exp(logComb + k * ln(p) + (n - k) * ln(1.0 - p))
    }

    fun poissonPmf(k: Int, lambda: Double): Double {
        if (k < 0 || lambda < 0.0) throw CalculationException("Invalid Poisson parameters")
        if (lambda == 0.0) return if (k == 0) 1.0 else 0.0
        return exp(k * ln(lambda) - lambda - BigMath.lnGammaDouble(k + 1.0))
    }
}

object SolverEngine {
    /**
     * Adaptive Simpson numerical integration ∫_a^b f(x) dx.
     */
    fun integrate(f: (Double) -> Double, a: Double, b: Double, tol: Double = 1e-10): Double {
        if (a == b) return 0.0
        val sign = if (b < a) -1.0 else 1.0
        val lo = min(a, b)
        val hi = max(a, b)
        val fa = f(lo); val fb = f(hi); val mid = 0.5 * (lo + hi); val fm = f(mid)
        val whole = simpson(lo, hi, fa, fm, fb)
        return sign * adaptiveSimpson(f, lo, hi, tol, whole, fa, fm, fb, 18)
    }

    private fun simpson(a: Double, b: Double, fa: Double, fm: Double, fb: Double): Double =
        (b - a) / 6.0 * (fa + 4.0 * fm + fb)

    private fun adaptiveSimpson(
        f: (Double) -> Double,
        a: Double, b: Double, tol: Double,
        whole: Double, fa: Double, fm: Double, fb: Double, depth: Int
    ): Double {
        val m = 0.5 * (a + b)
        val lm = 0.5 * (a + m)
        val rm = 0.5 * (m + b)
        val flm = f(lm)
        val frm = f(rm)
        val left = simpson(a, m, fa, flm, fm)
        val right = simpson(m, b, fm, frm, fb)
        val delta = left + right - whole
        if (depth <= 0 || abs(delta) <= 15.0 * tol) {
            return left + right + delta / 15.0
        }
        return adaptiveSimpson(f, a, m, tol * 0.5, left, fa, flm, fm, depth - 1) +
            adaptiveSimpson(f, m, b, tol * 0.5, right, fm, frm, fb, depth - 1)
    }

    /**
     * 5-point stencil numerical first derivative f'(x0).
     */
    fun derivative(f: (Double) -> Double, x0: Double): Double {
        val h = 1e-5 * max(1.0, abs(x0))
        return (-f(x0 + 2 * h) + 8 * f(x0 + h) - 8 * f(x0 - h) + f(x0 - 2 * h)) / (12.0 * h)
    }

    fun secondDerivative(f: (Double) -> Double, x0: Double): Double {
        val h = 1e-4 * max(1.0, abs(x0))
        return (-f(x0 + 2 * h) + 16 * f(x0 + h) - 30 * f(x0) + 16 * f(x0 - h) - f(x0 - 2 * h)) / (12.0 * h * h)
    }

    /**
     * Hybrid Newton-Raphson / Bisection root finder.
     */
    fun findRoot(f: (Double) -> Double, guessOrA: Double, bOpt: Double? = null): Double {
        if (bOpt != null) {
            var lo = min(guessOrA, bOpt)
            var hi = max(guessOrA, bOpt)
            var flo = f(lo); var fhi = f(hi)
            if (abs(flo) < 1e-13) return lo
            if (abs(fhi) < 1e-13) return hi
            if (flo.isFinite() && fhi.isFinite() && flo * fhi < 0.0) {
                for (i in 0 until 100) {
                    val mid = 0.5 * (lo + hi)
                    val fm = f(mid)
                    if (abs(fm) < 1e-13 || abs(hi - lo) < 1e-13 * max(1.0, abs(mid))) return mid
                    if (flo * fm < 0.0) { hi = mid; fhi = fm } else { lo = mid; flo = fm }
                }
                return 0.5 * (lo + hi)
            }
            return newton(f, 0.5 * (lo + hi))
        }
        return newton(f, guessOrA)
    }

    private fun newton(f: (Double) -> Double, xStart: Double): Double {
        var x = xStart
        for (i in 0 until 120) {
            val fx = f(x)
            if (!fx.isFinite()) throw CalculationException("Function undefined near x = $x")
            if (abs(fx) < 1e-12) return x
            val dfx = derivative(f, x)
            if (!dfx.isFinite() || abs(dfx) < 1e-14) {
                x += 0.1
                continue
            }
            val next = x - fx / dfx
            if (abs(next - x) < 1e-13 * max(1.0, abs(next))) return next
            x = next
        }
        val check = f(x)
        if (abs(check) < 1e-6) return x
        throw CalculationException("Solver did not converge from initial guess $xStart")
    }

    /**
     * Find all real and complex roots of a polynomial a_n x^n + ... + a_0 = 0
     * using Durand-Kerner simultaneous iteration.
     */
    fun polynomialRoots(coeffs: List<Double>): List<Pair<Double, Double>> {
        val trimmed = coeffs.dropWhile { abs(it) < 1e-15 }
        val deg = trimmed.size - 1
        if (deg < 1) throw CalculationException("Polynomial degree must be at least 1")
        val lead = trimmed[0]
        val norm = trimmed.map { it / lead }
        if (deg == 1) return listOf(-norm[1] to 0.0)
        if (deg == 2) {
            val b = norm[1]; val c = norm[2]
            val disc = b * b - 4.0 * c
            return if (disc >= 0.0) {
                val r = sqrt(disc)
                listOf((-b + r) / 2.0 to 0.0, (-b - r) / 2.0 to 0.0)
            } else {
                val r = sqrt(-disc) / 2.0
                listOf(-b / 2.0 to r, -b / 2.0 to -r)
            }
        }
        // Durand-Kerner initialization on asymmetric circle
        val rootsRe = DoubleArray(deg)
        val rootsIm = DoubleArray(deg)
        val baseR = 0.4
        val baseI = 0.9
        var pRe = 1.0; var pIm = 0.0
        for (k in 0 until deg) {
            rootsRe[k] = pRe; rootsIm[k] = pIm
            val nr = pRe * baseR - pIm * baseI
            val ni = pRe * baseI + pIm * baseR
            pRe = nr; pIm = ni
        }
        for (iter in 0 until 500) {
            var maxDelta = 0.0
            for (k in 0 until deg) {
                // Evaluate P(z_k) using Horner's method
                var vr = norm[0]; var vi = 0.0
                for (j in 1..deg) {
                    val nr = vr * rootsRe[k] - vi * rootsIm[k] + norm[j]
                    val ni = vr * rootsIm[k] + vi * rootsRe[k]
                    vr = nr; vi = ni
                }
                // Denominator: prod_{j != k} (z_k - z_j)
                var dr = 1.0; var di = 0.0
                for (j in 0 until deg) {
                    if (j == k) continue
                    val xr = rootsRe[k] - rootsRe[j]
                    val xi = rootsIm[k] - rootsIm[j]
                    val nr = dr * xr - di * xi
                    val ni = dr * xi + di * xr
                    dr = nr; di = ni
                }
                val denom = dr * dr + di * di
                if (denom < 1e-30) continue
                val qr = (vr * dr + vi * di) / denom
                val qi = (vi * dr - vr * di) / denom
                rootsRe[k] -= qr
                rootsIm[k] -= qi
                val mag = sqrt(qr * qr + qi * qi)
                if (mag > maxDelta) maxDelta = mag
            }
            if (maxDelta < 1e-13) break
        }
        return (0 until deg).map { k ->
            val r = if (abs(rootsRe[k]) < 1e-10) 0.0 else rootsRe[k]
            val i = if (abs(rootsIm[k]) < 1e-10) 0.0 else rootsIm[k]
            r to i
        }
    }
}
