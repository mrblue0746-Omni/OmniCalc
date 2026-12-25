package com.omnicalc.app.engine

import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.time.LocalDate
import kotlin.math.abs

class OmniCalcEngineTest {

    private val engine = ExpressionEngine()

    @Test
    fun arbitraryPrecisionPiAndFactorial() {
        val pi100 = BigMath.pi(100).toPlainString()
        assertTrue(pi100.startsWith("3.1415926535897932384626433832795028841971693993751058209749445923078164062862089986280348253421170679"))

        val f500 = BigMath.factorialExact(500)
        assertEquals(1135, f500.toString().length)

        val fib100 = BigMath.fibonacci(100)
        assertEquals(BigInteger("354224848179261915075"), fib100)

        val pow1000 = engine.evaluate("2^1000", CalcFormatOptions(precision = 400, displayDigits = 400)).value.asReal()
        assertEquals(302, pow1000.toBigIntegerExact().toString().length)
    }

    @Test
    fun trigLogsAndRoots() {
        val degOpts = CalcFormatOptions(precision = 60, displayDigits = 16, angleUnit = AngleUnit.DEG)
        assertEquals("0.5", engine.evaluate("sin(30)", degOpts).formatted)
        assertEquals("0.5", engine.evaluate("cos(60)", degOpts).formatted)
        assertEquals("1", engine.evaluate("tan(45)", degOpts).formatted)
        assertEquals("0", engine.evaluate("sin(180)", degOpts).formatted)

        val radOpts = CalcFormatOptions(precision = 60, displayDigits = 20, angleUnit = AngleUnit.RAD)
        val lnE10 = engine.evaluate("ln(e^10)", radOpts).value.asReal()
        assertTrue(lnE10.subtract(BigDecimal.TEN).abs() < BigDecimal("1e-45"))

        val sqrt2 = engine.evaluate("sqrt(2)^2", radOpts).value.asReal()
        assertTrue(sqrt2.subtract(BigDecimal.valueOf(2)).abs() < BigDecimal("1e-45"))

        assertEquals("3", engine.evaluate("√9", degOpts).formatted)
        assertEquals("2", engine.evaluate("∛8", degOpts).formatted)
    }

    @Test
    fun fractionsAndPercentagesAndImplicitMult() {
        val opts = CalcFormatOptions(precision = 40, fractionPreferred = true)
        assertEquals("1/2", engine.evaluate("1/3 + 1/6", opts).altFraction ?: engine.evaluate("1/3 + 1/6", opts).formatted)
        assertEquals("115", engine.evaluate("100 + 15%", CalcFormatOptions()).formatted)
        assertEquals("80", engine.evaluate("100 - 20%", CalcFormatOptions()).formatted)
        assertEquals("30", engine.evaluate("200 * 15%", CalcFormatOptions()).formatted)
        assertEquals("1", engine.evaluate("10 % 3", CalcFormatOptions()).formatted)
        assertEquals("120", engine.evaluate("5!", CalcFormatOptions()).formatted)
        assertEquals("27", engine.evaluate("3(4+5)", CalcFormatOptions()).formatted)
        assertEquals("6", engine.evaluate("(2)(3)", CalcFormatOptions()).formatted)
        assertEquals("512", engine.evaluate("2^3^2", CalcFormatOptions()).formatted)
    }

    @Test
    fun complexNumbersAndEulerIdentity() {
        val rad = CalcFormatOptions(precision = 40, displayDigits = 12, angleUnit = AngleUnit.RAD)
        assertEquals("-1", engine.evaluate("i^2", rad).formatted)
        assertEquals("4i", engine.evaluate("sqrt(-16)", rad).formatted)
        val euler = engine.evaluate("e^(i*pi) + 1", rad).value.asComplex()
        assertTrue(euler.abs(30) < BigDecimal("1e-25"))
    }

    @Test
    fun userVariablesAndFunctions() {
        val opts = CalcFormatOptions()
        assertEquals("5", engine.evaluate("a = 3; b = 4; sqrt(a^2 + b^2)", opts).formatted)
        engine.evaluate("f(x) = x^2 + 3*x + 1", opts)
        assertEquals("41", engine.evaluate("f(5)", opts).formatted)
    }

    @Test
    fun symbolicAndNumericCalculusAndSolvers() {
        val sym = SymbolicEngine.differentiate("x^3 + 2*x", "x")
        assertTrue(sym.contains("3") && sym.contains("x^2") && sym.contains("2"))

        val symTrig = SymbolicEngine.differentiate("sin(2*x)", "x")
        assertTrue(symTrig.contains("cos(2*x)"))

        val opts = CalcFormatOptions(angleUnit = AngleUnit.RAD)
        val integral = engine.evaluate("integrate(x^2, x, 0, 3)", opts).value.asReal().toDouble()
        assertEquals(9.0, integral, 1e-6)

        val deriv = engine.evaluate("deriv(x^3, x, 2)", opts).value.asReal().toDouble()
        assertEquals(12.0, deriv, 1e-5)

        val root = engine.evaluate("solve(x^2 - 2, 1, 2)", opts).value.asReal().toDouble()
        assertEquals(Math.sqrt(2.0), root, 1e-9)

        val poly = SolverEngine.polynomialRoots(listOf(1.0, 0.0, 1.0)) // x^2 + 1 = 0
        assertEquals(2, poly.size)
        assertEquals(1.0, abs(poly[0].second), 1e-6)
    }

    @Test
    fun matrixAndVectorEngine() {
        val a = listOf(
            listOf(BigDecimal("2"), BigDecimal("1"), BigDecimal("-1")),
            listOf(BigDecimal("-3"), BigDecimal("-1"), BigDecimal("2")),
            listOf(BigDecimal("-2"), BigDecimal("1"), BigDecimal("2"))
        )
        val b = listOf(BigDecimal("8"), BigDecimal("-11"), BigDecimal("-3"))
        val sol = MatrixEngine.solveLinearSystem(a, b)
        assertEquals(2.0, sol[0].toDouble(), 1e-9)
        assertEquals(3.0, sol[1].toDouble(), 1e-9)
        assertEquals(-1.0, sol[2].toDouble(), 1e-9)

        val inv = MatrixEngine.inverse(a)
        val prod = MatrixEngine.multiply(a, inv)
        assertEquals(1.0, prod[0][0].toDouble(), 1e-9)
        assertEquals(0.0, prod[0][1].toDouble(), 1e-9)

        val cross = MatrixEngine.cross3(
            listOf(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO),
            listOf(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ZERO)
        )
        assertEquals(BigDecimal.ONE, cross[2])
    }

    @Test
    fun statsAndDistributions() {
        val st = StatsEngine.describe(listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))
        assertEquals(5.0, st.mean, 1e-9)
        assertEquals(2.0, st.stdPop, 1e-9)
        assertEquals(4.5, st.median, 1e-9)

        assertEquals(0.975, StatsEngine.normalCdf(1.96), 1e-3)
        assertEquals(1.96, StatsEngine.normalInv(0.975), 1e-2)
        assertEquals(0.24609375, StatsEngine.binomialPmf(5, 10, 0.5), 1e-6)

        val reg = StatsEngine.linearRegression(listOf(1.0, 2.0, 3.0), listOf(3.0, 5.0, 7.0))
        assertEquals(1.0, reg.r2, 1e-9)
        assertEquals(11.0, reg.predict(5.0), 1e-9)
    }

    @Test
    fun numberTheoryAndBasesAndProgrammer() {
        assertTrue(NumberTheory.isPrime(BigInteger("1000000007")))
        assertFalse(NumberTheory.isPrime(BigInteger("1000000009").multiply(BigInteger("17"))))
        assertEquals("2^3 × 3^2 × 5", NumberTheory.formatFactorization(BigInteger.valueOf(360)))
        assertEquals(BigInteger.valueOf(4), NumberTheory.totient(BigInteger.valueOf(12)))
        val (rem, mod) = NumberTheory.chineseRemainder(
            listOf(BigInteger.valueOf(2), BigInteger.valueOf(3), BigInteger.valueOf(2)),
            listOf(BigInteger.valueOf(3), BigInteger.valueOf(5), BigInteger.valueOf(7))
        )
        assertEquals(BigInteger.valueOf(23), rem)
        assertEquals(BigInteger.valueOf(105), mod)

        val big = BigInteger("123456789012345678901234567890")
        assertEquals(big, NumberTheory.fromBase(NumberTheory.toBase(big, 62), 62))

        val rot = ProgrammerEngine.rotateLeft(BitWidth.BYTE, BigInteger.valueOf(0b10000001), 1, false)
        assertEquals(BigInteger.valueOf(0b00000011), rot)
        assertEquals(2, ProgrammerEngine.popCount(BitWidth.BYTE, rot))
    }

    @Test
    fun unitsFinanceAndDates() {
        val len = UnitConverter.categories.first { it.name == "Length" }
        val km = len.units.first { it.code == "km" }
        val m = len.units.first { it.code == "m" }
        assertEquals(1000.0, UnitConverter.convert(BigDecimal.ONE, km, m).toDouble(), 1e-9)

        val temp = UnitConverter.categories.first { it.name == "Temperature" }
        val c = temp.units.first { it.code == "°C" }
        val f = temp.units.first { it.code == "°F" }
        assertEquals(212.0, UnitConverter.convert(BigDecimal("100"), c, f).toDouble(), 1e-9)

        val (fv, _) = FinanceEngine.compoundInterest(1000.0, 10.0, 2.0, 1, 0.0)
        assertEquals(1210.0, fv, 1e-6)

        val diff = DateTimeEngine.diff(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 11))
        assertEquals(10L, diff.totalDays)
    }

    @Test
    fun groupingIndianAndWestern() {
        assertEquals(GroupingStyle.INDIAN, CalcFormatOptions().groupingStyle)
        assertEquals("1,234,567", NumberFormatter.groupDigits("1234567", GroupingStyle.WESTERN))
        assertEquals("12,34,567", NumberFormatter.groupDigits("1234567", GroupingStyle.INDIAN))
        assertEquals("1 234 567", NumberFormatter.groupDigits("1234567", GroupingStyle.SPACE))
        assertEquals("-12,34,567", NumberFormatter.groupSignedInt("-1234567", GroupingStyle.INDIAN))
        assertEquals("-1,234,567", NumberFormatter.groupSignedInt("-1234567", GroupingStyle.WESTERN))
        assertEquals("None", NumberFormatter.groupSignedInt("None", GroupingStyle.INDIAN))
    }

    @Test
    fun currencyEngineConversionsAndFormatting() {
        val rates = CurrencyEngine.offlineUsdRates
        assertEquals(BigDecimal("100"), CurrencyEngine.convert(BigDecimal("100"), "USD", "USD", rates))

        val usdToInr = CurrencyEngine.convert(BigDecimal("100"), "USD", "INR", rates)
        assertEquals(9295.4692, usdToInr.toDouble(), 1e-3)

        // Cross-rate round-trip: EUR -> INR -> EUR
        val eurToInr = CurrencyEngine.convert(BigDecimal("250"), "EUR", "INR", rates)
        val backToEur = CurrencyEngine.convert(eurToInr, "INR", "EUR", rates)
        assertEquals(250.0, backToEur.toDouble(), 1e-6)

        // Formatting respects currency decimals and grouping styles (default is INDIAN)
        assertEquals("12,34,567.89", CurrencyEngine.formatAmount(BigDecimal("1234567.89"), "INR"))
        assertEquals("12,34,567.89", CurrencyEngine.formatAmount(BigDecimal("1234567.89"), "INR", GroupingStyle.INDIAN))
        assertEquals("1,234,568", CurrencyEngine.formatAmount(BigDecimal("1234567.89"), "JPY", GroupingStyle.WESTERN))
        assertEquals("1.235", CurrencyEngine.formatAmount(BigDecimal("1.23456"), "KWD", GroupingStyle.WESTERN))

        // Unknown currencies from live feed fall back cleanly
        val customInfo = CurrencyEngine.infoFor("XYZ")
        assertEquals("XYZ", customInfo.code)
        assertTrue(CurrencyEngine.availableCurrencies(rates).size >= 38)
    }

    @Test
    fun graphCartesianYAndParameterEval() {
        val xVal = engine.evalDouble("0.2*y^2 - 2", mapOf("y" to 5.0), AngleUnit.RAD)
        assertEquals(3.0, xVal, 1e-9)

        val paramVal = engine.evalDouble("a*cos(b*x)", mapOf("a" to 2.5, "b" to 0.0, "x" to 3.0), AngleUnit.RAD)
        assertEquals(2.5, paramVal, 1e-9)
    }
}
