package com.omnicalc.app.engine

import java.math.BigDecimal

/**
 * Symbolic AST + exact differentiation & algebraic simplification engine.
 */
sealed class SymExpr {
    data class Num(val v: BigDecimal) : SymExpr()
    data class Var(val name: String) : SymExpr()
    data class Neg(val e: SymExpr) : SymExpr()
    data class Add(val a: SymExpr, val b: SymExpr) : SymExpr()
    data class Sub(val a: SymExpr, val b: SymExpr) : SymExpr()
    data class Mul(val a: SymExpr, val b: SymExpr) : SymExpr()
    data class Div(val a: SymExpr, val b: SymExpr) : SymExpr()
    data class Pow(val base: SymExpr, val exp: SymExpr) : SymExpr()
    data class Call(val fn: String, val arg: SymExpr) : SymExpr()
}

object SymbolicEngine {
    private val zero = SymExpr.Num(BigDecimal.ZERO)
    private val one = SymExpr.Num(BigDecimal.ONE)
    private val two = SymExpr.Num(BigDecimal.valueOf(2))

    fun differentiate(expression: String, variable: String = "x"): String {
        val parsed = parseToSym(expression)
        val raw = diff(parsed, variable)
        val simp = simplifyDeep(raw)
        return format(simp)
    }

    fun simplifyExpression(expression: String): String {
        return format(simplifyDeep(parseToSym(expression)))
    }

    private fun dependsOn(e: SymExpr, v: String): Boolean = when (e) {
        is SymExpr.Num -> false
        is SymExpr.Var -> e.name == v
        is SymExpr.Neg -> dependsOn(e.e, v)
        is SymExpr.Add -> dependsOn(e.a, v) || dependsOn(e.b, v)
        is SymExpr.Sub -> dependsOn(e.a, v) || dependsOn(e.b, v)
        is SymExpr.Mul -> dependsOn(e.a, v) || dependsOn(e.b, v)
        is SymExpr.Div -> dependsOn(e.a, v) || dependsOn(e.b, v)
        is SymExpr.Pow -> dependsOn(e.base, v) || dependsOn(e.exp, v)
        is SymExpr.Call -> dependsOn(e.arg, v)
    }

    private fun diff(e: SymExpr, v: String): SymExpr = when (e) {
        is SymExpr.Num -> zero
        is SymExpr.Var -> if (e.name == v) one else zero
        is SymExpr.Neg -> SymExpr.Neg(diff(e.e, v))
        is SymExpr.Add -> SymExpr.Add(diff(e.a, v), diff(e.b, v))
        is SymExpr.Sub -> SymExpr.Sub(diff(e.a, v), diff(e.b, v))
        is SymExpr.Mul -> SymExpr.Add(
            SymExpr.Mul(diff(e.a, v), e.b),
            SymExpr.Mul(e.a, diff(e.b, v))
        )
        is SymExpr.Div -> SymExpr.Div(
            SymExpr.Sub(
                SymExpr.Mul(diff(e.a, v), e.b),
                SymExpr.Mul(e.a, diff(e.b, v))
            ),
            SymExpr.Pow(e.b, two)
        )
        is SymExpr.Pow -> {
            val baseDep = dependsOn(e.base, v)
            val expDep = dependsOn(e.exp, v)
            when {
                !baseDep && !expDep -> zero
                baseDep && !expDep -> SymExpr.Mul(
                    SymExpr.Mul(e.exp, SymExpr.Pow(e.base, SymExpr.Sub(e.exp, one))),
                    diff(e.base, v)
                )
                !baseDep && expDep -> SymExpr.Mul(
                    SymExpr.Mul(e, SymExpr.Call("ln", e.base)),
                    diff(e.exp, v)
                )
                else -> SymExpr.Mul(
                    e,
                    SymExpr.Add(
                        SymExpr.Mul(diff(e.exp, v), SymExpr.Call("ln", e.base)),
                        SymExpr.Mul(e.exp, SymExpr.Div(diff(e.base, v), e.base))
                    )
                )
            }
        }
        is SymExpr.Call -> {
            val u = e.arg
            val du = diff(u, v)
            val outer: SymExpr = when (e.fn.lowercase()) {
                "sin" -> SymExpr.Call("cos", u)
                "cos" -> SymExpr.Neg(SymExpr.Call("sin", u))
                "tan" -> SymExpr.Div(one, SymExpr.Pow(SymExpr.Call("cos", u), two))
                "sec" -> SymExpr.Mul(SymExpr.Call("sec", u), SymExpr.Call("tan", u))
                "csc" -> SymExpr.Neg(SymExpr.Mul(SymExpr.Call("csc", u), SymExpr.Call("cot", u)))
                "cot" -> SymExpr.Neg(SymExpr.Pow(SymExpr.Call("csc", u), two))
                "exp" -> SymExpr.Call("exp", u)
                "ln" -> SymExpr.Div(one, u)
                "log", "log10" -> SymExpr.Div(one, SymExpr.Mul(u, SymExpr.Call("ln", SymExpr.Num(BigDecimal.TEN))))
                "log2" -> SymExpr.Div(one, SymExpr.Mul(u, SymExpr.Call("ln", two)))
                "sqrt" -> SymExpr.Div(one, SymExpr.Mul(two, SymExpr.Call("sqrt", u)))
                "sinh" -> SymExpr.Call("cosh", u)
                "cosh" -> SymExpr.Call("sinh", u)
                "tanh" -> SymExpr.Div(one, SymExpr.Pow(SymExpr.Call("cosh", u), two))
                "asin" -> SymExpr.Div(one, SymExpr.Call("sqrt", SymExpr.Sub(one, SymExpr.Pow(u, two))))
                "acos" -> SymExpr.Neg(SymExpr.Div(one, SymExpr.Call("sqrt", SymExpr.Sub(one, SymExpr.Pow(u, two)))))
                "atan" -> SymExpr.Div(one, SymExpr.Add(one, SymExpr.Pow(u, two)))
                "asinh" -> SymExpr.Div(one, SymExpr.Call("sqrt", SymExpr.Add(SymExpr.Pow(u, two), one)))
                "acosh" -> SymExpr.Div(one, SymExpr.Call("sqrt", SymExpr.Sub(SymExpr.Pow(u, two), one)))
                "atanh" -> SymExpr.Div(one, SymExpr.Sub(one, SymExpr.Pow(u, two)))
                "abs" -> SymExpr.Div(u, SymExpr.Call("abs", u))
                else -> throw CalculationException("Symbolic derivative not supported for '${e.fn}'")
            }
            SymExpr.Mul(outer, du)
        }
    }

    private fun simplifyDeep(e: SymExpr): SymExpr {
        var cur = e
        repeat(6) {
            val next = simplify(cur)
            if (next == cur) return next
            cur = next
        }
        return cur
    }

    private fun isZero(e: SymExpr) = e is SymExpr.Num && e.v.signum() == 0
    private fun isOne(e: SymExpr) = e is SymExpr.Num && e.v.compareTo(BigDecimal.ONE) == 0

    private fun simplify(e: SymExpr): SymExpr = when (e) {
        is SymExpr.Num -> SymExpr.Num(BigMath.stripTrailingZerosClean(e.v))
        is SymExpr.Var -> e
        is SymExpr.Neg -> {
            val s = simplify(e.e)
            when {
                isZero(s) -> zero
                s is SymExpr.Num -> SymExpr.Num(BigMath.stripTrailingZerosClean(s.v.negate()))
                s is SymExpr.Neg -> s.e
                else -> SymExpr.Neg(s)
            }
        }
        is SymExpr.Add -> {
            val a = simplify(e.a)
            val b = simplify(e.b)
            when {
                isZero(a) -> b
                isZero(b) -> a
                a is SymExpr.Num && b is SymExpr.Num -> SymExpr.Num(BigMath.stripTrailingZerosClean(a.v.add(b.v)))
                b is SymExpr.Neg -> SymExpr.Sub(a, b.e)
                a == b -> SymExpr.Mul(two, a)
                else -> SymExpr.Add(a, b)
            }
        }
        is SymExpr.Sub -> {
            val a = simplify(e.a)
            val b = simplify(e.b)
            when {
                isZero(b) -> a
                isZero(a) -> simplify(SymExpr.Neg(b))
                a is SymExpr.Num && b is SymExpr.Num -> SymExpr.Num(BigMath.stripTrailingZerosClean(a.v.subtract(b.v)))
                a == b -> zero
                b is SymExpr.Neg -> SymExpr.Add(a, b.e)
                else -> SymExpr.Sub(a, b)
            }
        }
        is SymExpr.Mul -> {
            val a = simplify(e.a)
            val b = simplify(e.b)
            when {
                isZero(a) || isZero(b) -> zero
                isOne(a) -> b
                isOne(b) -> a
                a is SymExpr.Num && a.v.compareTo(BigDecimal.ONE.negate()) == 0 -> SymExpr.Neg(b)
                b is SymExpr.Num && b.v.compareTo(BigDecimal.ONE.negate()) == 0 -> SymExpr.Neg(a)
                a is SymExpr.Num && b is SymExpr.Num -> SymExpr.Num(BigMath.stripTrailingZerosClean(a.v.multiply(b.v)))
                a is SymExpr.Num && b is SymExpr.Mul && b.a is SymExpr.Num ->
                    SymExpr.Mul(SymExpr.Num(BigMath.stripTrailingZerosClean(a.v.multiply(b.a.v))), b.b)
                b is SymExpr.Num && a !is SymExpr.Num -> SymExpr.Mul(b, a)
                a is SymExpr.Neg && b is SymExpr.Neg -> SymExpr.Mul(a.e, b.e)
                a is SymExpr.Neg -> SymExpr.Neg(SymExpr.Mul(a.e, b))
                b is SymExpr.Neg -> SymExpr.Neg(SymExpr.Mul(a, b.e))
                else -> SymExpr.Mul(a, b)
            }
        }
        is SymExpr.Div -> {
            val a = simplify(e.a)
            val b = simplify(e.b)
            when {
                isZero(a) -> zero
                isOne(b) -> a
                a == b -> one
                else -> SymExpr.Div(a, b)
            }
        }
        is SymExpr.Pow -> {
            val b = simplify(e.base)
            val p = simplify(e.exp)
            when {
                isZero(p) -> one
                isOne(p) -> b
                isZero(b) -> zero
                isOne(b) -> one
                b is SymExpr.Num && p is SymExpr.Num -> {
                    val pi = try { p.v.intValueExact() } catch (_: Exception) { null }
                    if (pi != null && pi in 0..10) {
                        SymExpr.Num(BigMath.stripTrailingZerosClean(b.v.pow(pi)))
                    } else SymExpr.Pow(b, p)
                }
                else -> SymExpr.Pow(b, p)
            }
        }
        is SymExpr.Call -> SymExpr.Call(e.fn, simplify(e.arg))
    }

    private fun precedence(e: SymExpr): Int = when (e) {
        is SymExpr.Add, is SymExpr.Sub -> 1
        is SymExpr.Mul, is SymExpr.Div -> 2
        is SymExpr.Neg -> 3
        is SymExpr.Pow -> 4
        is SymExpr.Num, is SymExpr.Var, is SymExpr.Call -> 5
    }

    fun format(e: SymExpr): String = when (e) {
        is SymExpr.Num -> e.v.toPlainString()
        is SymExpr.Var -> e.name
        is SymExpr.Neg -> {
            val inner = format(e.e)
            if (precedence(e.e) < 3) "-($inner)" else "-$inner"
        }
        is SymExpr.Add -> "${format(e.a)} + ${format(e.b)}"
        is SymExpr.Sub -> {
            val rs = format(e.b)
            "${format(e.a)} - ${if (precedence(e.b) <= 1) "($rs)" else rs}"
        }
        is SymExpr.Mul -> {
            val ls = if (precedence(e.a) < 2) "(${format(e.a)})" else format(e.a)
            val rs = if (precedence(e.b) < 2) "(${format(e.b)})" else format(e.b)
            "$ls*$rs"
        }
        is SymExpr.Div -> {
            val ls = if (precedence(e.a) < 2) "(${format(e.a)})" else format(e.a)
            val rs = if (precedence(e.b) <= 2) "(${format(e.b)})" else format(e.b)
            "$ls/$rs"
        }
        is SymExpr.Pow -> {
            val ls = if (precedence(e.base) <= 4) "(${format(e.base)})" else format(e.base)
            val rs = if (precedence(e.exp) < 4) "(${format(e.exp)})" else format(e.exp)
            "$ls^$rs"
        }
        is SymExpr.Call -> "${e.fn}(${format(e.arg)})"
    }

    private fun parseToSym(input: String): SymExpr {
        val norm = input
            .replace("×", "*").replace("÷", "/").replace("−", "-")
            .replace("²", "^2").replace("³", "^3")
            .replace("π", "pi").replace("√(", "sqrt(")
        val tokens = tokenize(norm)
        val parser = SymParser(tokens)
        val res = parser.parseAdd()
        if (!parser.atEnd()) throw CalculationException("Unexpected token '${parser.peek()}' in symbolic expression")
        return res
    }

    private fun tokenize(s: String): List<String> {
        val raw = mutableListOf<String>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                    raw.add(s.substring(start, i))
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_')) i++
                    raw.add(s.substring(start, i))
                }
                c in "+-*/^()," -> {
                    raw.add(c.toString())
                    i++
                }
                else -> throw CalculationException("Unsupported character '$c' in symbolic expression")
            }
        }
        // Insert implicit multiplications like 2x, 3(x+1), x(y)
        val out = mutableListOf<String>()
        for (idx in raw.indices) {
            val t = raw[idx]
            if (idx > 0) {
                val prev = raw[idx - 1]
                val prevIsVal = prev[0].isDigit() || prev == ")" || (prev[0].isLetter() && prev != "(")
                val curStartsVal = t == "(" || t[0].isLetter() || t[0].isDigit()
                val prevIsFnName = prev[0].isLetter() && prev in KNOWN_FNS
                if (prevIsVal && curStartsVal && !(prevIsFnName && t == "(") && !(prev[0].isLetter() && t[0].isDigit())) {
                    if (t[0].isLetter() || t == "(") out.add("*")
                }
            }
            out.add(t)
        }
        return out
    }

    private val KNOWN_FNS = setOf(
        "sin", "cos", "tan", "sec", "csc", "cot",
        "exp", "ln", "log", "log10", "log2", "sqrt",
        "sinh", "cosh", "tanh", "asin", "acos", "atan",
        "asinh", "acosh", "atanh", "abs"
    )

    private class SymParser(private val tokens: List<String>) {
        var pos = 0
        fun atEnd() = pos >= tokens.size
        fun peek() = tokens.getOrNull(pos) ?: ""
        fun next() = tokens[pos++]

        fun parseAdd(): SymExpr {
            var left = parseMul()
            while (!atEnd() && (peek() == "+" || peek() == "-")) {
                val op = next()
                val right = parseMul()
                left = if (op == "+") SymExpr.Add(left, right) else SymExpr.Sub(left, right)
            }
            return left
        }

        private fun parseMul(): SymExpr {
            var left = parseUnary()
            while (!atEnd() && (peek() == "*" || peek() == "/")) {
                val op = next()
                val right = parseUnary()
                left = if (op == "*") SymExpr.Mul(left, right) else SymExpr.Div(left, right)
            }
            return left
        }

        private fun parseUnary(): SymExpr {
            if (!atEnd() && peek() == "+") { next(); return parseUnary() }
            if (!atEnd() && peek() == "-") { next(); return SymExpr.Neg(parseUnary()) }
            return parsePow()
        }

        private fun parsePow(): SymExpr {
            val base = parsePrimary()
            if (!atEnd() && peek() == "^") {
                next()
                val exp = parseUnary()
                return SymExpr.Pow(base, exp)
            }
            return base
        }

        private fun parsePrimary(): SymExpr {
            if (atEnd()) throw CalculationException("Unexpected end of expression")
            val t = next()
            return when {
                t == "(" -> {
                    val inner = parseAdd()
                    if (peek() != ")") throw CalculationException("Missing closing parenthesis ')'")
                    next()
                    inner
                }
                t[0].isDigit() || t[0] == '.' -> SymExpr.Num(BigDecimal(t))
                t[0].isLetter() || t[0] == '_' -> {
                    if (peek() == "(") {
                        next()
                        val arg = parseAdd()
                        if (peek() != ")") throw CalculationException("Missing ')' after $t(...)")
                        next()
                        SymExpr.Call(t, arg)
                    } else {
                        SymExpr.Var(t)
                    }
                }
                else -> throw CalculationException("Unexpected token '$t'")
            }
        }
    }
}
