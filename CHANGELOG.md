# Changelog

All notable changes to **OmniCalc** are documented in this file.

## [1.0.0] - 2026-12-24

### Added
- Pure Kotlin arbitrary-precision engine (`BigMath`, `Fraction`, `ComplexBig`) supporting 10–5,000 working digits, exact factorials (`20,000!`), fast-doubling Fibonacci (`±100,000`), and exact rationals.
- Symbolic differentiation (`sderiv`), adaptive Simpson integration, 5-point stencil derivatives, Newton/bisection solver, and Durand-Kerner complex polynomial root finder.
- 9 Material 3 Compose modes: Scientific Calculator, Graphing (Cartesian/Polar/Parametric + live sliders), Programmer (8/16/32/64/128/256/∞-bit + interactive bit grid), Matrix & Vector Lab, Statistics & Regressions, Unit Converter & Constants, Finance & Dates, Number Theory (Miller-Rabin, Pollard's rho, CRT, Base 2–62), and REPL Console.
- Local JSON persistence, searchable/pinnable history, named memory registers, full result inspector, Western & Indian (`12,34,567`) digit grouping, and 5 themes (`Obsidian`, `AMOLED`, `Indigo`, `Dynamic`, `Light`).
- GitHub Actions release pipeline producing R8-shrunk signed `OmniCalc.apk` release assets with no debug APK attached.

### Fixed
- Responsive `BoxWithConstraints` layout on Calculator screen so the framed input display and cursor are always visible by default across compact and tall screens, with balanced smaller number sizing.
- Pinned live `HEX`/`DEC`/`OCT`/`BIN` readout on Programmer screen with `Keypad | Bit Grid` toggle so input stays visible while typing.
- Removed duplicate bottom navigation bar inset padding in `MainActivity`.
- Fixed modulo tokenization edge case where implicit multiplication interfered with `10 % 3`.
