package com.omnicalc.app.engine

import java.math.BigDecimal

/**
 * Arbitrary-precision complex number re + im*i.
 */
data class ComplexBig(val re: BigDecimal, val im: BigDecimal) {
    val isReal: Boolean get() = im.signum() == 0

    fun isEffectivelyReal(precision: Int): Boolean {
        if (im.signum() == 0) return true
        val tol = BigDecimal.ONE.movePointLeft((precision - 4).coerceAtLeast(8))
        return im.abs() <= tol.multiply(re.abs().max(BigDecimal.ONE))
    }

    fun add(o: ComplexBig, precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 10)
        return ComplexBig(re.add(o.re, ctx), im.add(o.im, ctx))
    }

    fun sub(o: ComplexBig, precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 10)
        return ComplexBig(re.subtract(o.re, ctx), im.subtract(o.im, ctx))
    }

    fun mul(o: ComplexBig, precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 12)
        val r = re.multiply(o.re, ctx).subtract(im.multiply(o.im, ctx), ctx)
        val i = re.multiply(o.im, ctx).add(im.multiply(o.re, ctx), ctx)
        return ComplexBig(r, i)
    }

    fun div(o: ComplexBig, precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 12)
        val denom = o.re.multiply(o.re, ctx).add(o.im.multiply(o.im, ctx), ctx)
        if (denom.signum() == 0) throw CalculationException("Division by zero (complex)")
        val r = re.multiply(o.re, ctx).add(im.multiply(o.im, ctx), ctx).divide(denom, ctx)
        val i = im.multiply(o.re, ctx).subtract(re.multiply(o.im, ctx), ctx).divide(denom, ctx)
        return ComplexBig(r, i)
    }

    fun negate(): ComplexBig = ComplexBig(re.negate(), im.negate())
    fun conj(): ComplexBig = ComplexBig(re, im.negate())

    fun abs(precision: Int): BigDecimal {
        val ctx = BigMath.mc(precision + 12)
        return BigMath.sqrt(re.multiply(re, ctx).add(im.multiply(im, ctx), ctx), precision + 8)
    }

    fun arg(unit: AngleUnit, precision: Int): BigDecimal = BigMath.atan2(im, re, unit, precision)

    fun exp(precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 12)
        val er = BigMath.exp(re, precision + 8)
        return ComplexBig(
            er.multiply(BigMath.cos(im, AngleUnit.RAD, precision + 8), ctx),
            er.multiply(BigMath.sin(im, AngleUnit.RAD, precision + 8), ctx)
        )
    }

    fun ln(precision: Int): ComplexBig {
        val r = abs(precision + 8)
        if (r.signum() == 0) throw CalculationException("ln(0) is undefined")
        val theta = BigMath.atan2(im, re, AngleUnit.RAD, precision + 8)
        return ComplexBig(BigMath.ln(r, precision + 8), theta)
    }

    fun sqrt(precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 12)
        val r = abs(precision + 8)
        if (r.signum() == 0) return ZERO
        val a = BigMath.sqrt(r.add(re, ctx).multiply(BigMath.HALF, ctx).max(BigDecimal.ZERO), precision + 8)
        val bMag = BigMath.sqrt(r.subtract(re, ctx).multiply(BigMath.HALF, ctx).max(BigDecimal.ZERO), precision + 8)
        val b = if (im.signum() < 0) bMag.negate() else bMag
        return ComplexBig(a, b)
    }

    fun pow(exponent: ComplexBig, precision: Int): ComplexBig {
        if (exponent.re.signum() == 0 && exponent.im.signum() == 0) return ONE
        if (re.signum() == 0 && im.signum() == 0) {
            if (exponent.re.signum() < 0) throw CalculationException("0 raised to negative power")
            return ZERO
        }
        // Integer exponent fast path
        if (exponent.im.signum() == 0) {
            val stripped = exponent.re.stripTrailingZeros()
            if (stripped.scale() <= 0) {
                val n = try { stripped.intValueExact() } catch (_: ArithmeticException) { null }
                if (n != null && kotlin.math.abs(n) < 10_000) {
                    return intPow(n, precision)
                }
            }
        }
        return exponent.mul(this.ln(precision + 12), precision + 12).exp(precision + 8)
    }

    private fun intPow(n: Int, precision: Int): ComplexBig {
        if (n == 0) return ONE
        var e = n
        var b = this
        if (e < 0) {
            e = -e
            b = ONE.div(b, precision + 12)
        }
        var res = ONE
        while (e > 0) {
            if ((e and 1) == 1) res = res.mul(b, precision + 12)
            e = e ushr 1
            if (e > 0) b = b.mul(b, precision + 12)
        }
        return res
    }

    fun sin(precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 12)
        return ComplexBig(
            BigMath.sin(re, AngleUnit.RAD, precision + 8).multiply(BigMath.cosh(im, precision + 8), ctx),
            BigMath.cos(re, AngleUnit.RAD, precision + 8).multiply(BigMath.sinh(im, precision + 8), ctx)
        )
    }

    fun cos(precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 12)
        return ComplexBig(
            BigMath.cos(re, AngleUnit.RAD, precision + 8).multiply(BigMath.cosh(im, precision + 8), ctx),
            BigMath.sin(re, AngleUnit.RAD, precision + 8).multiply(BigMath.sinh(im, precision + 8), ctx).negate()
        )
    }

    fun tan(precision: Int): ComplexBig = sin(precision + 8).div(cos(precision + 8), precision + 8)

    fun sinh(precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 12)
        return ComplexBig(
            BigMath.sinh(re, precision + 8).multiply(BigMath.cos(im, AngleUnit.RAD, precision + 8), ctx),
            BigMath.cosh(re, precision + 8).multiply(BigMath.sin(im, AngleUnit.RAD, precision + 8), ctx)
        )
    }

    fun cosh(precision: Int): ComplexBig {
        val ctx = BigMath.mc(precision + 12)
        return ComplexBig(
            BigMath.cosh(re, precision + 8).multiply(BigMath.cos(im, AngleUnit.RAD, precision + 8), ctx),
            BigMath.sinh(re, precision + 8).multiply(BigMath.sin(im, AngleUnit.RAD, precision + 8), ctx)
        )
    }

    fun tanh(precision: Int): ComplexBig = sinh(precision + 8).div(cosh(precision + 8), precision + 8)

    fun asin(precision: Int): ComplexBig {
        // -i * ln(i*z + sqrt(1 - z^2))
        val iz = I.mul(this, precision + 10)
        val root = ONE.sub(this.mul(this, precision + 10), precision + 10).sqrt(precision + 10)
        return I.negate().mul(iz.add(root, precision + 10).ln(precision + 10), precision + 8)
    }

    fun acos(precision: Int): ComplexBig {
        val halfPi = ComplexBig(BigMath.pi(precision + 10).multiply(BigMath.HALF), BigDecimal.ZERO)
        return halfPi.sub(asin(precision + 8), precision + 8)
    }

    fun atan(precision: Int): ComplexBig {
        // (i/2) * ln((i + z) / (i - z))
        val num = I.add(this, precision + 10)
        val den = I.sub(this, precision + 10)
        val halfI = ComplexBig(BigDecimal.ZERO, BigMath.HALF)
        return halfI.mul(num.div(den, precision + 10).ln(precision + 10), precision + 8)
    }

    companion object {
        val ZERO = ComplexBig(BigDecimal.ZERO, BigDecimal.ZERO)
        val ONE = ComplexBig(BigDecimal.ONE, BigDecimal.ZERO)
        val I = ComplexBig(BigDecimal.ZERO, BigDecimal.ONE)
        fun ofReal(r: BigDecimal) = ComplexBig(r, BigDecimal.ZERO)
    }
}
