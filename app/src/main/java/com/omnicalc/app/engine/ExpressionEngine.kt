package com.omnicalc.app.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.security.SecureRandom
import kotlin.math.*

data class UserFunction(val name: String, val params: List<String>, val body: String)

data class EvalResult(
    val value: CalcValue,
    val formatted: String,
    val altFraction: String? = null,
    val assignedLabel: String? = null
)

class ExpressionEngine {
    val variables = linkedMapOf<String, CalcValue>()
    val functions = linkedMapOf<String, UserFunction>()
    private val rng = SecureRandom()

    var lastAnswer: CalcValue = CalcValue.Real(BigDecimal.ZERO)

    fun evaluate(input: String, options: CalcFormatOptions = CalcFormatOptions(), updateAns: Boolean = true): EvalResult {
        val raw = input.trim()
        if (raw.isEmpty()) return EvalResult(CalcValue.Real(BigDecimal.ZERO), "0")

        // Support multi-statement separated by ';'
        val statements = splitTopLevel(raw, ';').map { it.trim() }.filter { it.isNotEmpty() }
        var lastResult = EvalResult(CalcValue.Real(BigDecimal.ZERO), "0")
        for (stmt in statements) {
            lastResult = evaluateSingle(stmt, options, updateAns)
        }
        return lastResult
    }

    private fun evaluateSingle(stmt: String, options: CalcFormatOptions, updateAns: Boolean): EvalResult {
        val norm = normalize(stmt)

        // Check function definition: f(x, y) = expr
        val fnDefMatch = Regex("""^([a-zA-Z_][a-zA-Z0-9_]*)\s*\(([^)]*)\)\s*=(?!=)\s*(.+)$""").matchEntire(norm)
        if (fnDefMatch != null) {
            val name = fnDefMatch.groupValues[1]
            if (name.lowercase() !in BUILTIN_FUNCTIONS) {
                val params = fnDefMatch.groupValues[2].split(',').map { it.trim() }.filter { it.isNotEmpty() }
                val body = fnDefMatch.groupValues[3].trim()
                if (params.all { Regex("[a-zA-Z_][a-zA-Z0-9_]*").matches(it) }) {
                    functions[name] = UserFunction(name, params, body)
                    val msg = "Defined $name(${params.joinToString(", ")}) = $body"
                    return EvalResult(CalcValue.Text(msg), msg, assignedLabel = name)
                }
            }
        }

        // Check variable assignment: x = expr
        val varDefMatch = Regex("""^([a-zA-Z_][a-zA-Z0-9_]*)\s*=(?!=)\s*(.+)$""").matchEntire(norm)
        if (varDefMatch != null) {
            val name = varDefMatch.groupValues[1]
            val rhs = varDefMatch.groupValues[2].trim()
            val value = parseAndEval(rhs, options, emptyMap())
            variables[name] = value
            if (updateAns) lastAnswer = value
            val fmt = value.format(options)
            return EvalResult(value, "$name = $fmt", assignedLabel = name)
        }

        val value = parseAndEval(norm, options, emptyMap())
        if (updateAns) lastAnswer = value
        val formatted = value.format(options)
        val altFrac = computeAltFraction(value, options)
        return EvalResult(value, formatted, altFrac)
    }

    private fun computeAltFraction(value: CalcValue, options: CalcFormatOptions): String? {
        if (value !is CalcValue.Real) return null
        val v = value.value
        val stripped = v.stripTrailingZeros()
        if (stripped.scale() <= 0) return null
        val f = value.exactFraction ?: Fraction.fromBigDecimal(v, BigInteger.valueOf(1_000_000L))
        if (f.den == BigInteger.ONE || f.den.toString().length > 9) return null
        val err = f.toBigDecimal(30).subtract(v).abs()
        val ok = err <= BigDecimal("1e-10").multiply(v.abs().max(BigDecimal.ONE))
        return if (ok && f.toPrettyString() != value.format(options)) {
            if (f.num.abs() > f.den) "${f.toPrettyString()} (${f.toMixedString()})" else f.toPrettyString()
        } else null
    }

    /**
     * Fast Double evaluation for 60fps graphing and adaptive calculus quadrature.
     */
    fun evalDouble(
        expr: String,
        vars: Map<String, Double>,
        angleUnit: AngleUnit = AngleUnit.RAD
    ): Double {
        val norm = normalize(expr)
        val tokens = tokenize(norm)
        val p = FastDoubleParser(tokens, vars, angleUnit, functions)
        return p.parseLogical()
    }

    /**
     * Pre-compiles an expression once into a lightweight Double AST so graphing
     * loops evaluate hundreds of samples without re-normalizing or re-tokenizing.
     */
    fun compileDouble(expr: String): CompiledDoubleExpr? {
        if (expr.isBlank()) return null
        return runCatching {
            val norm = normalize(expr)
            val tokens = tokenize(norm)
            if (tokens.isEmpty()) return null
            val ast = DoubleAstCompiler(tokens).parse()
            CompiledDoubleExpr(ast)
        }.getOrNull()
    }

    fun evalCompiled(
        compiled: CompiledDoubleExpr,
        vars: Map<String, Double>,
        angleUnit: AngleUnit = AngleUnit.RAD
    ): Double = compiled.eval(vars, angleUnit)

    fun exportUserVariables(): Map<String, String> {
        val rawOpts = CalcFormatOptions(
            precision = 200,
            displayDigits = 200,
            formatMode = NumberFormatMode.NORMAL,
            groupingStyle = GroupingStyle.NONE
        )
        val out = linkedMapOf<String, String>()
        variables.forEach { (k, v) ->
            if (v !is CalcValue.Text) {
                out[k] = v.format(rawOpts, fullPrecision = true)
            }
        }
        return out
    }

    fun exportUserFunctions(): List<UserFunction> = functions.values.toList()

    fun importUserState(vars: Map<String, String>, funcs: List<UserFunction>, options: CalcFormatOptions = CalcFormatOptions()) {
        funcs.forEach { fn ->
            if (fn.name.isNotBlank() && fn.name.lowercase() !in BUILTIN_FUNCTIONS) {
                functions[fn.name] = fn
            }
        }
        vars.forEach { (name, expr) ->
            if (name.isNotBlank() && expr.isNotBlank()) {
                runCatching {
                    val value = parseAndEval(normalize(expr), options, emptyMap())
                    variables[name] = value
                }
            }
        }
    }

    fun tryPreview(input: String, options: CalcFormatOptions): String? {
        val raw = input.trim()
        if (raw.isEmpty()) return null
        return try {
            val balanced = autoCloseParens(raw)
            val res = evaluate(balanced, options, updateAns = false)
            if (res.assignedLabel != null) null else res.formatted
        } catch (_: Exception) {
            null
        }
    }

    fun autoCloseParens(expr: String): String {
        val open = expr.count { it == '(' }
        val close = expr.count { it == ')' }
        return if (open > close) expr + ")".repeat(open - close) else expr
    }

    private fun parseAndEval(expr: String, options: CalcFormatOptions, localVars: Map<String, CalcValue>): CalcValue {
        val tokens = tokenize(expr)
        if (tokens.isEmpty()) return CalcValue.Real(BigDecimal.ZERO)
        val parser = BigParser(tokens, expr, options, localVars, this)
        val result = parser.parseLogical()
        if (!parser.atEnd()) {
            throw CalculationException("Unexpected token '${parser.peek().raw}' at position ${parser.peek().start}")
        }
        return result
    }

    private fun normalize(s: String): String = s
        .replace("×", "*")
        .replace("·", "*")
        .replace("÷", "/")
        .replace("−", "-")
        .replace("–", "-")
        .replace("π", "pi")
        .replace("τ", "tau")
        .replace("φ", "phi")
        .replace("∞", "inf")
        .replace("√(", "sqrt(")
        .replace("∛(", "cbrt(")
        .let { s0 ->
            Regex("""√([0-9]+(?:\.[0-9]+)?|[a-zA-Z_][a-zA-Z0-9_]*)""").replace(s0) { "sqrt(${it.groupValues[1]})" }
        }
        .let { s0 ->
            Regex("""∛([0-9]+(?:\.[0-9]+)?|[a-zA-Z_][a-zA-Z0-9_]*)""").replace(s0) { "cbrt(${it.groupValues[1]})" }
        }
        .replace("²", "^2")
        .replace("³", "^3")
        .replace("⁴", "^4")
        .replace("⁻¹", "^(-1)")
        .replace("°", "*(pi/180)")
        .replace("≠", "!=")
        .replace("≤", "<=")
        .replace("≥", ">=")

    internal fun lookupConstant(name: String, options: CalcFormatOptions): CalcValue? {
        val p = options.precision
        return when (name.lowercase()) {
            "pi" -> CalcValue.Real(BigMath.pi(p))
            "tau" -> CalcValue.Real(BigMath.tau(p))
            "e" -> CalcValue.Real(BigMath.e(p))
            "phi" -> CalcValue.Real(BigMath.phi(p))
            "i" -> CalcValue.Complex(ComplexBig.I)
            "ans" -> lastAnswer
            "c_light" -> CalcValue.Real(BigDecimal("299792458"))
            "h_planck" -> CalcValue.Real(BigDecimal("6.62607015E-34"))
            "hbar" -> CalcValue.Real(BigDecimal("1.054571817E-34"))
            "g_grav" -> CalcValue.Real(BigDecimal("6.67430E-11"))
            "g0" -> CalcValue.Real(BigDecimal("9.80665"))
            "eps0" -> CalcValue.Real(BigDecimal("8.8541878128E-12"))
            "mu0" -> CalcValue.Real(BigDecimal("1.25663706212E-6"))
            "qe" -> CalcValue.Real(BigDecimal("1.602176634E-19"))
            "kb" -> CalcValue.Real(BigDecimal("1.380649E-23"))
            "na" -> CalcValue.Real(BigDecimal("6.02214076E23"))
            "r_gas" -> CalcValue.Real(BigDecimal("8.314462618"))
            "sigma_sb" -> CalcValue.Real(BigDecimal("5.670374419E-8"))
            "me" -> CalcValue.Real(BigDecimal("9.1093837015E-31"))
            "mp" -> CalcValue.Real(BigDecimal("1.67262192369E-27"))
            "mn" -> CalcValue.Real(BigDecimal("1.67492749804E-27"))
            else -> null
        }
    }

    internal fun randomDouble(): Double = rng.nextDouble()
    internal fun randomLongRange(a: Long, b: Long): Long {
        val lo = min(a, b); val hi = max(a, b)
        val span = hi - lo + 1
        return lo + (rng.nextDouble() * span).toLong().coerceIn(0, (span - 1).coerceAtLeast(0))
    }

    // --- Tokenizer ---
    internal enum class TokType { NUM, IDENT, OP, LPAREN, RPAREN, COMMA, LBRACK, RBRACK }
    internal data class Tok(val type: TokType, val raw: String, val start: Int, val end: Int)

    internal fun tokenize(s: String): List<Tok> {
        val raw = mutableListOf<Tok>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c.isWhitespace() -> i++
                c == '(' -> { raw.add(Tok(TokType.LPAREN, "(", i, i + 1)); i++ }
                c == ')' -> { raw.add(Tok(TokType.RPAREN, ")", i, i + 1)); i++ }
                c == '[' -> { raw.add(Tok(TokType.LBRACK, "[", i, i + 1)); i++ }
                c == ']' -> { raw.add(Tok(TokType.RBRACK, "]", i, i + 1)); i++ }
                c == ',' -> { raw.add(Tok(TokType.COMMA, ",", i, i + 1)); i++ }
                // Hex / Bin / Oct literals
                c == '0' && i + 1 < s.length && s[i + 1] in "xXbBoO" -> {
                    val start = i
                    i += 2
                    while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_')) i++
                    raw.add(Tok(TokType.NUM, s.substring(start, i), start, i))
                }
                c.isDigit() || (c == '.' && i + 1 < s.length && s[i + 1].isDigit()) -> {
                    val start = i
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                    // Scientific notation e.g. 1.5e-10
                    if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
                        val save = i
                        i++
                        if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
                        if (i < s.length && s[i].isDigit()) {
                            while (i < s.length && s[i].isDigit()) i++
                        } else {
                            i = save // 'e' was Euler's number (implicit multiplication e.g. 2e)
                        }
                    }
                    raw.add(Tok(TokType.NUM, s.substring(start, i), start, i))
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_')) i++
                    raw.add(Tok(TokType.IDENT, s.substring(start, i), start, i))
                }
                // Two-character operators
                i + 1 < s.length && s.substring(i, i + 2) in TWO_CHAR_OPS -> {
                    raw.add(Tok(TokType.OP, s.substring(i, i + 2), i, i + 2))
                    i += 2
                }
                c in "+-*/^%!&|~<>=?" -> {
                    raw.add(Tok(TokType.OP, c.toString(), i, i + 1))
                    i++
                }
                else -> throw CalculationException("Unexpected symbol '$c'")
            }
        }

        // Insert implicit multiplication '*'
        val out = mutableListOf<Tok>()
        for (idx in raw.indices) {
            val cur = raw[idx]
            if (idx > 0) {
                val prev = raw[idx - 1]
                val prevEndsValue = prev.type == TokType.NUM ||
                    prev.type == TokType.RPAREN ||
                    prev.type == TokType.RBRACK ||
                    prev.raw == "!" || prev.raw == "!!" ||
                    (prev.type == TokType.IDENT && !(cur.type == TokType.LPAREN && isFnName(prev.raw)))
                val curStartsValue = cur.type == TokType.LPAREN ||
                    cur.type == TokType.NUM ||
                    cur.type == TokType.IDENT
                if (prevEndsValue && curStartsValue) {
                    // Don't multiply if prev is unknown ident directly followed by '(' (could be user error or fn call)
                    val skipCall = prev.type == TokType.IDENT && cur.type == TokType.LPAREN &&
                        (prev.raw.lowercase() !in KNOWN_CONSTANTS && !variables.containsKey(prev.raw))
                    if (!skipCall) {
                        out.add(Tok(TokType.OP, "*", prev.end, cur.start))
                    }
                }
            }
            out.add(cur)
        }
        return out
    }

    internal fun isFnName(name: String): Boolean {
        val low = name.lowercase()
        return low in BUILTIN_FUNCTIONS || functions.containsKey(name)
    }

    internal fun splitTopLevel(s: String, sep: Char): List<String> {
        val out = mutableListOf<String>()
        var depth = 0
        var start = 0
        for (i in s.indices) {
            when (s[i]) {
                '(', '[' -> depth++
                ')', ']' -> depth = (depth - 1).coerceAtLeast(0)
                sep -> if (depth == 0) {
                    out.add(s.substring(start, i))
                    start = i + 1
                }
            }
        }
        out.add(s.substring(start))
        return out
    }

    // --- Arbitrary-Precision Recursive Descent Parser ---
    private class BigParser(
        private val tokens: List<Tok>,
        private val source: String,
        private val options: CalcFormatOptions,
        private val localVars: Map<String, CalcValue>,
        private val engine: ExpressionEngine
    ) {
        private var pos = 0
        private val p = options.precision

        fun atEnd() = pos >= tokens.size
        fun peek() = tokens[pos]
        fun consume() = tokens[pos++]
        fun matchOp(op: String): Boolean {
            if (!atEnd() && peek().type == TokType.OP && peek().raw == op) { pos++; return true }
            return false
        }

        fun parseLogical(): CalcValue {
            var left = parseComparison()
            while (!atEnd() && peek().type == TokType.OP && (peek().raw == "&&" || peek().raw == "||")) {
                val op = consume().raw
                val right = parseComparison()
                val lb = left.asReal().signum() != 0
                val rb = right.asReal().signum() != 0
                left = CalcValue.Bool(if (op == "&&") lb && rb else lb || rb)
            }
            return left
        }

        private fun parseComparison(): CalcValue {
            var left = parseBitwise()
            while (!atEnd() && peek().type == TokType.OP && peek().raw in listOf("==", "!=", "<", "<=", ">", ">=")) {
                val op = consume().raw
                val right = parseBitwise()
                val cmp = left.asReal().compareTo(right.asReal())
                left = CalcValue.Bool(
                    when (op) {
                        "==" -> cmp == 0
                        "!=" -> cmp != 0
                        "<" -> cmp < 0
                        "<=" -> cmp <= 0
                        ">" -> cmp > 0
                        else -> cmp >= 0
                    }
                )
            }
            return left
        }

        private fun parseBitwise(): CalcValue {
            var left = parseShift()
            while (!atEnd() && peek().type == TokType.OP && peek().raw in listOf("&", "|")) {
                val op = consume().raw
                val right = parseShift()
                val lbi = left.asBigInteger()
                val rbi = right.asBigInteger()
                val res = if (op == "&") lbi.and(rbi) else lbi.or(rbi)
                left = CalcValue.Real(BigDecimal(res))
            }
            return left
        }

        private fun parseShift(): CalcValue {
            var left = parseAdd()
            while (!atEnd() && peek().type == TokType.OP && peek().raw in listOf("<<", ">>")) {
                val op = consume().raw
                val right = parseAdd()
                val lbi = left.asBigInteger()
                val shift = right.asBigInteger().toInt()
                val res = if (op == "<<") lbi.shiftLeft(shift) else lbi.shiftRight(shift)
                left = CalcValue.Real(BigDecimal(res))
            }
            return left
        }

        private fun parseAdd(): CalcValue {
            var left = parseMul()
            while (!atEnd() && peek().type == TokType.OP && (peek().raw == "+" || peek().raw == "-")) {
                val op = consume().raw
                val right = parseMul()
                // Smart calculator percentage: A + B% = A + A*(B/100)
                val rightIsPercent = pos > 0 && tokens[pos - 1].raw == "%"
                left = if (rightIsPercent && left is CalcValue.Real && right is CalcValue.Real) {
                    val delta = left.value.multiply(right.value, BigMath.mc(p + 10))
                    CalcValue.Real(if (op == "+") left.value.add(delta, BigMath.mc(p + 10)) else left.value.subtract(delta, BigMath.mc(p + 10)))
                } else {
                    combineAddSub(left, right, op == "+")
                }
            }
            return left
        }

        private fun parseMul(): CalcValue {
            var left = parseUnary()
            while (!atEnd() && peek().type == TokType.OP && (peek().raw == "*" || peek().raw == "/" || peek().raw == "%")) {
                // Distinguish binary modulo '%' vs postfix percent '%'
                if (peek().raw == "%" && (pos + 1 >= tokens.size || tokens[pos + 1].type in listOf(TokType.RPAREN, TokType.COMMA, TokType.OP))) {
                    break
                }
                val op = consume().raw
                val right = parseUnary()
                left = when (op) {
                    "*" -> combineMul(left, right)
                    "/" -> combineDiv(left, right)
                    else -> CalcValue.Real(BigMath.mod(left.asReal(), right.asReal()))
                }
            }
            return left
        }

        private fun parseUnary(): CalcValue {
            if (!atEnd() && peek().type == TokType.OP) {
                when (peek().raw) {
                    "+" -> { consume(); return parseUnary() }
                    "-" -> {
                        consume()
                        val v = parseUnary()
                        return when (v) {
                            is CalcValue.Real -> CalcValue.Real(v.value.negate(), v.exactFraction?.unaryMinus())
                            is CalcValue.Complex -> CalcValue.Complex(v.value.negate())
                            else -> throw CalculationException("Cannot negate this value")
                        }
                    }
                    "~" -> { consume(); return CalcValue.Real(BigDecimal(parseUnary().asBigInteger().not())) }
                }
            }
            return parsePower()
        }

        private fun parsePower(): CalcValue {
            var base = parsePostfix()
            if (matchOp("^")) {
                val exp = parseUnary() // Right-associative: 2^3^2 = 512
                base = combinePow(base, exp)
            }
            return base
        }

        private fun parsePostfix(): CalcValue {
            var value = parsePrimary()
            while (!atEnd() && peek().type == TokType.OP) {
                when (peek().raw) {
                    "!" -> {
                        consume()
                        value = evalFactorial(value)
                    }
                    "!!" -> {
                        consume()
                        val n = value.asBigInteger().toInt()
                        value = CalcValue.Real(BigDecimal(BigMath.doubleFactorial(n)))
                    }
                    "%" -> {
                        val nextStartsValue = pos + 1 < tokens.size &&
                            tokens[pos + 1].type in listOf(TokType.NUM, TokType.IDENT, TokType.LPAREN)
                        if (nextStartsValue) break // Treat as binary modulo instead
                        consume()
                        value = combineDiv(value, CalcValue.Real(BigDecimal.valueOf(100)))
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): CalcValue {
            if (atEnd()) throw CalculationException("Incomplete expression")
            val t = consume()
            return when (t.type) {
                TokType.NUM -> parseNumberLiteral(t.raw)
                TokType.LPAREN -> {
                    val v = parseLogical()
                    if (atEnd() || peek().type != TokType.RPAREN) {
                        throw CalculationException("Missing closing parenthesis ')'")
                    }
                    consume()
                    v
                }
                TokType.LBRACK -> {
                    val items = mutableListOf<BigDecimal>()
                    while (!atEnd() && peek().type != TokType.RBRACK) {
                        items.add(parseLogical().asReal())
                        if (!atEnd() && peek().type == TokType.COMMA) consume()
                    }
                    if (atEnd() || peek().type != TokType.RBRACK) throw CalculationException("Missing ']'")
                    consume()
                    CalcValue.Vec(items)
                }
                TokType.IDENT -> {
                    val name = t.raw
                    if (!atEnd() && peek().type == TokType.LPAREN) {
                        parseFunctionCall(name)
                    } else {
                        localVars[name]
                            ?: engine.variables[name]
                            ?: engine.lookupConstant(name, options)
                            ?: throw CalculationException("Unknown variable or constant '$name'")
                    }
                }
                else -> throw CalculationException("Unexpected token '${t.raw}'")
            }
        }

        private fun parseFunctionCall(name: String): CalcValue {
            val openParen = consume() // '('
            // Capture raw argument slices by scanning balanced parens so calculus/symbolic functions work!
            var depth = 1
            var cursor = openParen.end
            val startRaw = cursor
            while (depth > 0 && cursor < source.length) {
                when (source[cursor]) {
                    '(' -> depth++
                    ')' -> depth--
                }
                if (depth > 0) cursor++
            }
            val rawInside = if (cursor <= source.length) source.substring(startRaw, cursor) else ""
            val rawArgs = if (rawInside.isBlank()) emptyList() else engine.splitTopLevel(rawInside, ',').map { it.trim() }

            val low = name.lowercase()
            // Special lazy-arg functions (do NOT pre-evaluate expression argument)
            if (low in LAZY_FUNCTIONS) {
                skipToMatchingRParen()
                return evalLazyFunction(low, rawArgs)
            }

            val args = mutableListOf<CalcValue>()
            while (!atEnd() && peek().type != TokType.RPAREN) {
                args.add(parseLogical())
                if (!atEnd() && peek().type == TokType.COMMA) consume()
            }
            if (atEnd() || peek().type != TokType.RPAREN) {
                throw CalculationException("Missing ')' after $name(")
            }
            consume()

            // User-defined function check
            val userFn = engine.functions[name]
            if (userFn != null && low !in BUILTIN_FUNCTIONS) {
                if (args.size != userFn.params.size) {
                    throw CalculationException("$name expects ${userFn.params.size} argument(s), got ${args.size}")
                }
                val scope = localVars.toMutableMap()
                userFn.params.forEachIndexed { i, param -> scope[param] = args[i] }
                return engine.parseAndEval(userFn.body, options, scope)
            }

            return evalBuiltin(low, args)
        }

        private fun skipToMatchingRParen() {
            var depth = 1
            while (!atEnd() && depth > 0) {
                val tk = consume()
                if (tk.type == TokType.LPAREN) depth++
                else if (tk.type == TokType.RPAREN) depth--
            }
            if (depth != 0) throw CalculationException("Missing closing ')'")
        }

        private fun evalLazyFunction(low: String, rawArgs: List<String>): CalcValue {
            fun doubleVars(): Map<String, Double> {
                val m = mutableMapOf<String, Double>()
                engine.variables.forEach { (k, v) -> if (v is CalcValue.Real) m[k] = v.value.toDouble() }
                localVars.forEach { (k, v) -> if (v is CalcValue.Real) m[k] = v.value.toDouble() }
                return m
            }
            return when (low) {
                "sderiv", "diff_sym" -> {
                    if (rawArgs.isEmpty()) throw CalculationException("Usage: sderiv(expr, [var])")
                    val v = rawArgs.getOrNull(1)?.ifBlank { "x" } ?: "x"
                    CalcValue.Text(SymbolicEngine.differentiate(rawArgs[0], v))
                }
                "simplify" -> {
                    if (rawArgs.isEmpty()) throw CalculationException("Usage: simplify(expr)")
                    CalcValue.Text(SymbolicEngine.simplifyExpression(rawArgs[0]))
                }
                "integrate", "int" -> {
                    // integrate(expr, a, b) OR integrate(expr, var, a, b)
                    if (rawArgs.size == 3) {
                        val a = engine.evalDouble(rawArgs[1], doubleVars(), options.angleUnit)
                        val b = engine.evalDouble(rawArgs[2], doubleVars(), options.angleUnit)
                        val base = doubleVars()
                        val res = SolverEngine.integrate({ x ->
                            engine.evalDouble(rawArgs[0], base + ("x" to x), options.angleUnit)
                        }, a, b)
                        CalcValue.Real(BigDecimal.valueOf(res).round(BigMath.mc(14)))
                    } else if (rawArgs.size >= 4) {
                        val vName = rawArgs[1]
                        val a = engine.evalDouble(rawArgs[2], doubleVars(), options.angleUnit)
                        val b = engine.evalDouble(rawArgs[3], doubleVars(), options.angleUnit)
                        val base = doubleVars()
                        val res = SolverEngine.integrate({ x ->
                            engine.evalDouble(rawArgs[0], base + (vName to x), options.angleUnit)
                        }, a, b)
                        CalcValue.Real(BigDecimal.valueOf(res).round(BigMath.mc(14)))
                    } else throw CalculationException("Usage: integrate(expr, [var,] a, b)")
                }
                "deriv", "ddx" -> {
                    // deriv(expr, x0) OR deriv(expr, var, x0)
                    val (exprStr, vName, x0Str) = when (rawArgs.size) {
                        2 -> Triple(rawArgs[0], "x", rawArgs[1])
                        3 -> Triple(rawArgs[0], rawArgs[1], rawArgs[2])
                        else -> throw CalculationException("Usage: deriv(expr, [var,] x0)")
                    }
                    val x0 = engine.evalDouble(x0Str, doubleVars(), options.angleUnit)
                    val base = doubleVars()
                    val res = SolverEngine.derivative({ x ->
                        engine.evalDouble(exprStr, base + (vName to x), options.angleUnit)
                    }, x0)
                    CalcValue.Real(BigDecimal.valueOf(res).round(BigMath.mc(12)))
                }
                "d2", "d2dx2" -> {
                    val (exprStr, vName, x0Str) = when (rawArgs.size) {
                        2 -> Triple(rawArgs[0], "x", rawArgs[1])
                        3 -> Triple(rawArgs[0], rawArgs[1], rawArgs[2])
                        else -> throw CalculationException("Usage: d2(expr, [var,] x0)")
                    }
                    val x0 = engine.evalDouble(x0Str, doubleVars(), options.angleUnit)
                    val base = doubleVars()
                    val res = SolverEngine.secondDerivative({ x ->
                        engine.evalDouble(exprStr, base + (vName to x), options.angleUnit)
                    }, x0)
                    CalcValue.Real(BigDecimal.valueOf(res).round(BigMath.mc(10)))
                }
                "solve" -> {
                    // solve(expr, [var,] guessOrA, [b])
                    if (rawArgs.size < 2) throw CalculationException("Usage: solve(expr, guess) or solve(expr, var, a, b)")
                    val exprPart = rawArgs[0].let {
                        if (it.contains("=")) {
                            val parts = it.split("=")
                            "(${parts[0]}) - (${parts[1]})"
                        } else it
                    }
                    val base = doubleVars()
                    val secondIsIdent = Regex("[a-zA-Z_][a-zA-Z0-9_]*").matches(rawArgs[1]) &&
                        !engine.variables.containsKey(rawArgs[1]) && engine.lookupConstant(rawArgs[1], options) == null
                    val (vName, aStr, bStr) = if (secondIsIdent && rawArgs.size >= 3) {
                        Triple(rawArgs[1], rawArgs[2], rawArgs.getOrNull(3))
                    } else {
                        Triple("x", rawArgs[1], rawArgs.getOrNull(2))
                    }
                    val a = engine.evalDouble(aStr, base, options.angleUnit)
                    val b = bStr?.let { engine.evalDouble(it, base, options.angleUnit) }
                    val root = SolverEngine.findRoot({ x ->
                        engine.evalDouble(exprPart, base + (vName to x), options.angleUnit)
                    }, a, b)
                    CalcValue.Real(BigDecimal.valueOf(root).round(BigMath.mc(14)))
                }
                "sum", "sigma" -> evalSeries(rawArgs, isProduct = false)
                "prod", "product" -> evalSeries(rawArgs, isProduct = true)
                else -> throw CalculationException("Unknown function '$low'")
            }
        }

        private fun evalSeries(rawArgs: List<String>, isProduct: Boolean): CalcValue {
            if (rawArgs.size != 4) throw CalculationException("Usage: ${if (isProduct) "prod" else "sum"}(expr, var, start, end)")
            val exprStr = rawArgs[0]
            val vName = rawArgs[1]
            val start = engine.parseAndEval(rawArgs[2], options, localVars).asBigInteger().toInt()
            val end = engine.parseAndEval(rawArgs[3], options, localVars).asBigInteger().toInt()
            if (end - start > 10_000) throw CalculationException("Series range limit is 10,000 terms")
            val ctx = BigMath.mc(p + 12)
            var acc = if (isProduct) BigDecimal.ONE else BigDecimal.ZERO
            for (k in start..end) {
                val scope = localVars + (vName to CalcValue.Real(BigDecimal.valueOf(k.toLong())))
                val term = engine.parseAndEval(exprStr, options, scope).asReal()
                acc = if (isProduct) acc.multiply(term, ctx) else acc.add(term, ctx)
            }
            return CalcValue.Real(BigMath.stripTrailingZerosClean(acc))
        }

        private fun evalBuiltin(low: String, args: List<CalcValue>): CalcValue {
            fun a1() = args.getOrNull(0) ?: throw CalculationException("$low requires 1 argument")
            fun r1() = a1().asReal()
            fun r2() = (args.getOrNull(1) ?: throw CalculationException("$low requires 2 arguments")).asReal()
            fun r3() = (args.getOrNull(2) ?: throw CalculationException("$low requires 3 arguments")).asReal()
            fun isComplexArg() = args.any { it is CalcValue.Complex && it.value.im.signum() != 0 }

            return when (low) {
                "sin" -> if (isComplexArg()) CalcValue.Complex(a1().asComplex().sin(p))
                    else CalcValue.Real(BigMath.sin(r1(), options.angleUnit, p))
                "cos" -> if (isComplexArg()) CalcValue.Complex(a1().asComplex().cos(p))
                    else CalcValue.Real(BigMath.cos(r1(), options.angleUnit, p))
                "tan" -> if (isComplexArg()) CalcValue.Complex(a1().asComplex().tan(p))
                    else CalcValue.Real(BigMath.tan(r1(), options.angleUnit, p))
                "csc" -> combineDiv(CalcValue.Real(BigDecimal.ONE), evalBuiltin("sin", args))
                "sec" -> combineDiv(CalcValue.Real(BigDecimal.ONE), evalBuiltin("cos", args))
                "cot" -> combineDiv(CalcValue.Real(BigDecimal.ONE), evalBuiltin("tan", args))
                "asin", "arcsin" -> if (isComplexArg() || r1().abs() > BigDecimal.ONE)
                    CalcValue.Complex(a1().asComplex().asin(p))
                    else CalcValue.Real(BigMath.asin(r1(), options.angleUnit, p))
                "acos", "arccos" -> if (isComplexArg() || r1().abs() > BigDecimal.ONE)
                    CalcValue.Complex(a1().asComplex().acos(p))
                    else CalcValue.Real(BigMath.acos(r1(), options.angleUnit, p))
                "atan", "arctan" -> if (isComplexArg()) CalcValue.Complex(a1().asComplex().atan(p))
                    else CalcValue.Real(BigMath.atan(r1(), options.angleUnit, p))
                "atan2" -> CalcValue.Real(BigMath.atan2(r1(), r2(), options.angleUnit, p))
                "acsc" -> CalcValue.Real(BigMath.asin(BigDecimal.ONE.divide(r1(), BigMath.mc(p + 8)), options.angleUnit, p))
                "asec" -> CalcValue.Real(BigMath.acos(BigDecimal.ONE.divide(r1(), BigMath.mc(p + 8)), options.angleUnit, p))
                "acot" -> CalcValue.Real(BigMath.atan(BigDecimal.ONE.divide(r1(), BigMath.mc(p + 8)), options.angleUnit, p))
                "sinh" -> if (isComplexArg()) CalcValue.Complex(a1().asComplex().sinh(p)) else CalcValue.Real(BigMath.sinh(r1(), p))
                "cosh" -> if (isComplexArg()) CalcValue.Complex(a1().asComplex().cosh(p)) else CalcValue.Real(BigMath.cosh(r1(), p))
                "tanh" -> if (isComplexArg()) CalcValue.Complex(a1().asComplex().tanh(p)) else CalcValue.Real(BigMath.tanh(r1(), p))
                "csch" -> CalcValue.Real(BigDecimal.ONE.divide(BigMath.sinh(r1(), p + 6), BigMath.mc(p + 6)))
                "sech" -> CalcValue.Real(BigDecimal.ONE.divide(BigMath.cosh(r1(), p + 6), BigMath.mc(p + 6)))
                "coth" -> CalcValue.Real(BigDecimal.ONE.divide(BigMath.tanh(r1(), p + 6), BigMath.mc(p + 6)))
                "asinh" -> CalcValue.Real(BigMath.asinh(r1(), p))
                "acosh" -> CalcValue.Real(BigMath.acosh(r1(), p))
                "atanh" -> CalcValue.Real(BigMath.atanh(r1(), p))
                "sqrt" -> {
                    if (isComplexArg()) CalcValue.Complex(a1().asComplex().sqrt(p))
                    else {
                        val v = r1()
                        if (v.signum() < 0) CalcValue.Complex(ComplexBig.ofReal(v).sqrt(p))
                        else CalcValue.Real(BigMath.sqrt(v, p))
                    }
                }
                "cbrt" -> CalcValue.Real(BigMath.cbrt(r1(), p))
                "nroot", "root" -> CalcValue.Real(BigMath.nthRoot(r1().toInt(), r2(), p))
                "exp" -> if (isComplexArg()) CalcValue.Complex(a1().asComplex().exp(p)) else CalcValue.Real(BigMath.exp(r1(), p))
                "ln" -> {
                    if (isComplexArg()) CalcValue.Complex(a1().asComplex().ln(p))
                    else {
                        val v = r1()
                        if (v.signum() < 0) CalcValue.Complex(ComplexBig.ofReal(v).ln(p))
                        else CalcValue.Real(BigMath.ln(v, p))
                    }
                }
                "log", "log10" -> if (args.size == 2) CalcValue.Real(BigMath.logBase(r1(), r2(), p))
                    else CalcValue.Real(BigMath.log10(r1(), p))
                "log2" -> CalcValue.Real(BigMath.log2(r1(), p))
                "logbase" -> CalcValue.Real(BigMath.logBase(r1(), r2(), p))
                "abs" -> if (isComplexArg()) CalcValue.Real(a1().asComplex().abs(p)) else CalcValue.Real(r1().abs())
                "re" -> CalcValue.Real(a1().asComplex().re)
                "im" -> CalcValue.Real(a1().asComplex().im)
                "conj" -> CalcValue.Complex(a1().asComplex().conj())
                "arg" -> CalcValue.Real(a1().asComplex().arg(options.angleUnit, p))
                "polar" -> {
                    val c = a1().asComplex()
                    val r = NumberFormatter.formatDecimal(c.abs(p), NumberFormatMode.AUTO, options.displayDigits, 4, options.groupingStyle)
                    val ang = NumberFormatter.formatDecimal(c.arg(options.angleUnit, p), NumberFormatMode.AUTO, options.displayDigits, 4, options.groupingStyle)
                    CalcValue.Text("$r ∠ $ang${if (options.angleUnit == AngleUnit.DEG) "°" else ""}")
                }
                "floor" -> CalcValue.Real(BigMath.floor(r1()))
                "ceil" -> CalcValue.Real(BigMath.ceil(r1()))
                "round" -> {
                    if (args.size == 2) CalcValue.Real(r1().setScale(r2().toInt().coerceIn(0, 100), java.math.RoundingMode.HALF_UP))
                    else CalcValue.Real(BigMath.roundInt(r1()))
                }
                "trunc" -> CalcValue.Real(BigMath.trunc(r1()))
                "frac" -> {
                    val f = Fraction.fromBigDecimal(r1())
                    CalcValue.Text("${f.toPrettyString()}${if (f.num.abs() > f.den && f.den != BigInteger.ONE) "  (${f.toMixedString()})" else ""}")
                }
                "fracpart" -> CalcValue.Real(BigMath.fracPart(r1()))
                "sign", "sgn" -> CalcValue.Real(BigDecimal.valueOf(r1().signum().toLong()))
                "mod" -> CalcValue.Real(BigMath.mod(r1(), r2()))
                "fact", "factorial" -> evalFactorial(a1())
                "gamma" -> CalcValue.Real(BigMath.gamma(r1(), p))
                "lngamma" -> CalcValue.Real(BigDecimal.valueOf(BigMath.lnGammaDouble(r1().toDouble())).round(BigMath.mc(14)))
                "ncr", "comb" -> CalcValue.Real(BigDecimal(BigMath.nCr(a1().asBigInteger(), args[1].asBigInteger())))
                "npr", "perm" -> CalcValue.Real(BigDecimal(BigMath.nPr(a1().asBigInteger(), args[1].asBigInteger())))
                "gcd" -> CalcValue.Real(BigDecimal(args.map { it.asBigInteger() }.reduce { a, b -> BigMath.gcd(a, b) }))
                "lcm" -> CalcValue.Real(BigDecimal(args.map { it.asBigInteger() }.reduce { a, b -> BigMath.lcm(a, b) }))
                "isprime" -> CalcValue.Bool(NumberTheory.isPrime(a1().asBigInteger()))
                "nextprime" -> CalcValue.Real(BigDecimal(NumberTheory.nextPrime(a1().asBigInteger())))
                "prevprime" -> {
                    val pp = NumberTheory.prevPrime(a1().asBigInteger())
                        ?: throw CalculationException("No prime smaller than 2")
                    CalcValue.Real(BigDecimal(pp))
                }
                "factor" -> CalcValue.Text(NumberTheory.formatFactorization(a1().asBigInteger()))
                "totient", "eulerphi" -> CalcValue.Real(BigDecimal(NumberTheory.totient(a1().asBigInteger())))
                "modpow" -> CalcValue.Real(BigDecimal(NumberTheory.modPow(a1().asBigInteger(), args[1].asBigInteger(), args[2].asBigInteger())))
                "modinv" -> CalcValue.Real(BigDecimal(NumberTheory.modInverse(a1().asBigInteger(), args[1].asBigInteger())))
                "extgcd" -> {
                    val eg = NumberTheory.extendedGcd(a1().asBigInteger(), args[1].asBigInteger())
                    CalcValue.Text("gcd=${eg.gcd}, x=${eg.x}, y=${eg.y}")
                }
                "fib" -> CalcValue.Real(BigDecimal(BigMath.fibonacci(a1().asBigInteger().toInt())))
                "lucas" -> CalcValue.Real(BigDecimal(NumberTheory.lucas(a1().asBigInteger().toInt())))
                "catalan" -> CalcValue.Real(BigDecimal(NumberTheory.catalan(a1().asBigInteger().toInt())))
                "tobase" -> CalcValue.Text(NumberTheory.toBase(a1().asBigInteger(), args[1].asBigInteger().toInt()))
                "polyroots" -> {
                    val roots = SolverEngine.polynomialRoots(args.map { it.asReal().toDouble() })
                    val txt = roots.joinToString(", ") { (re, im) ->
                        if (abs(im) < 1e-10) String.format(java.util.Locale.US, "%.6g", re)
                        else String.format(java.util.Locale.US, "%.5g %s %.5gi", re, if (im >= 0) "+" else "−", abs(im))
                    }
                    CalcValue.Text(txt)
                }
                "min" -> CalcValue.Real(args.minOf { it.asReal() })
                "max" -> CalcValue.Real(args.maxOf { it.asReal() })
                "mean", "avg" -> {
                    val sum = args.fold(BigDecimal.ZERO) { acc, v -> acc.add(v.asReal(), BigMath.mc(p + 8)) }
                    CalcValue.Real(sum.divide(BigDecimal.valueOf(args.size.toLong()), BigMath.mc(p + 8)))
                }
                "median" -> CalcValue.Real(BigDecimal.valueOf(StatsEngine.describe(args.map { it.asReal().toDouble() }).median))
                "stddev", "stdev" -> CalcValue.Real(BigDecimal.valueOf(StatsEngine.describe(args.map { it.asReal().toDouble() }).stdSample))
                "var", "variance" -> CalcValue.Real(BigDecimal.valueOf(StatsEngine.describe(args.map { it.asReal().toDouble() }).varSample))
                "normpdf" -> CalcValue.Real(BigDecimal.valueOf(StatsEngine.normalPdf(r1().toDouble(), args.getOrNull(1)?.asReal()?.toDouble() ?: 0.0, args.getOrNull(2)?.asReal()?.toDouble() ?: 1.0)))
                "normcdf" -> CalcValue.Real(BigDecimal.valueOf(StatsEngine.normalCdf(r1().toDouble(), args.getOrNull(1)?.asReal()?.toDouble() ?: 0.0, args.getOrNull(2)?.asReal()?.toDouble() ?: 1.0)))
                "norminv" -> CalcValue.Real(BigDecimal.valueOf(StatsEngine.normalInv(r1().toDouble(), args.getOrNull(1)?.asReal()?.toDouble() ?: 0.0, args.getOrNull(2)?.asReal()?.toDouble() ?: 1.0)))
                "erf" -> CalcValue.Real(BigDecimal.valueOf(StatsEngine.erf(r1().toDouble())))
                "binompmf" -> CalcValue.Real(BigDecimal.valueOf(StatsEngine.binomialPmf(r1().toInt(), r2().toInt(), r3().toDouble())))
                "poissonpmf" -> CalcValue.Real(BigDecimal.valueOf(StatsEngine.poissonPmf(r1().toInt(), r2().toDouble())))
                "dot" -> {
                    val v1 = (a1() as? CalcValue.Vec)?.elements ?: throw CalculationException("dot requires vector arguments [a, b, ...]")
                    val v2 = (args.getOrNull(1) as? CalcValue.Vec)?.elements ?: throw CalculationException("dot requires 2 vectors")
                    CalcValue.Real(MatrixEngine.dot(v1, v2))
                }
                "cross" -> {
                    val v1 = (a1() as? CalcValue.Vec)?.elements ?: throw CalculationException("cross requires vector arguments")
                    val v2 = (args.getOrNull(1) as? CalcValue.Vec)?.elements ?: throw CalculationException("cross requires 2 vectors")
                    CalcValue.Vec(MatrixEngine.cross3(v1, v2))
                }
                "mag", "norm" -> {
                    val v1 = (a1() as? CalcValue.Vec)?.elements ?: throw CalculationException("mag requires a vector [a, b, ...]")
                    CalcValue.Real(MatrixEngine.magnitude(v1))
                }
                "bitand" -> CalcValue.Real(BigDecimal(a1().asBigInteger().and(args[1].asBigInteger())))
                "bitor" -> CalcValue.Real(BigDecimal(a1().asBigInteger().or(args[1].asBigInteger())))
                "bitxor" -> CalcValue.Real(BigDecimal(a1().asBigInteger().xor(args[1].asBigInteger())))
                "bitnot" -> CalcValue.Real(BigDecimal(a1().asBigInteger().not()))
                "popcnt" -> CalcValue.Real(BigDecimal.valueOf(a1().asBigInteger().abs().bitCount().toLong()))
                "deg" -> CalcValue.Real(BigMath.fromRadians(r1(), AngleUnit.DEG, p))
                "rad" -> CalcValue.Real(BigMath.toRadians(r1(), AngleUnit.DEG, p))
                "rand" -> CalcValue.Real(BigDecimal.valueOf(engine.randomDouble()))
                "randint" -> CalcValue.Real(BigDecimal.valueOf(engine.randomLongRange(r1().toLong(), r2().toLong())))
                "clamp" -> CalcValue.Real(r1().coerceIn(r2(), r3()))
                else -> throw CalculationException("Unknown function '$low'")
            }
        }

        private fun evalFactorial(v: CalcValue): CalcValue {
            val r = v.asReal().stripTrailingZeros()
            return if (r.scale() <= 0 && r.signum() >= 0) {
                CalcValue.Real(BigDecimal(BigMath.factorialExact(r.intValueExact())))
            } else {
                CalcValue.Real(BigMath.gamma(r.add(BigDecimal.ONE), p))
            }
        }

        private fun parseNumberLiteral(raw: String): CalcValue {
            val clean = raw.replace("_", "")
            return when {
                clean.startsWith("0x", true) -> CalcValue.Real(BigDecimal(BigInteger(clean.substring(2), 16)))
                clean.startsWith("0b", true) -> CalcValue.Real(BigDecimal(BigInteger(clean.substring(2), 2)))
                clean.startsWith("0o", true) -> CalcValue.Real(BigDecimal(BigInteger(clean.substring(2), 8)))
                else -> CalcValue.Real(BigDecimal(clean))
            }
        }

        private fun combineAddSub(a: CalcValue, b: CalcValue, isAdd: Boolean): CalcValue {
            if (a is CalcValue.Complex || b is CalcValue.Complex) {
                val ac = a.asComplex(); val bc = b.asComplex()
                return CalcValue.Complex(if (isAdd) ac.add(bc, p) else ac.sub(bc, p))
            }
            val ctx = BigMath.mc(p + 12)
            val ar = a.asReal(); val br = b.asReal()
            return CalcValue.Real(BigMath.stripTrailingZerosClean(if (isAdd) ar.add(br, ctx) else ar.subtract(br, ctx)))
        }

        private fun combineMul(a: CalcValue, b: CalcValue): CalcValue {
            if (a is CalcValue.Complex || b is CalcValue.Complex) {
                return CalcValue.Complex(a.asComplex().mul(b.asComplex(), p))
            }
            val ctx = BigMath.mc(p + 12)
            return CalcValue.Real(BigMath.stripTrailingZerosClean(a.asReal().multiply(b.asReal(), ctx)))
        }

        private fun combineDiv(a: CalcValue, b: CalcValue): CalcValue {
            if (a is CalcValue.Complex || b is CalcValue.Complex) {
                return CalcValue.Complex(a.asComplex().div(b.asComplex(), p))
            }
            val ar = a.asReal(); val br = b.asReal()
            if (br.signum() == 0) throw CalculationException("Division by zero")
            val ctx = BigMath.mc(p + 16)
            val exactFrac = try {
                val aS = ar.stripTrailingZeros(); val bS = br.stripTrailingZeros()
                if (aS.scale() <= 0 && bS.scale() <= 0) {
                    Fraction.of(aS.toBigIntegerExact(), bS.toBigIntegerExact())
                } else null
            } catch (_: Exception) { null }
            return CalcValue.Real(BigMath.stripTrailingZerosClean(ar.divide(br, ctx)), exactFrac)
        }

        private fun combinePow(a: CalcValue, b: CalcValue): CalcValue {
            if (a is CalcValue.Complex || b is CalcValue.Complex) {
                return CalcValue.Complex(a.asComplex().pow(b.asComplex(), p))
            }
            val ar = a.asReal(); val br = b.asReal()
            return try {
                CalcValue.Real(BigMath.stripTrailingZerosClean(BigMath.pow(ar, br, p)))
            } catch (e: CalculationException) {
                if (ar.signum() < 0 && e.message?.contains("complex", true) == true) {
                    CalcValue.Complex(ComplexBig.ofReal(ar).pow(ComplexBig.ofReal(br), p))
                } else throw e
            }
        }
    }

    // --- Fast Double Parser for Graphing & Numerical Quadrature ---
    private class FastDoubleParser(
        private val tokens: List<Tok>,
        private val vars: Map<String, Double>,
        private val angleUnit: AngleUnit,
        private val userFns: Map<String, UserFunction>
    ) {
        private var pos = 0
        private fun atEnd() = pos >= tokens.size
        private fun peek() = tokens[pos]
        private fun consume() = tokens[pos++]

        private fun toRad(v: Double) = when (angleUnit) {
            AngleUnit.RAD -> v
            AngleUnit.DEG -> v * PI / 180.0
            AngleUnit.GRAD -> v * PI / 200.0
        }

        private fun fromRad(v: Double) = when (angleUnit) {
            AngleUnit.RAD -> v
            AngleUnit.DEG -> v * 180.0 / PI
            AngleUnit.GRAD -> v * 200.0 / PI
        }

        fun parseLogical(): Double = parseAdd()

        private fun parseAdd(): Double {
            var left = parseMul()
            while (!atEnd() && peek().type == TokType.OP && (peek().raw == "+" || peek().raw == "-")) {
                val op = consume().raw
                val right = parseMul()
                left = if (op == "+") left + right else left - right
            }
            return left
        }

        private fun parseMul(): Double {
            var left = parseUnary()
            while (!atEnd() && peek().type == TokType.OP && (peek().raw == "*" || peek().raw == "/" || peek().raw == "%")) {
                val op = consume().raw
                val right = parseUnary()
                left = when (op) {
                    "*" -> left * right
                    "/" -> left / right
                    else -> left % right
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            if (!atEnd() && peek().type == TokType.OP) {
                when (peek().raw) {
                    "+" -> { consume(); return parseUnary() }
                    "-" -> { consume(); return -parseUnary() }
                }
            }
            return parsePow()
        }

        private fun parsePow(): Double {
            var b = parsePostfix()
            if (!atEnd() && peek().type == TokType.OP && peek().raw == "^") {
                consume()
                b = b.pow(parseUnary())
            }
            return b
        }

        private fun parsePostfix(): Double {
            var v = parsePrimary()
            while (!atEnd() && peek().type == TokType.OP && peek().raw == "!") {
                consume()
                v = BigMath.gammaDouble(v + 1.0)
            }
            return v
        }

        private fun parsePrimary(): Double {
            if (atEnd()) return Double.NaN
            val t = consume()
            return when (t.type) {
                TokType.NUM -> t.raw.toDoubleOrNull() ?: Double.NaN
                TokType.LPAREN -> {
                    val v = parseLogical()
                    if (!atEnd() && peek().type == TokType.RPAREN) consume()
                    v
                }
                TokType.IDENT -> {
                    val name = t.raw
                    if (!atEnd() && peek().type == TokType.LPAREN) {
                        consume()
                        val args = mutableListOf<Double>()
                        while (!atEnd() && peek().type != TokType.RPAREN) {
                            args.add(parseLogical())
                            if (!atEnd() && peek().type == TokType.COMMA) consume()
                        }
                        if (!atEnd() && peek().type == TokType.RPAREN) consume()
                        evalFastFn(name.lowercase(), args)
                    } else {
                        vars[name] ?: when (name.lowercase()) {
                            "pi" -> PI
                            "tau" -> 2.0 * PI
                            "e" -> E
                            "phi" -> (1.0 + sqrt(5.0)) / 2.0
                            else -> Double.NaN
                        }
                    }
                }
                else -> Double.NaN
            }
        }

        private fun evalFastFn(fn: String, a: List<Double>): Double {
            val x = a.getOrElse(0) { Double.NaN }
            return when (fn) {
                "sin" -> sin(toRad(x))
                "cos" -> cos(toRad(x))
                "tan" -> tan(toRad(x))
                "csc" -> 1.0 / sin(toRad(x))
                "sec" -> 1.0 / cos(toRad(x))
                "cot" -> 1.0 / tan(toRad(x))
                "asin", "arcsin" -> fromRad(asin(x))
                "acos", "arccos" -> fromRad(acos(x))
                "atan", "arctan" -> fromRad(atan(x))
                "atan2" -> fromRad(atan2(x, a.getOrElse(1) { 0.0 }))
                "sinh" -> sinh(x)
                "cosh" -> cosh(x)
                "tanh" -> tanh(x)
                "asinh" -> asinh(x)
                "acosh" -> acosh(x)
                "atanh" -> atanh(x)
                "sqrt" -> sqrt(x)
                "cbrt" -> Math.cbrt(x)
                "exp" -> exp(x)
                "ln" -> ln(x)
                "log", "log10" -> if (a.size == 2) ln(a[1]) / ln(x) else log10(x)
                "log2" -> log2(x)
                "abs" -> abs(x)
                "floor" -> floor(x)
                "ceil" -> ceil(x)
                "round" -> round(x)
                "sign", "sgn" -> sign(x)
                "gamma" -> BigMath.gammaDouble(x)
                "erf" -> StatsEngine.erf(x)
                "normpdf" -> StatsEngine.normalPdf(x, a.getOrElse(1) { 0.0 }, a.getOrElse(2) { 1.0 })
                "normcdf" -> StatsEngine.normalCdf(x, a.getOrElse(1) { 0.0 }, a.getOrElse(2) { 1.0 })
                "min" -> a.minOrNull() ?: Double.NaN
                "max" -> a.maxOrNull() ?: Double.NaN
                else -> Double.NaN
            }
        }
    }

    companion object {
        private val TWO_CHAR_OPS = setOf("!!", "==", "!=", "<=", ">=", "&&", "||", "<<", ">>")
        private val KNOWN_CONSTANTS = setOf(
            "pi", "tau", "e", "phi", "i", "ans", "c_light", "h_planck", "hbar", "g_grav", "g0",
            "eps0", "mu0", "qe", "kb", "na", "r_gas", "sigma_sb", "me", "mp", "mn"
        )
        private val LAZY_FUNCTIONS = setOf(
            "sderiv", "diff_sym", "simplify", "integrate", "int", "deriv", "ddx", "d2", "d2dx2",
            "solve", "sum", "sigma", "prod", "product"
        )
        val BUILTIN_FUNCTIONS = LAZY_FUNCTIONS + setOf(
            "sin", "cos", "tan", "csc", "sec", "cot",
            "asin", "arcsin", "acos", "arccos", "atan", "arctan", "atan2", "acsc", "asec", "acot",
            "sinh", "cosh", "tanh", "csch", "sech", "coth", "asinh", "acosh", "atanh",
            "sqrt", "cbrt", "nroot", "root", "exp", "ln", "log", "log10", "log2", "logbase",
            "abs", "re", "im", "conj", "arg", "polar",
            "floor", "ceil", "round", "trunc", "frac", "fracpart", "sign", "sgn", "mod",
            "fact", "factorial", "gamma", "lngamma", "ncr", "comb", "npr", "perm",
            "gcd", "lcm", "isprime", "nextprime", "prevprime", "factor", "totient", "eulerphi",
            "modpow", "modinv", "extgcd", "fib", "lucas", "catalan", "tobase", "polyroots",
            "min", "max", "mean", "avg", "median", "stddev", "stdev", "var", "variance",
            "normpdf", "normcdf", "norminv", "erf", "binompmf", "poissonpmf",
            "dot", "cross", "mag", "norm", "bitand", "bitor", "bitxor", "bitnot", "popcnt",
            "deg", "rad", "rand", "randint", "clamp"
        )
    }
}

internal sealed class DoubleAst {
    data class Num(val v: Double) : DoubleAst()
    data class Var(val name: String, val lower: String) : DoubleAst()
    data class Neg(val inner: DoubleAst) : DoubleAst()
    data class Fact(val inner: DoubleAst) : DoubleAst()
    data class Bin(val op: Char, val left: DoubleAst, val right: DoubleAst) : DoubleAst()
    data class Call(val fn: String, val args: List<DoubleAst>) : DoubleAst()
}

class CompiledDoubleExpr internal constructor(private val root: DoubleAst) {
    fun eval(vars: Map<String, Double>, angleUnit: AngleUnit = AngleUnit.RAD): Double =
        evalNode(root, vars, angleUnit)

    private fun evalNode(node: DoubleAst, vars: Map<String, Double>, angleUnit: AngleUnit): Double = when (node) {
        is DoubleAst.Num -> node.v
        is DoubleAst.Var -> vars[node.name] ?: when (node.lower) {
            "pi" -> PI
            "tau" -> 2.0 * PI
            "e" -> E
            "phi" -> (1.0 + sqrt(5.0)) / 2.0
            else -> Double.NaN
        }
        is DoubleAst.Neg -> -evalNode(node.inner, vars, angleUnit)
        is DoubleAst.Fact -> BigMath.gammaDouble(evalNode(node.inner, vars, angleUnit) + 1.0)
        is DoubleAst.Bin -> {
            val l = evalNode(node.left, vars, angleUnit)
            val r = evalNode(node.right, vars, angleUnit)
            when (node.op) {
                '+' -> l + r
                '-' -> l - r
                '*' -> l * r
                '/' -> l / r
                '%' -> l % r
                '^' -> l.pow(r)
                else -> Double.NaN
            }
        }
        is DoubleAst.Call -> {
            val a = node.args.map { evalNode(it, vars, angleUnit) }
            val x = a.getOrElse(0) { Double.NaN }
            val toRad: (Double) -> Double = { v ->
                when (angleUnit) {
                    AngleUnit.RAD -> v
                    AngleUnit.DEG -> v * PI / 180.0
                    AngleUnit.GRAD -> v * PI / 200.0
                }
            }
            val fromRad: (Double) -> Double = { v ->
                when (angleUnit) {
                    AngleUnit.RAD -> v
                    AngleUnit.DEG -> v * 180.0 / PI
                    AngleUnit.GRAD -> v * 200.0 / PI
                }
            }
            when (node.fn) {
                "sin" -> sin(toRad(x))
                "cos" -> cos(toRad(x))
                "tan" -> tan(toRad(x))
                "csc" -> 1.0 / sin(toRad(x))
                "sec" -> 1.0 / cos(toRad(x))
                "cot" -> 1.0 / tan(toRad(x))
                "asin", "arcsin" -> fromRad(asin(x))
                "acos", "arccos" -> fromRad(acos(x))
                "atan", "arctan" -> fromRad(atan(x))
                "atan2" -> fromRad(atan2(x, a.getOrElse(1) { 0.0 }))
                "sinh" -> sinh(x)
                "cosh" -> cosh(x)
                "tanh" -> tanh(x)
                "asinh" -> asinh(x)
                "acosh" -> acosh(x)
                "atanh" -> atanh(x)
                "sqrt" -> sqrt(x)
                "cbrt" -> Math.cbrt(x)
                "exp" -> exp(x)
                "ln" -> ln(x)
                "log", "log10" -> if (a.size == 2) ln(a[1]) / ln(x) else log10(x)
                "log2" -> log2(x)
                "abs" -> abs(x)
                "floor" -> floor(x)
                "ceil" -> ceil(x)
                "round" -> round(x)
                "sign", "sgn" -> sign(x)
                "gamma" -> BigMath.gammaDouble(x)
                "erf" -> StatsEngine.erf(x)
                "normpdf" -> StatsEngine.normalPdf(x, a.getOrElse(1) { 0.0 }, a.getOrElse(2) { 1.0 })
                "normcdf" -> StatsEngine.normalCdf(x, a.getOrElse(1) { 0.0 }, a.getOrElse(2) { 1.0 })
                "min" -> a.minOrNull() ?: Double.NaN
                "max" -> a.maxOrNull() ?: Double.NaN
                else -> Double.NaN
            }
        }
    }
}

private class DoubleAstCompiler(private val tokens: List<ExpressionEngine.Tok>) {
    private var idx = 0
    private fun atEnd() = idx >= tokens.size
    private fun peek() = tokens[idx]
    private fun consume() = tokens[idx++]

    fun parse(): DoubleAst {
        val node = parseAdd()
        if (!atEnd()) throw IllegalArgumentException("Unexpected token: ${peek().raw}")
        return node
    }

    fun parseAdd(): DoubleAst {
        var left = parseMul()
        while (!atEnd() && peek().type == ExpressionEngine.TokType.OP && (peek().raw == "+" || peek().raw == "-")) {
            val op = consume().raw[0]
            left = DoubleAst.Bin(op, left, parseMul())
        }
        return left
    }

    private fun parseMul(): DoubleAst {
        var left = parseUnary()
        while (!atEnd() && peek().type == ExpressionEngine.TokType.OP && (peek().raw == "*" || peek().raw == "/" || peek().raw == "%")) {
            val op = consume().raw[0]
            left = DoubleAst.Bin(op, left, parseUnary())
        }
        return left
    }

    private fun parseUnary(): DoubleAst {
        if (!atEnd() && peek().type == ExpressionEngine.TokType.OP) {
            when (peek().raw) {
                "+" -> { consume(); return parseUnary() }
                "-" -> { consume(); return DoubleAst.Neg(parseUnary()) }
            }
        }
        return parsePow()
    }

    private fun parsePow(): DoubleAst {
        var b = parsePostfix()
        if (!atEnd() && peek().type == ExpressionEngine.TokType.OP && peek().raw == "^") {
            consume()
            b = DoubleAst.Bin('^', b, parseUnary())
        }
        return b
    }

    private fun parsePostfix(): DoubleAst {
        var v = parsePrimary()
        while (!atEnd() && peek().type == ExpressionEngine.TokType.OP && peek().raw == "!") {
            consume()
            v = DoubleAst.Fact(v)
        }
        return v
    }

    private fun parsePrimary(): DoubleAst {
        if (atEnd()) throw IllegalArgumentException("Unexpected end of expression")
        val t = consume()
        return when (t.type) {
            ExpressionEngine.TokType.NUM -> DoubleAst.Num(t.raw.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: ${t.raw}"))
            ExpressionEngine.TokType.LPAREN -> {
                val v = parseAdd()
                if (!atEnd() && peek().type == ExpressionEngine.TokType.RPAREN) consume()
                v
            }
            ExpressionEngine.TokType.IDENT -> {
                val name = t.raw
                if (!atEnd() && peek().type == ExpressionEngine.TokType.LPAREN) {
                    consume()
                    val args = mutableListOf<DoubleAst>()
                    while (!atEnd() && peek().type != ExpressionEngine.TokType.RPAREN) {
                        args.add(parseAdd())
                        if (!atEnd() && peek().type == ExpressionEngine.TokType.COMMA) consume()
                    }
                    if (!atEnd() && peek().type == ExpressionEngine.TokType.RPAREN) consume()
                    DoubleAst.Call(name.lowercase(), args)
                } else {
                    DoubleAst.Var(name, name.lowercase())
                }
            }
            else -> throw IllegalArgumentException("Unexpected token: ${t.raw}")
        }
    }
}
