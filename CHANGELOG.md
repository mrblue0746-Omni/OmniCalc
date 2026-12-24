# Changelog

All notable changes to **OmniCalc** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.1] - 2026-12-24

### Changed
- **Persistent release signing:** Configured a dedicated persistent release keystore (`PKCS12`, RSA 4096, `SHA384withRSA`, 10,000-day validity) stored in GitHub Actions Secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) matching `LocalShield`.
- **Standardized CI & security:** Removed ephemeral keystore generation (tagged `v*` releases fail closed if any `RELEASE_*` secret is missing), lowered top-level workflow permissions to `contents: read` (`contents: write` only in the `release` job), standardized local env vars (`KEYSTORE_*`), and expanded `.gitignore`.
- **Clean release:** Removed previous `v1.0.0` ephemeral-signed release, changelog entry, and old workflow artifacts; published `v1.0.1` (`versionCode 2`) as a fresh signed release with only `OmniCalc.apk`.
- **Upgrade note:** Installing `v1.0.1` over the old ephemeral-signed `v1.0.0` requires a one-time uninstall and reinstall; all future releases signed with this persistent key upgrade in place.
