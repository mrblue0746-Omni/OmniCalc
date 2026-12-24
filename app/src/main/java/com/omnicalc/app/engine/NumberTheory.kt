package com.omnicalc.app.engine

import java.math.BigInteger
import java.security.SecureRandom

object NumberTheory {
    private val ZERO = BigInteger.ZERO
    private val ONE = BigInteger.ONE
    private val TWO = BigInteger.valueOf(2)
    private val THREE = BigInteger.valueOf(3)
    private val random = SecureRandom()
    private const val BASE62 = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"

    fun isPrime(n: BigInteger): Boolean {
        if (n < TWO) return false
        val smallPrimes = intArrayOf(2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47)
        for (p in smallPrimes) {
            val pb = BigInteger.valueOf(p.toLong())
            if (n == pb) return true
            if (n.mod(pb) == ZERO) return false
        }
        return n.isProbablePrime(64)
    }

    fun nextPrime(n: BigInteger): BigInteger {
        if (n < TWO) return TWO
        return n.nextProbablePrime()
    }

    fun prevPrime(n: BigInteger): BigInteger? {
        if (n <= TWO) return null
        if (n == THREE) return TWO
        var cand = if (n.testBit(0)) n.subtract(TWO) else n.subtract(ONE)
        while (cand >= TWO) {
            if (isPrime(cand)) return cand
            cand = cand.subtract(TWO)
        }
        return null
    }

    /**
     * Prime factorization returning sorted map of (prime -> exponent).
     * Uses fast trial division plus Pollard's rho for huge composite numbers.
     */
    fun factorize(input: BigInteger): Map<BigInteger, Int> {
        val n = input.abs()
        if (n < TWO) return emptyMap()
        val factors = sortedMapOf<BigInteger, Int>()
        var remaining = n

        // Remove factors of 2
        while (!remaining.testBit(0)) {
            factors[TWO] = (factors[TWO] ?: 0) + 1
            remaining = remaining.shiftRight(1)
        }
        // Small odd trial division up to 10000
        var d = 3L
        while (d * d <= 100_000_000L && BigInteger.valueOf(d).multiply(BigInteger.valueOf(d)) <= remaining && d <= 20_000L) {
            val db = BigInteger.valueOf(d)
            while (remaining.mod(db) == ZERO) {
                factors[db] = (factors[db] ?: 0) + 1
                remaining = remaining.divide(db)
            }
            d += 2
        }

        if (remaining > ONE) {
            val stack = ArrayDeque<BigInteger>()
            stack.add(remaining)
            var guard = 0
            while (stack.isNotEmpty() && guard < 200) {
                guard++
                val cur = stack.removeLast()
                if (cur == ONE) continue
                if (isPrime(cur)) {
                    factors[cur] = (factors[cur] ?: 0) + 1
                } else {
                    val div = pollardRho(cur)
                    if (div == cur || div == ONE) {
                        factors[cur] = (factors[cur] ?: 0) + 1 // fallback
                    } else {
                        stack.add(div)
                        stack.add(cur.divide(div))
                    }
                }
            }
        }
        return factors
    }

    fun formatFactorization(n: BigInteger): String {
        if (n.signum() == 0) return "0"
        if (n.abs() == ONE) return n.toString()
        val prefix = if (n.signum() < 0) "−1 × " else ""
        val map = factorize(n)
        return prefix + map.entries.joinToString(" × ") { (p, e) ->
            if (e == 1) p.toString() else "$p^$e"
        }
    }

    private fun pollardRho(n: BigInteger): BigInteger {
        if (!n.testBit(0)) return TWO
        for (attempt in 0 until 20) {
            val c = BigInteger(n.bitLength(), random).mod(n.subtract(ONE)).add(ONE)
            var x = BigInteger(n.bitLength(), random).mod(n.subtract(TWO)).add(TWO)
            var y = x
            var d = ONE
            var steps = 0
            while (d == ONE && steps < 150_000) {
                x = x.multiply(x).add(c).mod(n)
                y = y.multiply(y).add(c).mod(n)
                y = y.multiply(y).add(c).mod(n)
                d = x.subtract(y).abs().gcd(n)
                steps++
            }
            if (d != n && d != ONE) return d
        }
        return n
    }

    fun totient(n: BigInteger): BigInteger {
        if (n <= ZERO) throw CalculationException("Euler's totient requires a positive integer")
        if (n == ONE) return ONE
        var result = n
        for (p in factorize(n).keys) {
            result = result.divide(p).multiply(p.subtract(ONE))
        }
        return result
    }

    data class ExtGcdResult(val gcd: BigInteger, val x: BigInteger, val y: BigInteger)

    fun extendedGcd(a: BigInteger, b: BigInteger): ExtGcdResult {
        var oldR = a
        var r = b
        var oldS = ONE
        var s = ZERO
        var oldT = ZERO
        var t = ONE
        while (r.signum() != 0) {
            val q = oldR.divide(r)
            val tmpR = oldR.subtract(q.multiply(r))
            oldR = r
            r = tmpR
            val tmpS = oldS.subtract(q.multiply(s))
            oldS = s
            s = tmpS
            val tmpT = oldT.subtract(q.multiply(t))
            oldT = t
            t = tmpT
        }
        return if (oldR.signum() < 0) {
            ExtGcdResult(oldR.negate(), oldS.negate(), oldT.negate())
        } else {
            ExtGcdResult(oldR, oldS, oldT)
        }
    }

    fun modPow(base: BigInteger, exp: BigInteger, mod: BigInteger): BigInteger {
        if (mod <= ZERO) throw CalculationException("Modulus must be positive")
        return base.modPow(exp, mod)
    }

    fun modInverse(a: BigInteger, mod: BigInteger): BigInteger {
        if (mod <= ONE) throw CalculationException("Modulus must be > 1")
        return try {
            a.modInverse(mod)
        } catch (_: ArithmeticException) {
            throw CalculationException("No modular inverse exists (gcd($a, $mod) ≠ 1)")
        }
    }

    /**
     * Chinese Remainder Theorem: solves x ≡ r_i (mod m_i).
     */
    fun chineseRemainder(remainders: List<BigInteger>, moduli: List<BigInteger>): Pair<BigInteger, BigInteger> {
        if (remainders.isEmpty() || remainders.size != moduli.size) {
            throw CalculationException("Provide equal non-empty lists of remainders and moduli")
        }
        var x = remainders[0].mod(moduli[0])
        var m = moduli[0]
        for (i in 1 until remainders.size) {
            val r2 = remainders[i]
            val m2 = moduli[i]
            val eg = extendedGcd(m, m2)
            val diff = r2.subtract(x)
            if (diff.mod(eg.gcd) != ZERO) {
                throw CalculationException("No solution exists for this system of congruences")
            }
            val lcm = m.divide(eg.gcd).multiply(m2)
            val k = diff.divide(eg.gcd).multiply(eg.x).mod(m2.divide(eg.gcd))
            x = x.add(m.multiply(k)).mod(lcm)
            m = lcm
        }
        return x to m
    }

    fun lucas(n: Int): BigInteger {
        if (kotlin.math.abs(n) > 100_000) throw CalculationException("Lucas index limit is ±100,000")
        if (n == 0) return TWO
        if (n == 1) return ONE
        val k = kotlin.math.abs(n)
        // L(n) = F(n-1) + F(n+1)
        val lk = BigMath.fibonacci(k - 1).add(BigMath.fibonacci(k + 1))
        return if (n < 0 && k % 2 == 1) lk.negate() else lk
    }

    fun catalan(n: Int): BigInteger {
        if (n < 0) throw CalculationException("Catalan number index must be non-negative")
        if (n > 5000) throw CalculationException("Catalan index limit is 5,000")
        val nb = BigInteger.valueOf(n.toLong())
        return BigMath.nCr(nb.multiply(TWO), nb).divide(nb.add(ONE))
    }

    fun divisorCount(n: BigInteger): BigInteger {
        val absN = n.abs()
        if (absN == ZERO) throw CalculationException("0 has infinitely many divisors")
        var count = ONE
        for (exp in factorize(absN).values) {
            count = count.multiply(BigInteger.valueOf((exp + 1).toLong()))
        }
        return count
    }

    fun divisorSum(n: BigInteger): BigInteger {
        val absN = n.abs()
        if (absN == ZERO) throw CalculationException("0 has undefined divisor sum")
        var sum = ONE
        for ((p, exp) in factorize(absN)) {
            val term = p.pow(exp + 1).subtract(ONE).divide(p.subtract(ONE))
            sum = sum.multiply(term)
        }
        return sum
    }

    fun toBase(n: BigInteger, base: Int): String {
        if (base < 2 || base > 62) throw CalculationException("Base must be between 2 and 62")
        if (n.signum() == 0) return "0"
        val neg = n.signum() < 0
        var v = n.abs()
        val b = BigInteger.valueOf(base.toLong())
        val sb = StringBuilder()
        while (v.signum() > 0) {
            val (q, r) = v.divideAndRemainder(b)
            sb.append(BASE62[r.toInt()])
            v = q
        }
        if (neg) sb.append('-')
        return sb.reverse().toString()
    }

    fun fromBase(str: String, base: Int): BigInteger {
        if (base < 2 || base > 62) throw CalculationException("Base must be between 2 and 62")
        val clean = str.trim().replace("_", "").replace(" ", "")
        if (clean.isEmpty()) throw CalculationException("Empty number string")
        val neg = clean.startsWith("-")
        val digits = if (neg || clean.startsWith("+")) clean.substring(1) else clean
        if (digits.isEmpty()) throw CalculationException("No digits provided")
        val b = BigInteger.valueOf(base.toLong())
        var result = ZERO
        for (ch in digits) {
            val idx = if (base <= 36) {
                BASE62.indexOf(ch.uppercaseChar())
            } else {
                BASE62.indexOf(ch)
            }
            if (idx < 0 || idx >= base) {
                throw CalculationException("Invalid digit '$ch' for base $base")
            }
            result = result.multiply(b).add(BigInteger.valueOf(idx.toLong()))
        }
        return if (neg) result.negate() else result
    }
}
