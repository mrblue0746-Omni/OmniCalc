# OmniCalc

[![Android CI](https://github.com/mrblue0746-Omni/OmniCalc/actions/workflows/android.yml/badge.svg)](https://github.com/mrblue0746-Omni/OmniCalc/actions/workflows/android.yml)
[![Website](https://img.shields.io/badge/Website-GitHub%20Pages-38bdf8.svg)](https://mrblue0746-omni.github.io/OmniCalc/)
[![License: MIT](https://img.shields.io/badge/License-MIT-teal.svg)](LICENSE)

A modern Android calculator built with **Kotlin**, **Jetpack Compose**, and **Material 3** featuring an arbitrary-precision math engine (10–5,000 digits), symbolic & numeric calculus, interactive graphing, unlimited-bit programmer math, linear algebra, statistics, number theory, unit & currency conversion, finance, and a free-form math REPL — offline-first with zero ads and zero native C/NDK dependencies.

## Features

- **Scientific Calculator (Default):** Framed expression input box always visible with blinking cursor, tappable previous-calculation ghost line, `AnimatedContent` live preview, expandable `2nd` / `hyp` drawer, `DEG` / `RAD` / `GRAD` toggle, `FRAC` / `SCI` / `ENG` / `FIX` / `DEC` formatting, Indian (`12,34,567`, default), Western, & Space digit grouping applied across modes, undo/redo, memory strip (`MC`/`MR`/`M+`/`M−`/`MS`), and a Full Result Inspector (digit count, trailing zeros, primality check).
- **Arbitrary Precision, Fractions & Complex Numbers:**
  - Configurable **10–5,000 digits** of working precision with Stormer Machin-like `pi`, `e`, `ln2`, `ln10`, `phi`, and `tau`.
  - Exact `BigInteger` arithmetic for huge powers, binary-splitting factorials (up to `20,000!`), `nCr`/`nPr`, and fast-doubling Fibonacci (`±100,000`).
  - Reduced exact `Fraction` arithmetic with continued-fraction conversion and mixed-number formatting.
  - Full arbitrary-precision `ComplexBig` support (`i^2 = -1`, `sqrt(-16) = 4i`, `e^(i*pi) + 1 = 0`, polar `r ∠ θ`).
- **Graphing Calculator:** Multi-equation Cartesian (`y = f(x)`), Polar (`r = f(θ)`), and Parametric (`x(t), y(t)`) plots on Compose `Canvas` with pinch-to-zoom, pan, trace crosshair, root dots, and live parameter sliders.
- **Programmer Mode:** Pinned live `HEX` / `DEC` / `OCT` / `BIN` readout above a `Keypad | Bit Grid` toggle. Selectable **8 / 16 / 32 / 64 / 128 / 256 / ∞-bit** widths, Signed/Unsigned toggle, clickable 64-bit grid, `AND`, `OR`, `XOR`, `NAND`, `NOR`, `NOT`, `<<`, `>>`, `ROL`, `ROR`, `BSWAP`, `POPCNT`, `CLZ`, and `CTZ`.
- **Matrix & Vector Lab:** Arbitrary `M × N` matrices (no 3×3 limit) with `det`, `A⁻¹`, `RREF`, `Rank`, `Trace`, `Aᵀ`, `A^k`, `Solve Ax = b`, and 2×2 eigenvalues, plus N-D vector `dot`, `cross`, magnitude, and angle.
- **Statistics & Distributions:** Unlimited pasted datasets (mean/geo/harm, median, mode, Q1/Q3/IQR, sample/pop variance & std dev, skewness, kurtosis), Linear/Quadratic/Exponential/Logarithmic regressions with `R²` and live scatter+trendline plot, and Normal (PDF/CDF/inverse), Binomial, and Poisson distributions.
- **Unit Converter & Constants:** 14 categories converting all units simultaneously at high precision (including exact SI ratios & affine temperature, respecting digit grouping preference) plus 28 searchable mathematical & physical constants (tap to insert into Calculator).
- **Currency Converter:** Defaults to `USD → INR` with 38 curated currencies (flags, symbols, currency-specific decimals), exact `BigDecimal` cross-rate conversion, animated swap button, quick amount chips, optional embedded numeric keypad, comparison watchlist, and searchable 160+ currency picker. Uses free, zero-key `open.er-api.com` live rates on demand with local JSON caching and built-in offline reference fallback (`Live` / `Cached` / `Offline ref` badge).
- **Finance & Date/Time:** Compound interest / SIP with breakdown bar, Loan/Mortgage amortization schedule, Tip & bill split, Percent change & CAGR, Date difference (with business days), and Unix Epoch converter.
- **Number Theory & Base-N:** BigInteger Miller-Rabin primality test, Pollard's rho prime factorization, next/prev primes, Euler's totient, divisor count, Extended GCD (Bézout), modular exponentiation & inverse, Chinese Remainder Theorem, Lucas, Catalan, and Base **2–62** converter.
- **REPL Console & Symbolic CAS:** Multi-statement expressions (`a=3; b=4; sqrt(a^2+b^2)`), user-defined functions (`f(x)=x^2+1`), symbolic differentiation (`sderiv`), adaptive Simpson integration (`integrate`), derivatives (`deriv`, `d2`), `sum`/`prod`, root solver (`solve`), and Durand-Kerner complex polynomial roots (`polyroots`).
- **Themes, Polish & Persistence:** 5 Material 3 themes (`Obsidian`, `AMOLED`, `Indigo`, `Dynamic Material You`, and `Light`) with swatch indicators, app-wide snackbar confirmations, Memory count badge, auto-scrolling mode pills, haptic toggles, and local JSON persistence for settings, pinned/searchable history, and named memory slots.

## Architecture

```mermaid
flowchart LR
    UI["Jetpack Compose UI<br/>(10 Material 3 Screens)"] --> VM["MainViewModel<br/>StateFlow + Undo/Redo"]
    VM --> Engine["ExpressionEngine<br/>Parser + Fast Double Graph Path"]
    VM --> Store["StorageManager / CurrencyRepository<br/>Local JSON Cache + Optional FX Fetch"]
    Engine --> Core["BigMath / Fraction / ComplexBig"]
    Engine --> CAS["SymbolicEngine / SolverEngine"]
    Engine --> Labs["Matrix / Stats / NumberTheory<br/>Units / Currency / Finance / Programmer"]
```

## Installation

### Download APK
Download **`OmniCalc.apk`** (R8-shrunk **release** build) from the [Releases](https://github.com/mrblue0746-Omni/OmniCalc/releases) page (or from the latest [Actions](https://github.com/mrblue0746-Omni/OmniCalc/actions) artifact) and install it on your Android device (**Android 8.0+ / API 26+**).

### Build from Source

Requirements: JDK 17+, Android SDK (API 35).

```bash
git clone https://github.com/mrblue0746-Omni/OmniCalc.git
cd OmniCalc
./gradlew testDebugUnitTest assembleRelease
```

APK output: `app/build/outputs/apk/release/OmniCalc.apk`

To produce a signed release build locally, export these environment variables (stored in GitHub Actions Secrets as `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD`):

```bash
export KEYSTORE_PATH=/path/to/your-release.jks
export KEYSTORE_PASSWORD="your-store-password"
export KEY_ALIAS="your-key-alias"
export KEY_PASSWORD="your-key-password"
./gradlew assembleRelease
```

> **Release signing & verification:** Tagged releases (`v*`) fail in CI if any `RELEASE_*` secret is missing — ephemeral signing keys are no longer generated. Back up the `.jks` file and credentials in a password manager or encrypted archive (never commit them or upload them unencrypted to cloud storage), and **do not delete or overwrite** existing `RELEASE_*` secrets unless rotating keys.
> - Current V2 signer DN: `CN=OmniCalc, O=OmniCalc, C=IN`
> - Current V2 signer SHA-256: `fa867ff24be88acb5e2b71b4c107a15831c04104065a0ce8f30ac699bfc05f69`
> - Note: Upgrading from the old ephemeral-signed `v1.0.0` to `v1.0.1+` requires a one-time uninstall and reinstall.

## Quick Guide

1. **Scientific Mode:** Tap status pills (`DEG`/`RAD`/`GRAD`, `50d`, `FRAC`/`AUTO`) to switch angle units, internal precision, or fraction preference. Tap `AC` to clear all, or tap the previous calculation line to reload it.
2. **Graphing Mode:** Add Cartesian, Polar, or Parametric curves, switch **Pan/Zoom** vs **Trace ON** directly on the canvas, and drag parameter sliders (`a`, `b`, or custom names) to animate curves live.
3. **Programmer Mode:** Tap `HEX`, `DEC`, `OCT`, or `BIN` to select the input base (use the copy icon on any row to copy its value); the readout stays pinned while you type or switch to **Bit Grid** to toggle individual bits.
4. **Currency Mode:** Tap either currency card to search 160+ currencies, tap the center button to swap, toggle **Keypad** for built-in entry, or tap Refresh for live free FX rates.
5. **REPL Console:** Try `sderiv(x^3 + sin(2*x), x)`, `integrate(exp(-x^2), x, -3, 3)`, `factor(2^64 - 1)`, `polyroots(1, 0, 1)`, or `2^1000`.

## Practical Limits

OmniCalc is offline-first with no ads, telemetry, or remote backend (`INTERNET` permission is used solely for optional on-demand exchange-rate refresh via `open.er-api.com`), with light safety bounds to prevent Android OOM crashes:

- ✅ Configurable working precision from **10 to 5,000 digits** (default 50).
- ✅ Exact integer powers up to **50,000 digits**, exact factorials up to **20,000!**, double factorials up to **35,000!!**, and Fibonacci/Lucas up to **±100,000**.
- ❌ Symbolic CAS covers differentiation & algebraic simplification (no general symbolic integration).
- ❌ Signed with a persistent release key starting in `v1.0.1` for seamless in-place upgrades (one-time reinstall if coming from `v1.0.0`).

## Project Structure

```
app/src/main/java/com/omnicalc/app/
├── MainActivity.kt              # Edge-to-edge shell, drawer, mode pills, snackbar & sheets
├── data/
│   ├── AppModels.kt             # Modes, settings, history, graph & console state
│   ├── CurrencyRepository.kt    # Free open.er-api.com FX fetcher + local JSON cache
│   └── StorageManager.kt        # Local JSON persistence (internal filesDir)
├── engine/                      # 100% pure Kotlin (zero Android imports)
│   ├── BigMath.kt               # Arbitrary-precision pi, e, trig, log, exp, fact, fib
│   ├── Fraction.kt              # Exact reduced rationals & continued fractions
│   ├── Complex.kt               # Arbitrary-precision complex arithmetic
│   ├── ExpressionEngine.kt      # Parser, evaluator, user funcs & fast graph path
│   ├── SymbolicEngine.kt        # Symbolic AST differentiation & simplification
│   ├── MatrixAndStats.kt        # Matrices, vectors, stats, regressions & solvers
│   ├── NumberTheory.kt          # Miller-Rabin, Pollard's rho, totient, CRT, base 2–62
│   ├── ConstantsAndUnits.kt     # 14 unit categories & 28 physical constants
│   ├── CurrencyEngine.kt        # 38 curated currencies, offline rates & BigDecimal FX
│   └── FinanceAndDates.kt       # TVM/SIP, loan schedule, CAGR, dates & bitwise ops
└── ui/
    ├── MainViewModel.kt         # StateFlow state, undo/redo, FX & engine bridge
    ├── theme/Theme.kt           # 5 Material 3 themes (incl. Dynamic & AMOLED)
    ├── components/              # Keys, pills, LocalNotifier & modal sheets
    └── screens/                 # 10 Compose screens (Calc, Graph, Prog, Currency, etc.)
```

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for release history.

## License

Licensed under the [MIT License](LICENSE).
