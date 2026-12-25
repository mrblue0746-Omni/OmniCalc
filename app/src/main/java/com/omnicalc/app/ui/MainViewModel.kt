package com.omnicalc.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.omnicalc.app.data.*
import com.omnicalc.app.engine.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    private val _isComputing = MutableStateFlow(false)
    val isComputing: StateFlow<Boolean> = _isComputing.asStateFlow()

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
        GraphSlider("a", 1.5, -10.0, 10.0),
        GraphSlider("b", 2.0, -10.0, 10.0)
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
    private var persistJob: Job? = null
    private var calcJob: Job? = null
    private var previewJob: Job? = null

    init {
        val persisted = storage.load()
        _settings.value = persisted.settings
        _history.value = persisted.history
        _memory.value = persisted.memory
        persisted.equations?.let { if (it.isNotEmpty()) _equations.value = it }
        persisted.sliders?.let { _sliders.value = it }
        persisted.programmer?.let { p ->
            _progBitWidth.value = runCatching { BitWidth.valueOf(p.bitWidthName) }.getOrDefault(BitWidth.DWORD)
            _progSigned.value = p.signed
            _progBase.value = p.base.coerceIn(2, 62)
            _progValue.value = runCatching { BigInteger(p.value) }.getOrDefault(BigInteger.valueOf(0xCAFEBABE))
        }
        persisted.consoleEntries?.let { _consoleEntries.value = it }
        engine.importUserState(persisted.userVars, persisted.userFunctions, persisted.settings.toFormatOptions())
        _history.value.firstOrNull()?.let { latest ->
            runCatching {
                engine.evaluate(NumberFormatter.stripGrouping(latest.fullResult), persisted.settings.toFormatOptions(), true)
            }
        }
    }

    private fun snapshotForPersistence(): StorageManager.PersistedData = StorageManager.PersistedData(
        settings = _settings.value,
        history = _history.value,
        memory = _memory.value,
        equations = _equations.value,
        sliders = _sliders.value,
        programmer = ProgrammerState(
            value = _progValue.value.toString(10),
            bitWidthName = _progBitWidth.value.name,
            signed = _progSigned.value,
            base = _progBase.value
        ),
        consoleEntries = _consoleEntries.value,
        userVars = engine.exportUserVariables(),
        userFunctions = engine.exportUserFunctions()
    )

    private fun persist(debounceMs: Long = 220L) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val snap = snapshotForPersistence()
            withContext(Dispatchers.IO) {
                storage.save(snap)
            }
        }
    }

    override fun onCleared() {
        persistJob?.cancel()
        storage.save(snapshotForPersistence())
        super.onCleared()
    }

    fun selectMode(mode: AppMode) {
        _currentMode.value = mode
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.update(transform)
        refreshPreview()
        persist(debounceMs = 250L)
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
        previewJob?.cancel()
        calcJob?.cancel()
        _isComputing.value = false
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
        previewJob?.cancel()
        val expr = _expression.value.trim()
        if (expr.isEmpty()) {
            _preview.value = null
            _lastAltFraction.value = null
            return
        }
        val settingsSnap = _settings.value
        val opts = settingsSnap.toFormatOptions()
        previewJob = viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) {
                try {
                    val balanced = if (settingsSnap.autoCloseParens) engine.autoCloseParens(expr) else expr
                    engine.evaluate(balanced, opts, updateAns = false)
                } catch (_: Exception) {
                    null
                }
            }
            if (expr == _expression.value.trim()) {
                _preview.value = outcome?.formatted
                _lastAltFraction.value = outcome?.altFraction
            }
        }
    }

    fun evaluateExpression() {
        val raw = _expression.value.trim()
        if (raw.isEmpty()) return
        val settingsSnap = _settings.value
        val balanced = if (settingsSnap.autoCloseParens) engine.autoCloseParens(raw) else raw
        val opts = settingsSnap.toFormatOptions()
        calcJob?.cancel()
        _isComputing.value = true
        calcJob = viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) {
                runCatching { engine.evaluate(balanced, opts, updateAns = true) }
            }
            _isComputing.value = false
            outcome.onSuccess { res ->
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
                persist(debounceMs = 0L)
                _lastEvaluatedSummary.value = "$balanced = ${res.formatted}"
                val cleanForEdit = NumberFormatter.stripGrouping(res.formatted)
                _expression.value = if (cleanForEdit.length <= 64 && res.value !is CalcValue.Text) cleanForEdit else res.formatted
                _cursor.value = _expression.value.length
                _preview.value = null
                _justEvaluated.value = true
            }.onFailure { e ->
                _calcError.value = e.message ?: "Invalid expression"
            }
        }
    }

    // --- History & Memory ---
    fun reuseHistory(entry: HistoryEntry, useExpression: Boolean) {
        val txt = if (useExpression) entry.expression else NumberFormatter.stripGrouping(entry.fullResult)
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

    fun memoryStore(label: String? = null): String? {
        val rawCandidate = _preview.value ?: _expression.value.ifBlank { "0" }
        val clean = NumberFormatter.stripGrouping(rawCandidate)
        val evaluated = if (_preview.value == null && rawCandidate.isNotBlank()) {
            val opts = _settings.value.toFormatOptions()
            val balanced = if (_settings.value.autoCloseParens) engine.autoCloseParens(rawCandidate) else rawCandidate
            runCatching {
                val res = engine.evaluate(balanced, opts, updateAns = false)
                NumberFormatter.stripGrouping(res.value.format(opts, fullPrecision = true))
            }.getOrElse {
                return "Cannot store invalid expression"
            }
        } else clean

        val name = label ?: "M${_memory.value.size + 1}"
        _memory.update { list ->
            val existing = list.indexOfFirst { it.name == name }
            if (existing >= 0) list.toMutableList().apply { set(existing, MemorySlot(name, evaluated)) }
            else listOf(MemorySlot(name, evaluated)) + list
        }
        persist()
        return null
    }

    fun memoryAdd(deltaSign: Int): String? {
        val cur = NumberFormatter.stripGrouping(_memory.value.firstOrNull()?.value ?: "0").ifBlank { "0" }
        val rhs = NumberFormatter.stripGrouping(_preview.value ?: _expression.value).ifBlank { "0" }
        val opts = _settings.value.toFormatOptions()
        return try {
            val balanced = if (_settings.value.autoCloseParens) engine.autoCloseParens(rhs) else rhs
            val res = engine.evaluate("$cur ${if (deltaSign >= 0) "+" else "-"} ($balanced)", opts, false)
            val newVal = NumberFormatter.stripGrouping(res.value.format(opts, fullPrecision = true))
            _memory.update {
                if (it.isEmpty()) listOf(MemorySlot("M1", newVal))
                else listOf(it.first().copy(value = newVal)) + it.drop(1)
            }
            persist()
            null
        } catch (e: Exception) {
            e.message ?: "Cannot update memory"
        }
    }

    fun memoryRecall(name: String? = null) {
        val slot = if (name == null) _memory.value.firstOrNull() else _memory.value.firstOrNull { it.name == name }
        if (slot != null) insertToken(NumberFormatter.stripGrouping(slot.value))
    }

    fun memoryClear() {
        _memory.value = emptyList()
        persist()
    }

    fun sendToCalculator(value: String) {
        val cleaned = NumberFormatter.stripGrouping(value)
        setExpressionRaw(cleaned, cleaned.length)
        _currentMode.value = AppMode.CALCULATOR
    }

    // --- Graphing ---
    private val graphPalette = listOf(0xFF38BDF8, 0xFFA78BFA, 0xFF34D399, 0xFFFB7185, 0xFFFBBF24, 0xFF2DD4BF)

    fun addEquation(expr: String = "", type: GraphPlotType = GraphPlotType.CARTESIAN) {
        _equations.update { list ->
            val color = graphPalette[list.size % graphPalette.size]
            list + GraphEquation(++nextId, expr, if (type == GraphPlotType.PARAMETRIC) "sin(t)" else "", color, true, type)
        }
        persist()
    }

    fun updateEquation(id: Long, transform: (GraphEquation) -> GraphEquation) {
        _equations.update { list -> list.map { if (it.id == id) transform(it) else it } }
        persist(debounceMs = 350L)
    }

    fun removeEquation(id: Long) {
        _equations.update { it.filterNot { eq -> eq.id == id } }
        persist()
    }

    fun updateSlider(name: String, value: Double) {
        _sliders.update { list ->
            list.map { if (it.name == name) it.copy(value = value.coerceIn(it.min, it.max)) else it }
        }
        persist(debounceMs = 350L)
    }

    fun updateSliderRange(name: String, min: Double, max: Double): String? {
        if (!min.isFinite() || !max.isFinite()) return "Enter valid finite bounds"
        if (min >= max) return "Min must be less than Max"
        _sliders.update { list ->
            list.map {
                if (it.name == name) it.copy(min = min, max = max, value = it.value.coerceIn(min, max))
                else it
            }
        }
        persist()
        return null
    }

    fun addSlider(name: String): String? {
        val clean = name.trim().take(4)
        if (clean.isEmpty()) return "Enter a parameter name"
        if (clean.lowercase() in reservedGraphVars) return "'$clean' is reserved (use e.g. k, m, c)"
        if (_sliders.value.any { it.name == clean }) return "'$clean' already exists"
        _sliders.update { it + GraphSlider(clean, 1.0, -10.0, 10.0) }
        persist()
        return null
    }

    fun removeSlider(name: String) {
        _sliders.update { it.filterNot { sl -> sl.name == name } }
        persist()
    }

    fun resetSliders() {
        _sliders.value = defaultSliders
        persist()
    }

    fun tryGuideExample(mode: AppMode, example: String) {
        when (mode) {
            AppMode.CALCULATOR -> {
                setExpressionRaw(example, example.length)
                _currentMode.value = AppMode.CALCULATOR
            }
            AppMode.GRAPH -> {
                val type = when {
                    Regex("\\by\\b").containsMatchIn(example) -> GraphPlotType.CARTESIAN_Y
                    Regex("\\b(t|theta)\\b").containsMatchIn(example) -> GraphPlotType.POLAR
                    else -> GraphPlotType.CARTESIAN
                }
                if (example.contains("h") && _sliders.value.none { it.name == "h" }) addSlider("h")
                if (example.contains("k") && _sliders.value.none { it.name == "k" }) addSlider("k")
                if (_equations.value.none { it.expr == example && it.type == type }) {
                    addEquation(example, type)
                }
                _currentMode.value = AppMode.GRAPH
            }
            AppMode.CONSOLE -> {
                _currentMode.value = AppMode.CONSOLE
                evalConsole(example)
            }
            else -> _currentMode.value = mode
        }
    }

    // --- Programmer ---
    fun setProgValue(v: BigInteger) {
        _progValue.value = ProgrammerEngine.maskFor(_progBitWidth.value, v, _progSigned.value)
        persist(debounceMs = 300L)
    }

    fun setProgBitWidth(bw: BitWidth) {
        _progBitWidth.value = bw
        _progValue.value = ProgrammerEngine.maskFor(bw, _progValue.value, _progSigned.value)
        persist()
    }

    fun toggleProgSigned() {
        _progSigned.value = !_progSigned.value
        _progValue.value = ProgrammerEngine.maskFor(_progBitWidth.value, _progValue.value, _progSigned.value)
        persist()
    }

    fun setProgBase(base: Int) {
        _progBase.value = base.coerceIn(2, 62)
        persist()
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
        _isComputing.value = true
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) {
                runCatching { engine.evaluate(trimmed, opts, updateAns = true) }
            }
            _isComputing.value = false
            outcome.onSuccess { res ->
                val fullStr = if (res.value is CalcValue.Real) res.value.format(opts, fullPrecision = true) else res.formatted
                val strippedLen = fullStr.replace(",", "").replace(" ", "").replace("-", "").replace(".", "").length
                val digitNote = if (res.value is CalcValue.Real && strippedLen > 20) "$strippedLen digits" else res.altFraction
                _consoleEntries.update {
                    it + ConsoleEntry(++nextId, trimmed, fullStr, isError = false, altInfo = digitNote)
                }
                _history.update {
                    listOf(HistoryEntry(++nextId, trimmed, res.formatted, fullStr, res.altFraction, System.currentTimeMillis(), mode = "REPL")) + it.take(499)
                }
                persist(debounceMs = 0L)
            }.onFailure { e ->
                _consoleEntries.update {
                    it + ConsoleEntry(++nextId, trimmed, e.message ?: "Error", isError = true)
                }
                persist()
            }
        }
    }

    fun clearConsole() {
        _consoleEntries.value = emptyList()
        persist()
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
