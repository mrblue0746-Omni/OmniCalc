# OmniCalc — Zero-Limit Modern Android Calculator

A flagship, Material 3 Jetpack Compose Android calculator engineered for **arbitrary precision**, **symbolic & numeric calculus**, **interactive graphing**, **unlimited-bit programmer math**, **linear algebra**, **statistics & regression**, **number theory**, **unit conversion**, **finance**, and a **free-form math REPL**.

## Highlights

- **Arbitrary Precision Engine (`BigMath.kt`)**
  - Configurable internal precision from **10 to 5,000 digits** (default 50 digits).
  - Exact `BigInteger` arithmetic for huge integers (`2^1000`, `1000!`, `fib(500)`).
  - Machin-like Stormer `pi`, `e`, `ln2`, `ln10`, `phi`, `tau` computed dynamically and cached.
  - Arbitrary-precision `sin/cos/tan/csc/sec/cot`, inverse trig, hyperbolic, inverse hyperbolic, `exp`, `ln`, `log10`, `log2`, `log(base, x)`, `sqrt`, `cbrt`, `nroot`, `x^y`, exact factorial (`n!`, `n!!`), `gamma`, `nCr`, `nPr`.
- **Exact Fractions & Complex Numbers**
  - Reduced rational `Fraction` arithmetic + continued-fraction approximation (`1/3 + 1/6 = 1/2`).
  - Full arbitrary-precision `ComplexBig` support (`i^2 = -1`, `sqrt(-16) = 4i`, `e^(i*pi) + 1 = 0`, `re`, `im`, `conj`, `arg`, `polar`).
- **9 Powerhouse Modes**
  1. **Scientific Calculator**: Expandable `2nd`/`hyp` drawer, live preview, `DEG`/`RAD`/`GRAD`, `FRAC`/`SCI`/`ENG`/`FIX`/`DEC`, Western & Indian (`12,34,567`) digit grouping, undo/redo, memory registers, full result inspector (digit count, trailing zeros, primality check).
  2. **Graphing Calculator**: Multi-equation Cartesian (`y=f(x)`), Polar (`r=f(θ)`), and Parametric (`x(t), y(t)`) plots on Compose `Canvas`, pinch-to-zoom/pan, trace cursor, automatic root highlight dots, and live parameter sliders.
  3. **Programmer Mode**: Selectable **8 / 16 / 32 / 64 / 128 / 256 / ∞-bit** widths, Signed/Unsigned toggle, simultaneous `HEX`/`DEC`/`OCT`/`BIN` readouts, interactive clickable bit grid, `AND`, `OR`, `XOR`, `NAND`, `NOR`, `NOT`, `<<`, `>>`, `ROL`, `ROR`, `BSWAP`, `POPCNT`, `CLZ`, `CTZ`.
  4. **Matrix & Vector Lab**: Arbitrary `M × N` matrices (no 3×3 cap!), `det`, `A⁻¹`, `RREF`, `Rank`, `Trace`, `Aᵀ`, `A^k`, `Solve Ax = b`, 2×2 eigenvalues, plus N-D vectors (`dot`, `cross`, magnitude, angle).
  5. **Statistics & Probability**: Unlimited descriptive stats (mean/geo/harm, median, mode, Q1/Q3/IQR, sample/pop std dev & variance, skewness, kurtosis), Linear/Quadratic/Exponential/Logarithmic regression with `R²` and live scatter+trendline plot, Normal (PDF/CDF/inverse), Binomial, and Poisson distributions.
  6. **Unit Converter & Constants**: 14 categories converting all units simultaneously at high precision + 28 searchable mathematical & physical constants (tap to insert into Calculator).
  7. **Finance & Date/Time**: Compound interest / SIP with breakdown bar, Loan/Mortgage amortization schedule, Tip & bill split, Percent change & CAGR, Date difference (with business days), Unix Epoch converter.
  8. **Number Theory**: BigInteger Miller-Rabin primality test, Pollard's rho prime factorization, next/prev primes, Euler's totient, divisor count, Extended GCD (Bézout), modular exponentiation & inverse, Chinese Remainder Theorem, Fibonacci, Lucas, Catalan, and universal **Base 2–62** converter.
  9. **REPL Console & Symbolic CAS**: Multi-statement input (`a=3; b=4; sqrt(a^2+b^2)`), user-defined functions (`f(x)=x^2+1`), symbolic differentiation (`sderiv(x^3+sin(2*x), x)`), numeric calculus (`integrate`, `deriv`, `d2`, `sum`, `prod`), root solver (`solve`), and Durand-Kerner complex polynomial root finder (`polyroots`).

## Architecture

- `app/src/main/java/com/omnicalc/app/engine/` — 100% pure Kotlin math engines (zero Android imports; unit-testable on JVM).
- `app/src/main/java/com/omnicalc/app/data/` — State models and local JSON persistence (`StorageManager`).
- `app/src/main/java/com/omnicalc/app/ui/` — Material 3 Jetpack Compose UI (`Obsidian`, `AMOLED`, `Midnight Indigo`, `Dynamic Material You`, and `Paper Light` themes).

## Build & Test

Requires JDK 17+ and Android SDK 35.

```bash
gradle testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
