package com.omnicalc.app

import com.omnicalc.app.data.AppSettings
import com.omnicalc.app.data.ConsoleEntry
import com.omnicalc.app.data.CurrencyRepository
import com.omnicalc.app.data.GraphEquation
import com.omnicalc.app.data.GraphPlotType
import com.omnicalc.app.data.GraphSlider
import com.omnicalc.app.data.HistoryEntry
import com.omnicalc.app.data.MemorySlot
import com.omnicalc.app.data.ProgrammerState
import com.omnicalc.app.data.StorageManager
import com.omnicalc.app.data.ThemePreset
import com.omnicalc.app.engine.AngleUnit
import com.omnicalc.app.engine.BitWidth
import com.omnicalc.app.engine.CalcFormatOptions
import com.omnicalc.app.engine.CalculationException
import com.omnicalc.app.engine.ExpressionEngine
import com.omnicalc.app.engine.FinanceEngine
import com.omnicalc.app.engine.GroupingStyle
import com.omnicalc.app.engine.NumberFormatMode
import com.omnicalc.app.engine.NumberFormatter
import com.omnicalc.app.engine.ProgrammerEngine
import com.omnicalc.app.engine.RateSource
import com.omnicalc.app.engine.UserFunction
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.math.BigInteger
import java.nio.file.Files
import kotlin.math.abs

class OmniCalcComprehensiveTest {

    @Test
    fun compileDoubleMatchesEvalDoubleAcrossModesAndVars() {
        val engine = ExpressionEngine()
        val exprs = listOf(
            "sin(x) + cos(x*2)",
            "a*x^3 - b*x + 1.5",
            "0.2*y^2 - 2",
            "2 + 3*cos(4*theta)",
            "5*sin(t) - cos(2*t)",
            "abs(x) + sqrt(x^2 + 1)",
            "ln(x^2 + 1) + exp(-x^2)",
            "2^3^2 + 4!",
            "pi*x + e",
            "floor(x) + ceil(x) - 1"
        )
        val varsList = listOf(
            mapOf("x" to 0.7, "y" to -2.5, "theta" to 1.2, "t" to 0.8, "a" to 1.5, "b" to -0.5),
            mapOf("x" to 30.0, "y" to 4.0, "theta" to 60.0, "t" to 45.0, "a" to 2.0, "b" to 3.0)
        )
        for (unit in listOf(AngleUnit.RAD, AngleUnit.DEG, AngleUnit.GRAD)) {
            for (expr in exprs) {
                val compiled = engine.compileDouble(expr)
                assertNotNull("Expected compiled AST for '$expr'", compiled)
                for (vars in varsList) {
                    val expected = engine.evalDouble(expr, vars, unit)
                    val actual = engine.evalCompiled(compiled!!, vars, unit)
                    if (expected.isNaN()) {
                        assertTrue("Expected NaN for '$expr' ($unit)", actual.isNaN())
                    } else {
                        assertEquals("Mismatch for '$expr' ($unit, $vars)", expected, actual, 1e-9)
                    }
                }
            }
        }
    }

    @Test
    fun compileDoubleHandlesDivisionByZeroAndErrors() {
        val engine = ExpressionEngine()
        val divZero = engine.compileDouble("1 / x")
        assertNotNull(divZero)
        assertTrue(engine.evalCompiled(divZero!!, mapOf("x" to 0.0), AngleUnit.RAD).isInfinite())

        val bad = engine.compileDouble("sin(x + )")
        assertNull(bad)
        val evalBad = engine.evalDouble("sin(x + )", mapOf("x" to 1.0), AngleUnit.RAD)
        assertTrue(evalBad.isNaN())
    }

    @Test
    fun userVariablesAndFunctionsExportImportRoundTrip() {
        val source = ExpressionEngine()
        val opts = CalcFormatOptions()
        source.evaluate("tax = 18", opts)
        source.evaluate("price = 250", opts)
        source.evaluate("total(p, r) = p * (1 + r / 100)", opts)

        val exportedVars = source.exportUserVariables()
        val exportedFuncs = source.exportUserFunctions()
        assertTrue(exportedVars.containsKey("tax"))
        assertTrue(exportedVars.containsKey("price"))
        assertEquals(1, exportedFuncs.size)
        assertEquals("total", exportedFuncs.first().name)

        val restored = ExpressionEngine()
        restored.importUserState(exportedVars, exportedFuncs, opts)
        assertEquals("295", restored.evaluate("total(price, tax)", opts).formatted)
    }

    @Test
    fun stripGroupingHandlesWesternIndianSpaceAndNbsp() {
        assertEquals("1234567.89", NumberFormatter.stripGrouping("1,234,567.89"))
        assertEquals("1234567.89", NumberFormatter.stripGrouping("12,34,567.89"))
        assertEquals("1234567.89", NumberFormatter.stripGrouping("1 234 567.89"))
        assertEquals("1234567.89", NumberFormatter.stripGrouping("1\u00A0234\u00A0567.89"))
        assertEquals("-1234567", NumberFormatter.stripGrouping("  -12,34,567  "))
    }

    @Test
    fun programmerEngineEdgeCases() {
        // Signed negative masking & byte right-shift sign extension check via BigInteger
        val negByte = ProgrammerEngine.maskFor(BitWidth.BYTE, BigInteger.valueOf(0xFF), true)
        assertEquals(BigInteger.valueOf(-1), negByte)
        assertEquals(BigInteger.valueOf(-1), negByte.shiftRight(2))

        // Byte swap (DWORD and QWORD)
        assertEquals(
            BigInteger("78563412", 16),
            ProgrammerEngine.byteSwap(BitWidth.DWORD, BigInteger("12345678", 16), false)
        )
        assertEquals(
            BigInteger("0201", 16),
            ProgrammerEngine.byteSwap(BitWidth.WORD, BigInteger("0102", 16), false)
        )

        // Leading zeros, trailing zeros, popCount
        assertEquals(0, ProgrammerEngine.leadingZeros(BitWidth.BYTE, BigInteger.valueOf(0x80)))
        assertEquals(7, ProgrammerEngine.leadingZeros(BitWidth.BYTE, BigInteger.ONE))
        assertEquals(8, ProgrammerEngine.leadingZeros(BitWidth.BYTE, BigInteger.ZERO))
        assertEquals(0, ProgrammerEngine.leadingZeros(BitWidth.UNLIMITED, BigInteger.valueOf(42)))

        assertEquals(0, ProgrammerEngine.trailingZeros(BigInteger.ZERO))
        assertEquals(3, ProgrammerEngine.trailingZeros(BigInteger.valueOf(0b101000)))
        assertEquals(4, ProgrammerEngine.popCount(BitWidth.BYTE, BigInteger.valueOf(0b11010010)))

        // Unlimited width preserves value without truncation
        val huge = BigInteger.ONE.shiftLeft(300).add(BigInteger.valueOf(7))
        assertEquals(huge, ProgrammerEngine.maskFor(BitWidth.UNLIMITED, huge, true))
    }

    @Test
    fun financeEngineValidationAndCompoundingModes() {
        // 0% APR loan equals exact principal / term
        val zeroLoan = FinanceEngine.loanAmortization(12000.0, 0.0, 12)
        assertEquals(1000.0, zeroLoan.monthlyPayment, 1e-9)
        assertEquals(0.0, zeroLoan.totalInterest, 1e-9)
        assertEquals(12, zeroLoan.schedule.size)
        assertEquals(0.0, zeroLoan.schedule.last().balance, 1e-9)

        // Negative APR rejected
        assertThrowsCalc { FinanceEngine.loanAmortization(10000.0, -5.0, 12) }
        assertThrowsCalc { FinanceEngine.compoundInterest(1000.0, -2.0, 5.0, 12, 0.0) }
        assertThrowsCalc { FinanceEngine.compoundInterest(-100.0, 5.0, 5.0, 12, 0.0) }
        assertThrowsCalc { FinanceEngine.compoundInterest(100.0, 5.0, -1.0, 12, 0.0) }
        assertThrowsCalc { FinanceEngine.compoundInterest(Double.NaN, 5.0, 1.0, 12, 0.0) }
        assertThrowsCalc { FinanceEngine.loanAmortization(1000.0, Double.POSITIVE_INFINITY, 12) }

        // More frequent compounding strictly increases future value (with contributions)
        val (fvAnnual, _) = FinanceEngine.compoundInterest(1000.0, 10.0, 5.0, 1, 100.0)
        val (fvQuarterly, _) = FinanceEngine.compoundInterest(1000.0, 10.0, 5.0, 4, 100.0)
        val (fvMonthly, _) = FinanceEngine.compoundInterest(1000.0, 10.0, 5.0, 12, 100.0)
        val (fvDaily, _) = FinanceEngine.compoundInterest(1000.0, 10.0, 5.0, 365, 100.0)
        assertTrue(fvAnnual < fvQuarterly)
        assertTrue(fvQuarterly < fvMonthly)
        assertTrue(fvMonthly < fvDaily)
        // Effective monthly compounding for annual 12% matches exact (1.12)^(1/12) - 1
        val (fvNoPrincipal, _) = FinanceEngine.compoundInterest(0.0, 12.0, 1.0, 1, 100.0)
        assertTrue(fvNoPrincipal > 1200.0 && fvNoPrincipal < 1270.0)
        assertTrue(abs(fvDaily - fvMonthly) > 0.01)
    }

    @Test
    fun storageManagerRoundTripLegacyAndCorruption() {
        val dir = Files.createTempDirectory("omnicalc-storage-test").toFile()
        try {
            val stateFile = File(dir, "omnicalc_state.json")
            val store = StorageManager(stateFile)

            val full = StorageManager.PersistedData(
                settings = AppSettings(
                    themePreset = ThemePreset.MIDNIGHT,
                    precision = 100,
                    displayDigits = 20,
                    fixedPlaces = 3,
                    formatMode = NumberFormatMode.SCIENTIFIC,
                    groupingStyle = GroupingStyle.SPACE,
                    angleUnit = AngleUnit.RAD,
                    fractionPreferred = true,
                    hapticsEnabled = false,
                    scientificExpanded = false,
                    autoCloseParens = false,
                    currencyFrom = "EUR",
                    currencyTo = "JPY"
                ),
                history = listOf(HistoryEntry(1L, "2+2", "4", "4", null, 12345L, true, "CALC")),
                memory = listOf(MemorySlot("M1", "42")),
                equations = listOf(
                    GraphEquation(10L, "0.2*y^2 - 2", "", 0xFF38BDF8, true, GraphPlotType.CARTESIAN_Y),
                    GraphEquation(11L, "cos(t)", "sin(t)", 0xFFF472B6, false, GraphPlotType.PARAMETRIC)
                ),
                sliders = listOf(GraphSlider("a", 2.5, -5.0, 5.0)),
                programmer = ProgrammerState("255", "BYTE", true, 2),
                consoleEntries = listOf(ConsoleEntry(7L, "1+1", "2", false, "exact")),
                userVars = mapOf("k" to "9.81"),
                userFunctions = listOf(UserFunction("sq", listOf("x"), "x^2"))
            )

            store.save(full)
            assertFalse("Atomic write must not leave .tmp file", File(dir, "omnicalc_state.json.tmp").exists())

            val loaded = store.load()
            assertEquals(ThemePreset.MIDNIGHT, loaded.settings.themePreset)
            assertEquals(GroupingStyle.SPACE, loaded.settings.groupingStyle)
            assertEquals(1, loaded.history.size)
            assertEquals("M1", loaded.memory.first().name)
            assertEquals(2, loaded.equations?.size)
            assertEquals(GraphPlotType.CARTESIAN_Y, loaded.equations?.first()?.type)
            assertEquals(1, loaded.sliders?.size)
            assertEquals(2.5, loaded.sliders!!.first().value, 1e-9)
            assertEquals(ProgrammerState("255", "BYTE", true, 2), loaded.programmer)
            assertEquals(1, loaded.consoleEntries?.size)
            assertEquals("9.81", loaded.userVars["k"])
            assertEquals(listOf(UserFunction("sq", listOf("x"), "x^2")), loaded.userFunctions)

            // Backwards compatibility with legacy JSON lacking new keys
            stateFile.writeText(
                """{"settings":{"precision":80,"groupingStyle":"WESTERN"},"history":[],"memory":[]}"""
            )
            val legacy = store.load()
            assertEquals(80, legacy.settings.precision)
            assertEquals(GroupingStyle.WESTERN, legacy.settings.groupingStyle)
            assertNull(legacy.equations)
            assertNull(legacy.sliders)
            assertNull(legacy.programmer)
            assertNull(legacy.consoleEntries)
            assertTrue(legacy.userVars.isEmpty())
            assertTrue(legacy.userFunctions.isEmpty())

            // Corrupted JSON falls back cleanly to defaults
            stateFile.writeText("{not valid json!!!")
            val recovered = store.load()
            assertEquals(AppSettings(), recovered.settings)
            assertTrue(recovered.history.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun currencyRepositoryHelpersAndFallback() {
        val dir = Files.createTempDirectory("omnicalc-fx-test").toFile()
        try {
            val cache = File(dir, "currency_rates.json")
            val repo = CurrencyRepository(cache)

            assertEquals(
                "25 Dec 2026, 00:02 UTC",
                repo.shortenUtcLabel("Fri, 25 Dec 2026 00:02:31 +0000")
            )
            assertEquals("Cached", repo.shortenUtcLabel("Cached"))

            val parsed = repo.parseRatesObject(
                JSONObject("""{"usd":1,"INR":85.5,"BAD":0,"NEG":-2,"STR":"nope"}""")
            )
            assertEquals(2, parsed.size)
            assertEquals(85.5, parsed["INR"]!!.toDouble(), 1e-9)
            assertFalse(parsed.containsKey("BAD"))
            assertFalse(parsed.containsKey("NEG"))
            assertFalse(parsed.containsKey("STR"))

            // Missing cache falls back to OFFLINE
            assertNull(repo.loadCached())
            assertEquals(RateSource.OFFLINE, repo.loadInitial().source)

            // Corrupted cache falls back cleanly to OFFLINE
            cache.writeText("<<<corrupt>>>")
            assertNull(repo.loadCached())
            assertEquals(RateSource.OFFLINE, repo.loadInitial().source)
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun assertThrowsCalc(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Expected CalculationException")
        } catch (_: CalculationException) {
            // Expected
        }
    }
}
