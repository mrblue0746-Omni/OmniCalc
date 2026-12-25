package com.omnicalc.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.omnicalc.app.data.*
import com.omnicalc.app.engine.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.BigInteger

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = StorageManager(application)
    private val currencyRepo = CurrencyRepository(application)
    val engine = ExpressionEngine()

    private val _currentMode = MutableStateFlow(AppMode.CALCULATOR)
    val currentMode: StateFlow<AppMode> = _currentMode.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _memory = MutableStateFlow<List<MemorySlot>>(emptyList())
    val memory: StateFlow<List<MemorySlot>> = _memory.asStateFlow()

    // --- Calculator screen state ---
    private val _expression = MutableStateFlow("")
    val expression: StateFlow<String> = _expression.asStateFlow()

    private val _cursor = MutableStateFlow(0)
    val cursor: StateFlow<Int> = _cursor.asStateFlow()

    private val _preview = MutableStateFlow<String?>(null)
    val preview: StateFlow<String?> = _preview.asStateFlow()

    private val _lastFullResult = MutableStateFlow("")
    val lastFullResult: StateFlow<String> = _lastFullResult.asStateFlow()

    private val _lastAltFraction = MutableStateFlow<String?>(null)
    val lastAltFraction: StateFlow<String?> = _lastAltFraction.asStateFlow()

    private val _calcError = MutableStateFlow<String?>(null)
    val calcError: StateFlow<String?> = _calcError.asStateFlow()

    private val _justEvaluated = MutableStateFlow(false)
    val justEvaluated: StateFlow<Boolean> = _justEvaluated.asStateFlow()

    private val _lastEvaluatedSummary = MutableStateFlow<String?>(null)
    val lastEvaluatedSummary: StateFlow<String?> = _lastEvaluatedSummary.asStateFlow()

    // --- Currency state ---
    private val _currencySnapshot = MutableStateFlow(currencyRepo.loadInitial())
    val currencySnapshot: StateFlow<CurrencySnapshot> = _currencySnapshot.asStateFlow()

    private val _currencyLoading = MutableStateFlow(false)
    val currencyLoading: StateFlow<Boolean> = _currencyLoading.asStateFlow()

    private val _currencyError = MutableStateFlow<String?>(null)
    val currencyError: StateFlow<String?> = _currencyError.asStateFlow()

    private val _currencyAmount = MutableStateFlow("100")
    val currencyAmount: StateFlow<String> = _currencyAmount.asStateFlow()

    private val undoStack = ArrayDeque<Pair<String, Int>>()
    private val redoStack = ArrayDeque<Pair<String, Int>>()

    // --- Graph state ---
    private val defaultSliders = listOf(
        GraphSlider("a", 1.5, -5.0, 5.0),
        GraphSlider("b", 2.0, -5.0, 5.0)
    )
    private val reservedGraphVars = setOf("x", "y", "t", "theta", "pi", "tau", "e", "phi", "i", "ans")

    private val _equations = MutableStateFlow(
        listOf(
            GraphEquation(1L, "sin(x)", "", 0xFF38BDF8, true, GraphPlotType.CARTESIAN),
            GraphEquation(2L, "0.2*x^2 - 2", "", 0xFFA78BFA, true, GraphPlotType.CARTESIAN),
            GraphEquation(3L, "a*cos(b*x)", "", 0xFF34D399, true, GraphPlotType.CARTESIAN)
        )
    )
    val equations: StateFlow<List<GraphEquation>> = _equations.asStateFlow()

    private val _sliders = MutableStateFlow(defaultSliders)
    val sliders: StateFlow<List<GraphSlider>> = _sliders.asStateFlow()

    // --- Programmer state ---
    private val _progValue = MutableStateFlow(BigInteger.valueOf(0xCAFEBABE))
    val progValue: StateFlow<BigInteger> = _progValue.asStateFlow()
    private val _progBitWidth = MutableStateFlow(BitWidth.DWORD)
    val progBitWidth: StateFlow<BitWidth> = _progBitWidth.asStateFlow()
    private val _progSigned = MutableStateFlow(false)
    val progSigned: StateFlow<Boolean> = _progSigned.asStateFlow()
    private val _progBase = MutableStateFlow(16)
    val progBase: StateFlow<Int> = _progBase.asStateFlow()

    // --- Console REPL state ---
    private val _consoleEntries = MutableStateFlow(
        listOf(
            ConsoleEntry(1L, "sderiv(x^3 + sin(2*x), x)", "3*x^2 + 2*cos(2*x)", altInfo = "Symbolic CAS"),
            ConsoleEntry(2L, "integrate(exp(-x^2), x, -3, 3)", "1.772414696519", altInfo = "≈ √π"),
            ConsoleEntry(3L, "factor(999999999997)", "757 × 1320999", altInfo = "Pollard's rho"),
            ConsoleEntry(4L, "2^256", "115792089237316195423570985008687907853269984665640564039457584007913129639936", altInfo = "78 digits exact")
        )
    )
    val consoleEntries: StateFlow<List<ConsoleEntry>> = _consoleEntries.asStateFlow()

    private var nextId = System.currentTimeMillis()

    init {
        val persisted = storage.load()
        _settings.value = persisted.settings
        _history.value = persisted.history
        _memory.value = persisted.memory
        // Pre-seed useful demo memory slot only if empty? Keep clean empty or restore Ans
        _history.value.firstOrNull()?.let { latest ->
            runCatching {
                engine.evaluate(latest.fullResult.replace(",", "").replace(" ", ""), persisted.settings.toFormatOptions(), true)
            }
        }
    }

    private fun persist() {
        storage.save(_settings.value, _history.value, _memory.value)
    }

    fun selectMode(mode: AppMode) {
        _currentMode.value = mode
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.update(transform)
        refreshPreview()
        persist()
    }

    fun cycleAngleUnit() {
        updateSettings {
            val next = when (it.angleUnit) {
                AngleUnit.DEG -> AngleUnit.RAD
                AngleUnit.RAD -> AngleUnit.GRAD
                AngleUnit.GRAD -> AngleUnit.DEG
            }
            it.copy(angleUnit = next)
        }
    }

    fun toggleFractionMode() {
        updateSettings { it.copy(fractionPreferred = !it.fractionPreferred) }
    }

    fun toggleScientificExpanded() {
        updateSettings { it.copy(scientificExpanded = !it.scientificExpanded) }
    }

    // --- Calculator Editing ---
    private fun pushUndo() {
        undoStack.addLast(_expression.value to _cursor.value)
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
    }

    fun setExpressionRaw(text: String, cursorPos: Int = text.length) {
        pushUndo()
        _expression.value = text
        _cursor.value = cursorPos.coerceIn(0, text.length)
        _calcError.value = null
        _justEvaluated.value = false
        refreshPreview()
    }

    fun moveCursor(pos: Int) {
        _cursor.value = pos.coerceIn(0, _expression.value.length)
    }

    fun insertToken(token: String) {
        pushUndo()
        val isOp = token in listOf("+", "−", "-", "×", "÷", "^", "%", "!")
        var expr = _expression.value
        var pos = _cursor.value.coerceIn(0, expr.length)
        if (_justEvaluated.value) {
            if (!isOp) {
                expr = ""
                pos = 0
            }
            _justEvaluated.value = false
        }
        val next = expr.substring(0, pos) + token + expr.substring(pos)
        _expression.value = next
        _cursor.value = pos + token.length
        _calcError.value = null
        refreshPreview()
    }

    fun backspace() {
        val expr = _expression.value
        val pos = _cursor.value.coerceIn(0, expr.length)
        if (pos == 0) return
        pushUndo()
        // Smart delete known function names like sin(, sqrt(, ln(
        val prefix = expr.substring(0, pos)
        val fnMatch = Regex("(asinh|acosh|atanh|asin|acos|atan|sinh|cosh|tanh|sqrt|cbrt|log2|log10|log|ln|sin|cos|tan|abs|exp|fact|nCr|nPr|gcd|lcm|mod)\\($").find(prefix)
        val delLen = fnMatch?.value?.length ?: 1
        _expression.value = expr.substring(0, pos - delLen) + expr.substring(pos)
        _cursor.value = pos - delLen
        _calcError.value = null
        _justEvaluated.value = false
        refreshPreview()
    }

    fun clearAll() {
        if (_expression.value.isNotEmpty()) pushUndo()
        _expression.value = ""
        _cursor.value = 0
        _preview.value = null
        _calcError.value = null
        _lastAltFraction.value = null
        _justEvaluated.value = false
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(_expression.value to _cursor.value)
        val (e, c) = undoStack.removeLast()
        _expression.value = e
        _cursor.value = c.coerceIn(0, e.length)
        _calcError.value = null
        refreshPreview()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(_expression.value to _cursor.value)
        val (e, c) = redoStack.removeLast()
        _expression.value = e
        _cursor.value = c.coerceIn(0, e.length)
        _calcError.value = null
        refreshPreview()
    }

    private fun refreshPreview() {
        val expr = _expression.value.trim()
        if (expr.isEmpty()) {
            _preview.value = null
            _lastAltFraction.value = null
            return
        }
        val opts = _settings.value.toFormatOptions()
        try {
            val balanced = if (_settings.value.autoCloseParens) engine.autoCloseParens(expr) else expr
            val res = engine.evaluate(balanced, opts, updateAns = false)
            _preview.value = res.formatted
            _lastAltFraction.value = res.altFraction
        } catch (_: Exception) {
            _preview.value = null
            _lastAltFraction.value = null
        }
    }

    fun evaluateExpression() {
        val raw = _expression.value.trim()
        if (raw.isEmpty()) return
        val balanced = if (_settings.value.autoCloseParens) engine.autoCloseParens(raw) else raw
        val opts = _settings.value.toFormatOptions()
        try {
            val res = engine.evaluate(balanced, opts, updateAns = true)
            val fullStr = res.value.format(opts, fullPrecision = true)
            _lastFullResult.value = fullStr
            _lastAltFraction.value = res.altFraction
            _calcError.value = null
            val entry = HistoryEntry(
                id = ++nextId,
                expression = balanced,
                result = res.formatted,
                fullResult = fullStr,
                altFraction = res.altFraction,
                timestamp = System.currentTimeMillis(),
                mode = "CALC"
            )
            _history.update { listOf(entry) + it.take(499) }
            persist()
            _lastEvaluatedSummary.value = "$balanced = ${res.formatted}"
            // Keep expression clean as the result (so chained ops work naturally)
            val cleanForEdit = res.formatted.replace(",", "").replace(" ", "")
            _expression.value = if (cleanForEdit.length <= 64 && res.value !is CalcValue.Text) cleanForEdit else res.formatted
            _cursor.value = _expression.value.length
            _preview.value = null
            _justEvaluated.value = true
        } catch (e: Exception) {
            _calcError.value = e.message ?: "Invalid expression"
        }
    }

    // --- History & Memory ---
    fun reuseHistory(entry: HistoryEntry, useExpression: Boolean) {
        val txt = if (useExpression) entry.expression else entry.fullResult.replace(",", "").replace(" ", "")
        setExpressionRaw(txt, txt.length)
        _currentMode.value = AppMode.CALCULATOR
    }

    fun togglePinHistory(id: Long) {
        _history.update { list -> list.map { if (it.id == id) it.copy(pinned = !it.pinned) else it } }
        persist()
    }

    fun deleteHistory(id: Long) {
        _history.update { it.filterNot { h -> h.id == id } }
        persist()
    }

    fun clearHistory(keepPinned: Boolean = true) {
        _history.update { if (keepPinned) it.filter { h -> h.pinned } else emptyList() }
        persist()
    }

    fun memoryStore(label: String? = null) {
        val valStr = _preview.value ?: _expression.value.ifBlank { "0" }
        val clean = valStr.replace(",", "").replace(" ", "")
        val name = label ?: "M${_memory.value.size + 1}"
        _memory.update { list ->
            val existing = list.indexOfFirst { it.name == name }
            if (existing >= 0) list.toMutableList().apply { set(existing, MemorySlot(name, clean)) }
            else listOf(MemorySlot(name, clean)) + list
        }
        persist()
    }

    fun memoryAdd(deltaSign: Int) {
        val cur = _memory.value.firstOrNull()?.value ?: "0"
        val rhs = (_preview.value ?: _expression.value).replace(",", "").replace(" ", "").ifBlank { "0" }
        try {
            val res = engine.evaluate("$cur ${if (deltaSign >= 0) "+" else "-"} ($rhs)", _settings.value.toFormatOptions(), false)
            val newVal = res.value.format(_settings.value.toFormatOptions(), fullPrecision = true).replace(",", "")
            _memory.update {
                if (it.isEmpty()) listOf(MemorySlot("M1", newVal))
                else listOf(it.first().copy(value = newVal)) + it.drop(1)
            }
            persist()
        } catch (_: Exception) { }
    }

    fun memoryRecall(name: String? = null) {
        val slot = if (name == null) _memory.value.firstOrNull() else _memory.value.firstOrNull { it.name == name }
        if (slot != null) insertToken(slot.value)
    }

    fun memoryClear() {
        _memory.value = emptyList()
        persist()
    }

    fun sendToCalculator(value: String) {
        setExpressionRaw(value.replace(",", "").replace(" ", ""), value.replace(",", "").replace(" ", "").length)
        _currentMode.value = AppMode.CALCULATOR
    }

    // --- Graphing ---
    private val graphPalette = listOf(0xFF38BDF8, 0xFFA78BFA, 0xFF34D399, 0xFFFB7185, 0xFFFBBF24, 0xFF2DD4BF)

    fun addEquation(expr: String = "", type: GraphPlotType = GraphPlotType.CARTESIAN) {
        _equations.update { list ->
            val color = graphPalette[list.size % graphPalette.size]
            list + GraphEquation(++nextId, expr, if (type == GraphPlotType.PARAMETRIC) "sin(t)" else "", color, true, type)
        }
    }

    fun updateEquation(id: Long, transform: (GraphEquation) -> GraphEquation) {
        _equations.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }

    fun removeEquation(id: Long) {
        _equations.update { it.filterNot { eq -> eq.id == id } }
    }

    fun updateSlider(name: String, value: Double) {
        _sliders.update { list -> list.map { if (it.name == name) it.copy(value = value) else it } }
    }

    fun addSlider(name: String): String? {
        val clean = name.trim().take(4)
        if (clean.isEmpty()) return "Enter a parameter name"
        if (clean.lowercase() in reservedGraphVars) return "'$clean' is reserved (use e.g. k, m, c)"
        if (_sliders.value.any { it.name == clean }) return "'$clean' already exists"
        _sliders.update { it + GraphSlider(clean, 1.0, -10.0, 10.0) }
        return null
    }

    fun removeSlider(name: String) {
        _sliders.update { it.filterNot { sl -> sl.name == name } }
    }

    fun resetSliders() {
        _sliders.value = defaultSliders
    }

    // --- Programmer ---
    fun setProgValue(v: BigInteger) {
        _progValue.value = ProgrammerEngine.maskFor(_progBitWidth.value, v, _progSigned.value)
    }

    fun setProgBitWidth(bw: BitWidth) {
        _progBitWidth.value = bw
        _progValue.value = ProgrammerEngine.maskFor(bw, _progValue.value, _progSigned.value)
    }

    fun toggleProgSigned() {
        _progSigned.value = !_progSigned.value
        _progValue.value = ProgrammerEngine.maskFor(_progBitWidth.value, _progValue.value, _progSigned.value)
    }

    fun setProgBase(base: Int) {
        _progBase.value = base.coerceIn(2, 62)
    }

    fun toggleProgBit(bitIndex: Int) {
        val flipped = _progValue.value.xor(BigInteger.ONE.shiftLeft(bitIndex))
        setProgValue(flipped)
    }

    // --- REPL Console ---
    fun evalConsole(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        val opts = _settings.value.toFormatOptions()
        try {
            val res = engine.evaluate(trimmed, opts, updateAns = true)
            val fullStr = if (res.value is CalcValue.Real) res.value.format(opts, fullPrecision = true) else res.formatted
            val digitNote = if (res.value is CalcValue.Real && fullStr.replace(",", "").replace("-", "").replace(".", "").length > 20) {
                "${fullStr.replace(",", "").replace("-", "").replace(".", "").length} digits"
            } else res.altFraction
            _consoleEntries.update {
                it + ConsoleEntry(++nextId, trimmed, fullStr, isError = false, altInfo = digitNote)
            }
            _history.update {
                listOf(HistoryEntry(++nextId, trimmed, res.formatted, fullStr, res.altFraction, System.currentTimeMillis(), mode = "REPL")) + it.take(499)
            }
            persist()
        } catch (e: Exception) {
            _consoleEntries.update {
                it + ConsoleEntry(++nextId, trimmed, e.message ?: "Error", isError = true)
            }
        }
    }

    fun clearConsole() {
        _consoleEntries.value = emptyList()
    }

    // --- Currency Converter ---
    fun setCurrencyAmount(raw: String) {
        _currencyAmount.value = raw
    }

    fun setCurrencyFrom(code: String) {
        updateSettings { it.copy(currencyFrom = code.uppercase()) }
    }

    fun setCurrencyTo(code: String) {
        updateSettings { it.copy(currencyTo = code.uppercase()) }
    }

    fun swapCurrencies() {
        updateSettings { it.copy(currencyFrom = it.currencyTo, currencyTo = it.currencyFrom) }
    }

    fun refreshCurrencyRates(silent: Boolean = false, onComplete: ((String) -> Unit)? = null) {
        if (_currencyLoading.value) return
        _currencyLoading.value = true
        _currencyError.value = null
        viewModelScope.launch {
            val result = currencyRepo.fetchLiveRates()
            _currencyLoading.value = false
            result.onSuccess { snap ->
                _currencySnapshot.value = snap
                _currencyError.value = null
                onComplete?.invoke("Updated ${snap.usdRates.size} live rates")
            }.onFailure { err ->
                if (!silent) {
                    val msg = "Offline — using ${_currencySnapshot.value.source.label.lowercase()} rates"
                    _currencyError.value = "$msg (${err.message?.take(48) ?: "network unavailable"})"
                    onComplete?.invoke(msg)
                }
            }
        }
    }

    fun clearCurrencyCache(onComplete: ((String) -> Unit)? = null) {
        currencyRepo.clearCache()
        _currencySnapshot.value = currencyRepo.loadInitial()
        _currencyError.value = null
        onComplete?.invoke("Currency cache cleared")
    }
}
