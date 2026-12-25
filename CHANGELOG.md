# Changelog

All notable changes to **OmniCalc** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.1] - 2026-12-25

### Changed
- **Default digit grouping set to Indian (`12,34,567`):** `GroupingStyle.INDIAN` is now the default across `CalcFormatOptions`, `AppSettings`, `StorageManager` fallback, `CurrencyEngine.formatAmount`, and the Settings chip order. Existing installs keep their saved preference until changed in Settings.
- **App-wide digit grouping:** Changing **Digit grouping** in Settings now also updates `Programmer` (`DEC` readout and pending accumulator), `Finance` (money and date day/weekday/hour/week counts), `Number Theory` (integer readouts and base-10 conversion, keeping factorizations and digit counts ungrouped), `Stats` (descriptive stats and distribution readouts), `Matrix` (scalar outputs `det(A)`, `Trace(A)`, `Solve Ax=b`, and vector `A · B`, `|A|`, `|B|`), `Graph` (axis ticks and trace coordinates for `1000 ≤ |v| < 1e9`), and `polar()`.
- **Calculator:** Removed hold-`⌫` clear-all gesture (the `AC` button already handles clearing); idle hint now reads `Ready`.
- **Programmer:** Tapping a base row (`HEX`/`DEC`/`OCT`/`BIN`) now only selects that input base; added a dedicated copy icon on each row that strips spaces and commas so copied values stay raw.

### Fixed
- **Matrix:** Updated the empty-state prompt from `"Tap an operation below"` to `"Tap an operation above"` to match the button layout.

## [1.1.0] - 2026-12-25

### Added
- **Currency Converter (`CurrencyEngine`, `CurrencyRepository`, `CurrencyScreen`):** Dedicated mode defaulting to `USD → INR` with 38 curated currencies (flags, symbols, currency-specific decimal precision), exact `BigDecimal` cross-rate conversion, Western/Indian (`12,34,567`)/Space grouping, animated rotating swap button, quick amount chips, optional embedded numeric keypad, multi-currency comparison watchlist, and searchable 160+ currency picker sheet.
- **Free live rates + offline fallback:** Optional on-demand refresh via free zero-key `open.er-api.com` (`android.permission.INTERNET` used solely for exchange-rate fetching, no ads/telemetry) with local JSON cache and built-in Dec 25, 2026 offline reference snapshot (`Live` / `Cached` / `Offline ref` status badge).
- **UI & interaction polish:** App-wide `SnackbarHost` copy/memory/FX confirmations via `LocalNotifier`, auto-scrolling `LazyRow` mode strip, Memory count badge, hairline borders & softer press animation on `OmniKey`, animated checkmark on `ResultBox` copy, theme color swatch dots + Currency Cache reset in Settings, blinking cursor + tappable previous-expression ghost line + `AnimatedContent` live preview + hold `⌫` to clear all on Calculator, and grouping/copy/Currency-jump polish on Units & Programmer screens.

### Fixed
- `ConverterScreen` now respects the user's selected digit grouping style instead of forcing Western grouping.
- `ProgrammerScreen` now honors the `hapticsEnabled` setting on keypad presses.

## [1.0.1] - 2026-12-24

### Changed
- **Persistent release signing:** Configured a dedicated persistent release keystore (`PKCS12`, RSA 4096, `SHA384withRSA`, 10,000-day validity) stored in GitHub Actions Secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) matching `LocalShield`.
- **Standardized CI & security:** Removed ephemeral keystore generation (tagged `v*` releases fail closed if any `RELEASE_*` secret is missing), lowered top-level workflow permissions to `contents: read` (`contents: write` only in the `release` job), standardized local env vars (`KEYSTORE_*`), and expanded `.gitignore`.
- **Clean release:** Removed previous `v1.0.0` ephemeral-signed release, changelog entry, and old workflow artifacts; published `v1.0.1` (`versionCode 2`) as a fresh signed release with only `OmniCalc.apk`.
- **Upgrade note:** Installing `v1.0.1` over the old ephemeral-signed `v1.0.0` requires a one-time uninstall and reinstall; all future releases signed with this persistent key upgrade in place.
